package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.util.PaymentProofImage
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PaymentProofImageTest {
  @Test fun imageLargerThanActivationLimitIsPreparedForSharing() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val screenshot = File.createTempFile("payment-test-", ".png", context.cacheDir)
    val bitmap = Bitmap.createBitmap(3500, 2500, Bitmap.Config.ARGB_8888)
    try {
      bitmap.eraseColor(android.graphics.Color.WHITE)
      screenshot.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
      assertTrue(screenshot.length() > 16_000)
      val uri = PaymentProofImage.prepare(context, Uri.fromFile(screenshot))
      assertEquals("content", uri.scheme)
      assertEquals("image/jpeg", context.contentResolver.getType(uri))
      val resized = context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) }
      try {
        assertTrue(resized.width in 1..2250)
        assertTrue(resized.height in 1..2250)
      } finally { resized.recycle() }
    } finally {
      screenshot.delete()
      bitmap.recycle()
    }
  }
}
