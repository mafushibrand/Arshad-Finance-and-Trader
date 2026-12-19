package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

internal object PaymentProofImage {
  fun prepare(context: Context, source: Uri): Uri {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    requireNotNull(resolver.openInputStream(source)).use { BitmapFactory.decodeStream(it, null, bounds) }
    require(bounds.outWidth > 0 && bounds.outHeight > 0)
    val scaled = BitmapFactory.Options()
    while (maxOf(bounds.outWidth, bounds.outHeight) / scaled.inSampleSize.coerceAtLeast(1) > 2250) {
      scaled.inSampleSize = scaled.inSampleSize.coerceAtLeast(1) * 2
    }
    val image = requireNotNull(resolver.openInputStream(source)).use {
      requireNotNull(BitmapFactory.decodeStream(it, null, scaled))
    }
    val folder = File(context.cacheDir, "payment-proof").apply { mkdirs() }
    val file = File.createTempFile("receipt-", ".jpg", folder)
    try {
      file.outputStream().use { check(image.compress(Bitmap.CompressFormat.JPEG, 86, it)) }
      return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    } catch (error: Exception) {
      file.delete()
      throw error
    } finally {
      image.recycle()
    }
  }
}
