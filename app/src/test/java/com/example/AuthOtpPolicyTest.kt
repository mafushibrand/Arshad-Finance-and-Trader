package com.example

import com.example.business.AuthOtpPolicy
import org.junit.Assert.*
import org.junit.Test

class AuthOtpPolicyTest {
  @Test fun onlyExactFourDigitGeneratedCodeIsAccepted() {
    assertTrue(AuthOtpPolicy.isValid("4821","4821"))
    assertTrue(AuthOtpPolicy.isValid(" 4821 ","4821"))
    assertFalse(AuthOtpPolicy.isValid("4822","4821"))
    assertFalse(AuthOtpPolicy.isValid("1234",""))
    assertFalse(AuthOtpPolicy.isValid("12345","12345"))
    assertFalse(AuthOtpPolicy.isValid("abcd","abcd"))
    assertFalse(AuthOtpPolicy.isValid("","4821"))
  }
}
