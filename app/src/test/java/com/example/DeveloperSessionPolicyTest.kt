package com.example

import com.example.business.developerSessionMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeveloperSessionPolicyTest {
  @Test fun onlyShortVerifiedSessionsAreAccepted() {
    assertEquals(900_000L, developerSessionMillis(900))
    assertEquals(1_000L, developerSessionMillis(1))
    for (invalid in listOf(0L, -1L, 901L, Long.MAX_VALUE)) {
      assertTrue(runCatching { developerSessionMillis(invalid) }.isFailure)
    }
  }
}
