package com.example

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.util.BusinessProfile
import com.example.util.FinanceTransactionReceipt
import org.junit.Assert.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FinanceTransactionReceiptShareTest {
  @Before
  @After
  fun clearFileProviderPaths() {
    // Robolectric creates a different cache directory for each test, with the same provider authority.
    val cache = ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache")
    synchronized(cache) { cache.clear() }
  }

  @Test
  fun topExpenseSharesAReadablePngWithoutAProofAttachmentOrTextPayload() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val transaction = Transaction(title = "Fuel", amount = 1250.0, type = TransactionType.EXPENSE,
      category = "Transport", icon = "", accountName = "Cash", recipientInfo = "Fuel station",
      transactionRef = "b442431c-fcf5-4394-8bc5-52fc80c56138")
    val profile = BusinessProfile(businessName = "Aster Traders", phone = "0300 1234567")
    val content = FinanceTransactionReceipt.content(transaction, "Rs", profile, false)
    assertTrue(content.contains("Aster Traders"))
    assertTrue(content.contains("Fuel station"))
    assertTrue(content.contains("Rs 1,250.00"))
    assertFalse(content.contains(transaction.transactionRef))

    val send = FinanceTransactionReceipt.shareIntent(context, transaction, "Rs", profile, false)
    assertEquals(Intent.ACTION_SEND, send.action)
    assertEquals("image/png", send.type)
    assertFalse(send.hasExtra(Intent.EXTRA_TEXT))
    assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    @Suppress("DEPRECATION")
    val receipt = requireNotNull(send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
    assertEquals(receipt, send.clipData?.getItemAt(0)?.uri)
    val bitmap = requireNotNull(context.contentResolver.openInputStream(receipt)?.use { BitmapFactory.decodeStream(it) })
    try { assertTrue(bitmap.width > 0 && bitmap.height > 0) } finally { bitmap.recycle() }
  }
}
