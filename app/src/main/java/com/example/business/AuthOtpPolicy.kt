package com.example.business

object AuthOtpPolicy {
  fun isValid(input: String, expected: String): Boolean =
    expected.length == 4 && expected.all(Char::isDigit) && input.trim() == expected
}
