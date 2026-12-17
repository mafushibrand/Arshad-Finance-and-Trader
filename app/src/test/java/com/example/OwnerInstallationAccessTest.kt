package com.example

import com.example.business.OwnerInstallationAccess
import com.example.ui.screens.canSubmitOwnerQaPin
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class OwnerInstallationAccessTest {
  @Test fun onlyTheEnrolledInstallationMatchesItsDigest() {
    val id = "sample-installation-for-test"
    val digest = MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString("") { "%02x".format(it) }
    assertTrue(OwnerInstallationAccess.matches(id, digest))
    assertFalse(OwnerInstallationAccess.matches(id + "-other", digest))
    assertFalse(OwnerInstallationAccess.matches("", digest))
    assertFalse(OwnerInstallationAccess.matches(id, ""))
  }

  @Test fun enrolledOwnerMustUseFiveDigitsAndExistingPinNeedsNoConfirmation() {
    assertFalse(canSubmitOwnerQaPin("5739", "", true, enrolled = true))
    assertTrue(canSubmitOwnerQaPin("57391", "", true, enrolled = true))
    assertFalse(canSubmitOwnerQaPin("573912", "", true, enrolled = true))
    assertFalse(canSubmitOwnerQaPin("57391", "57392", false, enrolled = true))
    assertTrue(canSubmitOwnerQaPin("57391", "57391", false, enrolled = true))
  }
}
