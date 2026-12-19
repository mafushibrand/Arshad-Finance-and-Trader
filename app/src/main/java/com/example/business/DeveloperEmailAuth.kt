package com.example.business

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal object DeveloperEmailAuth {
  val configured: Boolean get() = BuildConfig.OWNER_AUTH_URL.isNotBlank()
  private val json = "application/json".toMediaType()
  private val client = OkHttpClient.Builder()
    .followRedirects(false)
    .followSslRedirects(false)
    .callTimeout(15, TimeUnit.SECONDS)
    .build()

  class Denied : Exception()

  suspend fun verify(activityContext: Context): Long {
    check(configured)
    val challenge = post("challenge", JSONObject())
    val nonce = challenge.getString("nonce")
    val clientId = challenge.getString("clientId")
    check(nonce.length in 40..150 && clientId.endsWith(".apps.googleusercontent.com"))
    val option = GetSignInWithGoogleOption.Builder(clientId).setNonce(nonce).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val credential = CredentialManager.create(activityContext).getCredential(context = activityContext, request = request).credential
    if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      throw Denied()
    }
    val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
    val verified = post("verify", JSONObject().put("nonce", nonce).put("idToken", idToken))
    return developerSessionMillis(verified.getLong("expiresInSeconds"))
  }

  private suspend fun post(endpoint: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
    val request = Request.Builder()
      .url("${BuildConfig.OWNER_AUTH_URL}/developer/$endpoint")
      .post(body.toString().toRequestBody(json))
      .build()
    client.newCall(request).execute().use { response ->
      if (response.code == 403) throw Denied()
      if (!response.isSuccessful) error("Owner verification unavailable")
      JSONObject(response.peekBody(4096).string())
    }
  }
}

internal fun developerSessionMillis(seconds: Long): Long {
  require(seconds in 1L..900L)
  return seconds * 1000L
}


/** An in-memory session. Only Google-verified sessions carry a server expiry. */
internal data class DeveloperSession(val expiresAtElapsedMillis: Long?) {
  fun isActive(nowElapsedMillis: Long): Boolean =
    expiresAtElapsedMillis?.let { nowElapsedMillis < it } ?: true
}
