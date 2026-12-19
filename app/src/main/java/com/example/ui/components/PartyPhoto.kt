package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import java.util.UUID
import org.json.JSONObject

internal fun partyPhotoUri(details: String): String = runCatching {
  JSONObject(details).optString("profilePhotoUri").trim()
}.getOrDefault("")

internal fun copyPartyPhoto(context: Context, source: Uri): String {
  val folder = File(context.filesDir, "customer-photos").apply { mkdirs() }
  val target = File(folder, UUID.randomUUID().toString())
  try {
    val byteLimit = 20L * 1024 * 1024
    val size = requireNotNull(context.contentResolver.openInputStream(source)).use { input ->
      target.outputStream().use { output ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
          val read = input.read(buffer)
          if (read < 0) break
          total += read
          require(total <= byteLimit) { "Photo must be 20 MB or smaller" }
          output.write(buffer, 0, read)
        }
        total
      }
    }
    require(size > 0)
    return Uri.fromFile(target).toString()
  } catch (error: Exception) {
    target.delete()
    throw error
  }
}

@Composable
internal fun PartyPhoto(uri: String, description: String, size: Dp = 48.dp,
  previewClose: String? = null, unavailable: String = "Photo unavailable") {
  var loaded by remember(uri) { mutableStateOf(false) }
  var preview by remember(uri) { mutableStateOf(false) }
  val thumbnail = Modifier.size(size).testTag(if (uri.isBlank()) "party_photo_placeholder" else "party_photo")
  Surface(
    modifier = if (previewClose != null && loaded) thumbnail.clickable { preview = true } else thumbnail,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.secondaryContainer
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (!loaded) Icon(Icons.Default.Person, description, tint = MaterialTheme.colorScheme.onSecondaryContainer)
      if (uri.isNotBlank()) AsyncImage(uri, if (loaded) description else null, Modifier.size(size),
        contentScale = ContentScale.Crop, onSuccess = { loaded = true }, onError = { loaded = false })
    }
  }
  if (preview && previewClose != null) {
    var failed by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { preview = false }, title = { Text(description) },
      text = {
        if (failed) Text(unavailable)
        else AsyncImage(uri, description, Modifier.fillMaxWidth().heightIn(max = 420.dp),
          contentScale = ContentScale.Fit, onError = { failed = true })
      },
      confirmButton = { TextButton(onClick = { preview = false }) { Text(previewClose) } })
  }
}
