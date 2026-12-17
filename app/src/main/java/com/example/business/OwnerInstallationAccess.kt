package com.example.business

import java.security.MessageDigest

internal object OwnerInstallationAccess {
  private const val enrolledDigest = "d5edd492a12bf4c4d9aaee6b290468207760c185df52d67af65ea8b65bafd63a"

  fun isEnrolled(deviceId: String): Boolean = matches(deviceId, enrolledDigest)

  internal fun matches(deviceId: String, expectedDigest: String): Boolean {
    if (deviceId.isBlank() || expectedDigest.length != 64) return false
    val digest = MessageDigest.getInstance("SHA-256").digest(deviceId.trim().toByteArray(Charsets.UTF_8))
    val actualDigest = digest.joinToString("") { "%02x".format(it) }
    return MessageDigest.isEqual(actualDigest.toByteArray(Charsets.US_ASCII), expectedDigest.toByteArray(Charsets.US_ASCII))
  }
}
