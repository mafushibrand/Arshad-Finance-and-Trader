package com.example

import com.example.util.UrduAutoTranslator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrduAutoTranslatorTest {
  @Test fun detectsEnglishTextForUrduTranslation() {
    assertTrue(UrduAutoTranslator.needsUrduTranslation("Invoice amount 1200"))
    assertFalse(UrduAutoTranslator.needsUrduTranslation("صرف اردو عبارت"))
  }
  @Test fun detectsUrduTextForEnglishTranslation() {
    assertTrue(UrduAutoTranslator.needsEnglishTranslation("گاہک کا کھاتہ"))
    assertFalse(UrduAutoTranslator.needsEnglishTranslation("Customer ledger"))
  }
}
