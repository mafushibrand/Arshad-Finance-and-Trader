package com.example.business

/** Pure attempt/lockout state for the device-local Owner PIN gate. */
data class OwnerPinAttemptState(
    val failedAttempts: Int = 0,
    val blockedUntilMillis: Long = 0L
)

data class OwnerPinAttemptResult(
    val accepted: Boolean,
    val state: OwnerPinAttemptState
)

object OwnerPinAttemptPolicy {
    const val MAX_FAILURES = 5
    const val LOCKOUT_MILLIS = 60_000L

    fun isLocked(state: OwnerPinAttemptState, nowMillis: Long): Boolean =
        nowMillis < state.blockedUntilMillis

    fun record(
        state: OwnerPinAttemptState,
        pinValid: Boolean,
        nowMillis: Long
    ): OwnerPinAttemptResult {
        if (isLocked(state, nowMillis)) return OwnerPinAttemptResult(false, state)
        if (pinValid) return OwnerPinAttemptResult(true, OwnerPinAttemptState())
        val failures = state.failedAttempts + 1
        return OwnerPinAttemptResult(
            accepted = false,
            state = OwnerPinAttemptState(
                failedAttempts = failures,
                blockedUntilMillis = if (failures >= MAX_FAILURES) nowMillis + LOCKOUT_MILLIS else 0L
            )
        )
    }
}
