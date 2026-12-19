package com.example.business

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerPinAttemptPolicyTest {
    @Test fun fifthFailedAttemptStartsOneMinuteLockout() {
        var state = OwnerPinAttemptState()
        repeat(4) { index ->
            val result = OwnerPinAttemptPolicy.record(state, false, 1_000L + index)
            state = result.state
            assertEquals(0L, state.blockedUntilMillis)
        }
        state = OwnerPinAttemptPolicy.record(state, false, 2_000L).state
        assertEquals(5, state.failedAttempts)
        assertEquals(62_000L, state.blockedUntilMillis)
        assertTrue(OwnerPinAttemptPolicy.isLocked(state, 2_001L))
    }

    @Test fun attemptsAreRejectedDuringLockoutWithoutIncreasingCounter() {
        val locked = OwnerPinAttemptState(5, 60_000L)
        val result = OwnerPinAttemptPolicy.record(locked, false, 59_999L)
        assertFalse(result.accepted)
        assertEquals(locked, result.state)
    }

    @Test fun expiredLockoutAllowsAnotherAttemptAndRenewsAfterFailure() {
        val expired = OwnerPinAttemptState(5, 10_000L)
        val result = OwnerPinAttemptPolicy.record(expired, false, 10_000L)
        assertEquals(6, result.state.failedAttempts)
        assertEquals(70_000L, result.state.blockedUntilMillis)
    }

    @Test fun successfulPinResetsFailuresAndLockout() {
        val previous = OwnerPinAttemptState(4, 0L)
        val result = OwnerPinAttemptPolicy.record(previous, true, 5_000L)
        assertTrue(result.accepted)
        assertEquals(OwnerPinAttemptState(), result.state)
    }
}
