package com.example

import com.example.business.*
import com.example.data.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class SubscriptionPolicyTest {
  private val now=1800000000000L
  private fun token(name:String)=javaClass.classLoader!!.getResourceAsStream("entitlements/$name.aflicense")!!.bufferedReader().readText()
  @Test fun trialStartsOnceAndExpiresAtExactThirtyDays() {
    val initial=SubscriptionState(deviceId="test-device")
    assertFalse(SubscriptionPolicy.allowed(initial,now))
    val started=initial.copy(trialStartedMillis=now,lastSeenMillis=now)
    assertTrue(SubscriptionPolicy.allowed(started,now));assertEquals(30L,SubscriptionPolicy.remainingDays(started,now))
    assertTrue(SubscriptionPolicy.allowed(started,now+30*SubscriptionPolicy.DAY-1))
    assertFalse(SubscriptionPolicy.allowed(started,now+30*SubscriptionPolicy.DAY));assertEquals(0L,SubscriptionPolicy.remainingDays(started,now+30*SubscriptionPolicy.DAY))
  }
  @Test fun legacyUnlockedDefaultsCannotActivateBusiness() {
    val legacy=SubscriptionState(isActivated=true,activationCode="ARSHAD-PRO-LIFETIME",expiryDateMillis=now+365*SubscriptionPolicy.DAY)
    val refreshed=SubscriptionPolicy.refresh(legacy,now)
    assertFalse(refreshed.isActivated);assertFalse(SubscriptionPolicy.allowed(refreshed,now))
    listOf("ARSHAD-anything","LIFETIME-PRO","PAK-KHATA-2026","anything=").forEach {assertTrue(runCatching {SubscriptionPolicy.activate(legacy,it,now)}.isFailure)}
  }
  @Test fun monthlyAndYearlySignedLicensesUnlockCorrectPhone() {
    listOf("monthly" to "MONTHLY","yearly" to "YEARLY").forEach {(fixture,plan)->
      val active=SubscriptionPolicy.activate(SubscriptionState(deviceId="test-device"),token(fixture),now)
      assertTrue(SubscriptionPolicy.allowed(active,now));assertEquals(plan,active.plan)
      assertFalse(SubscriptionPolicy.allowed(active,active.expiryDateMillis))
      assertFalse(SubscriptionPolicy.allowed(SubscriptionPolicy.refresh(active,active.expiryDateMillis),active.expiryDateMillis))
    }
  }
  @Test fun wrongDeviceTamperedAndExpiredActivationAreRejected() {
    val valid=token("monthly")
    assertTrue(runCatching {SubscriptionPolicy.activate(SubscriptionState(deviceId="another-device"),valid,now)}.isFailure)
    val parts=valid.split('.');val sig=parts[2];val bad=parts[0]+"."+parts[1]+"."+(if(sig[0]=='A')"B" else "A")+sig.drop(1)
    assertTrue(runCatching {SubscriptionPolicy.activate(SubscriptionState(deviceId="test-device"),bad,now)}.isFailure)
    assertTrue(runCatching {SubscriptionPolicy.activate(SubscriptionState(deviceId="test-device"),valid,now+40*SubscriptionPolicy.DAY)}.isFailure)
  }
  @Test fun clockRollbackBlocksTrialAndPaidAccess() {
    val trial=SubscriptionState(trialStartedMillis=now,lastSeenMillis=now+SubscriptionPolicy.DAY)
    assertFalse(SubscriptionPolicy.allowed(trial,now));assertTrue(SubscriptionPolicy.refresh(trial,now).clockBlocked)
    val paid=SubscriptionPolicy.activate(SubscriptionState(deviceId="test-device"),token("monthly"),now)
    assertFalse(SubscriptionPolicy.allowed(paid.copy(lastSeenMillis=now+SubscriptionPolicy.DAY),now))
  }
  @Test fun correctingClockRestoresExistingSignedPaidToken() {
    val paid=SubscriptionPolicy.activate(SubscriptionState(deviceId="test-device"),token("monthly"),now)
    val blocked=SubscriptionPolicy.refresh(paid.copy(lastSeenMillis=now+SubscriptionPolicy.DAY),now)
    assertFalse(SubscriptionPolicy.allowed(blocked,now))
    val restored=SubscriptionPolicy.refresh(blocked,now+SubscriptionPolicy.DAY)
    assertTrue(SubscriptionPolicy.allowed(restored,now+SubscriptionPolicy.DAY))
  }
  @Test fun expiredPaidPeriodNeverFallsBackToOldTrial() {
    val state=SubscriptionState(trialStartedMillis=now,hasPaidBefore=true)
    assertFalse(SubscriptionPolicy.allowed(state,now+SubscriptionPolicy.DAY));assertEquals(0L,SubscriptionPolicy.remainingDays(state,now))
  }
  @Test fun signedMerchantSetupAndPricingAreVerified() {
    assertEquals("merchant",SubscriptionPolicy.merchant(token("merchant")).getString("type"))
    assertTrue(runCatching {SubscriptionPolicy.merchant(token("monthly"))}.isFailure)
    assertEquals(600,SubscriptionPolicy.MONTHLY*12-SubscriptionPolicy.YEARLY)
    assertEquals("16.67%",SubscriptionPolicy.YEAR_DISCOUNT)
  }
  @Test fun ownerDeveloperAccessUnlocksOnlyWhenExplicitlyEnabled() {
    val expired=SubscriptionState(trialStartedMillis=now-31*SubscriptionPolicy.DAY)
    assertFalse(SubscriptionPolicy.allowed(expired,now))
    assertTrue(SubscriptionPolicy.allowed(expired.copy(developerAccess=true),now))
    assertFalse(SubscriptionPolicy.allowed(expired.copy(developerAccess=false),now))
  }
  @Test fun ownerConfiguredPlanPricesAreStoredOnSubscriptionState() {
    val configured=SubscriptionState(monthlyPricePkr=450,yearlyPricePkr=4200)
    assertEquals(450,configured.monthlyPricePkr)
    assertEquals(4200,configured.yearlyPricePkr)
    assertEquals(350,configured.yearlyPricePkr/12)
  }


  @Test fun businessTrialEligibilityDoesNotRestartForPaidOrClockBlockedAccounts() {
    val initial = SubscriptionState()
    assertTrue(SubscriptionPolicy.canStartTrial(initial, now))
    assertFalse(SubscriptionPolicy.canStartTrial(initial.copy(hasPaidBefore = true), now))
    assertFalse(SubscriptionPolicy.canStartTrial(initial.copy(trialStartedMillis = now - 31 * SubscriptionPolicy.DAY), now))
    assertFalse(SubscriptionPolicy.canStartTrial(initial.copy(lastSeenMillis = now + SubscriptionPolicy.DAY), now))
    assertFalse(SubscriptionPolicy.canStartTrial(initial.copy(developerAccess = true), now))
  }

  @Test fun aPriceChangeKeepsPreviouslyActivatedBusinessAccess() {
    val active = SubscriptionPolicy.activate(SubscriptionState(deviceId = "test-device"), token("monthly"), now)
    val repriced = active.copy(monthlyPricePkr = 450)
    assertTrue(SubscriptionPolicy.allowed(SubscriptionPolicy.refresh(repriced, now + SubscriptionPolicy.DAY), now + SubscriptionPolicy.DAY))
    assertTrue(runCatching { SubscriptionPolicy.activate(repriced, token("monthly"), now) }.isFailure)
    assertEquals(2400, SubscriptionPolicy.yearlySaving(repriced))
    assertEquals(0, SubscriptionPolicy.yearlySaving(repriced.copy(yearlyPricePkr = 6000)))
  }

  @Test fun merchantAndCustomerFilesCannotAuthorizeADeveloper() {
    for (fixture in listOf("monthly", "yearly", "merchant")) {
      assertTrue(runCatching { SubscriptionPolicy.developerExpiry(token(fixture), "test-device", now) }.isFailure)
    }
  }

  @Test fun developerAccessCanBeClearedForLogoutAndProcessRestart() {
    val temporary = SubscriptionState(developerAccess = true)
    assertTrue(temporary.hasBusinessAccess)
    val cleared = SubscriptionPolicy.clearDeveloperAccess(temporary)
    assertFalse(cleared.developerAccess)
    assertFalse(cleared.hasBusinessAccess)
  }
}
