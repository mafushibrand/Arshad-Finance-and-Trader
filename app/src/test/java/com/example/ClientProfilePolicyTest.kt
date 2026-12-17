package com.example

import com.example.business.ClientProfileInput
import com.example.business.ClientProfilePolicy
import com.example.data.model.UserAccount
import com.example.ui.components.HomeExperiencePrefs
import com.example.ui.components.nextTourPage
import org.junit.Assert.*
import org.junit.Test

class ClientProfilePolicyTest {
  private val fixture = ClientProfileInput("Example Shop", "Lahore", "Sample Owner",
    "+920000000000", "owner@example.invalid", "00000-0001234-0")

  @Test fun savingLocksIdentityAndKeepsOnlyMaskedCnicSuffix() {
    val created = requireNotNull(ClientProfilePolicy.update(UserAccount(), fixture))
    assertTrue(created.identityLocked)
    assertEquals("2340", created.cnicLastFour)
    val edited = requireNotNull(ClientProfilePolicy.update(created, fixture.copy(
      shop = "Updated Shop", city = "Multan", name = "Ignored", mobile = "", email = "", cnic = ""
    )))
    assertEquals(created.copy(shopName = "Updated Shop", cityRegion = "Multan"), edited)
  }
  @Test fun invalidIdentityDoesNotLockProfile() {
    assertNull(ClientProfilePolicy.update(UserAccount(), fixture.copy(cnic = "1234")))
    assertNull(ClientProfilePolicy.update(UserAccount(), fixture.copy(email = "invalid")))
  }
  @Test fun creatingQaPinRequiresNumericPinAndMatchingConfirmation() {
    assertFalse(com.example.ui.screens.canSubmitOwnerQaPin("789", "789", false))
    assertFalse(com.example.ui.screens.canSubmitOwnerQaPin("78a1", "78a1", false))
    assertFalse(com.example.ui.screens.canSubmitOwnerQaPin("7891", "7892", false))
    assertTrue(com.example.ui.screens.canSubmitOwnerQaPin("7891", "7891", false))
    assertTrue(com.example.ui.screens.canSubmitOwnerQaPin("7891", "", true))
  }
  @Test fun tourCyclesPastDigitalShopAndWraps() {
    val slides = HomeExperiencePrefs.tourDefaults()
    assertEquals(listOf("tour-products", "tour-services"), slides.filter { it.isSale }.map { it.id })
    assertEquals(10, slides.size)
    assertTrue(slides.all { it.titleEn.isNotBlank() && it.subtitleEn.isNotBlank() &&
      it.titleUr.isNotBlank() && it.subtitleUr.isNotBlank() })
    assertEquals(0, nextTourPage(slides.lastIndex, slides.size))
    assertEquals(0, nextTourPage(0, 0))
  }
}
