package com.example.util

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.widget.Toast
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.Invoice
import com.example.business.PaymentReminderCopy
import com.example.business.PaymentPromise
import com.example.data.model.AppLanguage
import com.example.data.local.BusinessPreferences
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/** Wrapped text and measured height keep long item names and Urdu inside the saved receipt. */
object ThermalReceiptImage {
  fun text(invoice: Invoice, profile: BusinessProfile, currency: String, appLanguage: AppLanguage = AppLanguage.URDU): String {
    val isUrdu = appLanguage == AppLanguage.URDU
    fun money(n:Double)=String.format(Locale.US,"%s %,.2f",currency,n)
    val date=SimpleDateFormat("yyyy-MM-dd | hh:mm a",if(isUrdu) Locale("ur","PK") else Locale.ENGLISH).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date(invoice.dateMillis))
    val body = buildString {
      appendLine(invoice.businessName.ifBlank {profile.businessName})
      val address=invoice.businessAddress.ifBlank {profile.address};if(address.isNotBlank())appendLine(address)
      val phone=invoice.businessPhone.ifBlank {profile.phone};if(phone.isNotBlank())appendLine(phone)
      appendLine("────────────────────────")
      appendLine("INVOICE / بل کی تفصیل")
      appendLine("Bill / بل: ${invoice.invoiceNumber}")
      appendLine("Date / تاریخ: $date")
      appendLine("Customer / گاہک: ${invoice.customerName}")
      if(invoice.customerPhone.isNotBlank())appendLine(invoice.customerPhone)
      appendLine("────────────────────────")
      invoice.parseItems().forEachIndexed {i,item->
        appendLine("${i+1}. ${item.itemName}")
        appendLine("   ${item.quantity} ${item.unit} × ${money(item.unitPrice)}")
        appendLine("   ${money(item.total)}")
      }
      appendLine("────────────────────────")
      appendLine("Subtotal / رقم: ${money(invoice.subtotal)}")
      if(invoice.discountAmount!=0.0)appendLine("Discount / رعایت: ${money(invoice.discountAmount)}")
      if(invoice.taxAmount!=0.0)appendLine("Tax / ٹیکس: ${money(invoice.taxAmount)}")
      if(invoice.deliveryOrLabour!=0.0)appendLine("Delivery / Labour: ${money(invoice.deliveryOrLabour)}")
      appendLine("TOTAL BILL / کل بل: ${money(invoice.grandTotal)}")
      val returned=(invoice.grandTotal-invoice.netTotal()).coerceAtLeast(0.0)
      if(returned>0){appendLine("Returned / واپس: ${money(returned)}");appendLine("Net bill / موجودہ بل: ${money(invoice.netTotal())}")}
      appendLine("Received / وصول: ${money(invoice.amountPaid)}")
      appendLine("Due / بقایا: ${money(invoice.remainingBalance)}")
      appendLine("Payment / ادائیگی: ${invoice.paymentMethod}")
      if (invoice.remainingBalance > .000001) PaymentPromise.read(invoice.detailsJson)?.let {
        appendLine(PaymentPromise.label(it, isUrdu))
      }
      if(invoice.note.isNotBlank())appendLine("Note / نوٹ: ${invoice.note}")
      appendLine("────────────────────────")
      appendLine("Thank you / شکریہ")
    }
    return if (isUrdu) body
      .replace("INVOICE / بل کی تفصیل", "بل کی تفصیل")
      .replace("Bill / بل:", "بل نمبر:")
      .replace("Date / تاریخ:", "تاریخ:")
      .replace("Customer / گاہک:", "گاہک:")
      .replace("Subtotal / رقم:", "ذیلی رقم:")
      .replace("Discount / رعایت:", "رعایت:")
      .replace("Tax / ٹیکس:", "ٹیکس:")
      .replace("Delivery / Labour:", "ترسیل / مزدوری:")
      .replace("TOTAL BILL / کل بل:", "کل بل:")
      .replace("Returned / واپس:", "واپس شدہ:")
      .replace("Net bill / موجودہ بل:", "خالص بل:")
      .replace("Received / وصول:", "وصول شدہ:")
      .replace("Due / بقایا:", "بقایا:")
      .replace("Payment / ادائیگی:", "ادائیگی:")
      .replace("Thank you / شکریہ", "شکریہ")
      else body
        .replace("INVOICE / بل کی تفصیل", "INVOICE DETAILS")
        .replace("Bill / بل:", "Bill No:")
        .replace("Date / تاریخ:", "Date:")
        .replace("Customer / گاہک:", "Customer:")
        .replace("Subtotal / رقم:", "Subtotal:")
        .replace("Discount / رعایت:", "Discount:")
        .replace("Tax / ٹیکس:", "Tax:")
        .replace("Delivery / Labour:", "Delivery / Labour:")
        .replace("TOTAL BILL / کل بل:", "TOTAL BILL:")
        .replace("Returned / واپس:", "Returned:")
        .replace("Net bill / موجودہ بل:", "Net bill:")
        .replace("Received / وصول:", "Received:")
        .replace("Due / بقایا:", "Due:")
        .replace("Payment / ادائیگی:", "Payment:")
        .replace("Thank you / شکریہ", "Thank you")
  }
  private fun thermalReceiptPage(
    title: String, body: String, footer: ReceiptFooter, seal: ReceiptSeal?,
    shop: String, urdu: Boolean
  ): Bitmap {
    val width = 720
    val inset = 42f
    val columnWidth = width - 2 * inset
    val ink = Color.rgb(26, 45, 43)
    val soft = Color.rgb(224, 233, 230)
    val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = soft; strokeWidth = 2f }
    fun layout(value: String, size: Float, bold: Boolean, center: Boolean = false): StaticLayout {
      val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
      }
      return StaticLayout.Builder.obtain(value, 0, value.length, paint, columnWidth.toInt())
        .setAlignment(if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
        .setIncludePad(true).setLineSpacing(5f, 1f).build()
    }
    val heading = layout(title, 36f, true)
    val details = layout(body, 27f, false)
    val signature = layout(footer.text, 22f, false, center = true)
    val footerTop = 34 + heading.height + 30 + details.height + (if (seal != null) 174 else 22)
    val bitmap = Bitmap.createBitmap(width, footerTop + signature.height + 34, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)
    fun draw(layout: StaticLayout, top: Float) {
      val saved = canvas.save()
      canvas.translate(inset, top)
      layout.draw(canvas)
      canvas.restoreToCount(saved)
    }
    draw(heading, 34f)
    canvas.drawLine(inset, 34f + heading.height + 8, width - inset, 34f + heading.height + 8, rule)
    val detailsTop = 34f + heading.height + 22
    draw(details, detailsTop)
    seal?.draw(canvas, width / 2f, detailsTop + details.height + 85, 65f, shop, urdu)
    canvas.drawLine(inset, footerTop.toFloat(), width - inset, footerTop.toFloat(), rule)
    draw(signature, footerTop + 14f)
    return bitmap
  }
  fun bitmap(invoice:Invoice,profile:BusinessProfile,currency:String,appLanguage: AppLanguage = AppLanguage.URDU,accentColor:Int = Color.rgb(8,107,77),context:Context?=null):Bitmap {
    val heading=if(appLanguage==AppLanguage.URDU) "رسید / INVOICE" else "INVOICE RECEIPT"
    return receiptBitmap(heading,text(invoice,profile,currency,appLanguage),profile,context,
      ReceiptSeal.invoice(invoice), invoice.businessName.ifBlank { profile.businessName }, appLanguage == AppLanguage.URDU)
  }
  private fun selectedAccent(context:Context):Int {
    val id=context.getSharedPreferences("app_theme",Context.MODE_PRIVATE).getString("selected_theme","default") ?: "default"
    if(id.startsWith("custom:")) return runCatching { android.graphics.Color.parseColor("#"+id.removePrefix("custom:")) }.getOrDefault(Color.rgb(8,107,77))
    return when(id) {
      "pakistan" -> Color.rgb(0,107,69); "eid" -> Color.rgb(8,127,112); "ramadan" -> Color.rgb(69,84,163)
      "milad" -> Color.rgb(8,124,85); "awareness" -> Color.rgb(184,50,128); "ocean" -> Color.rgb(23,105,170)
      "royal" -> Color.rgb(101,66,166); "sunrise" -> Color.rgb(180,83,42); else -> Color.rgb(8,107,77)
    }
  }
  fun file(context:Context,invoice:Invoice,profile:BusinessProfile,currency:String):File {
    val folder=File(context.filesDir,"bill-images").apply {mkdirs()}
    val safe=invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"),"_").take(70)
    val file=File(folder,"Bill_${invoice.id}_${safe}.png")
    val language = BusinessPreferences(context).read("language", AppLanguage.URDU)
    val bmp=bitmap(invoice,profile,currency,language,selectedAccent(context),context)
    try {file.outputStream().use {check(bmp.compress(Bitmap.CompressFormat.PNG,100,it))}} finally {bmp.recycle()}
    return file
  }
  fun save(context:Context,destination:Uri,invoice:Invoice,profile:BusinessProfile,currency:String) {
    val file=file(context,invoice,profile,currency)
    context.contentResolver.openOutputStream(destination,"wt").use {out->requireNotNull(out);file.inputStream().use {it.copyTo(out)}}
  }
  /** Creates a JPEG copy of the exact thermal-layout receipt for WhatsApp. */
  internal fun whatsappImageFile(
    context: Context,
    invoice: Invoice,
    profile: BusinessProfile,
    currency: String
  ): File {
    val folder = File(context.cacheDir, "thermal-whatsapp").apply { mkdirs() }
    val safe = invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").take(70)
    val imageFile = File(folder, "Thermal_${invoice.id}_${safe}_${UUID.randomUUID()}.jpg")
    val language = BusinessPreferences(context).read("language", AppLanguage.URDU)
    val receipt = bitmap(invoice, profile, currency, language, selectedAccent(context), context)
    try {
      imageFile.outputStream().use { output ->
        check(receipt.compress(Bitmap.CompressFormat.JPEG, 96, output)) {
          "Could not encode thermal receipt image"
        }
      }
    } finally {
      receipt.recycle()
    }
    return imageFile
  }

  /**
   * Shares the thermal receipt as one image/jpeg stream. WhatsApp receives
   * the content URI with explicit read permission; no text-only payload is
   * mixed into the image share.
   */
  fun share(context: Context, invoice: Invoice, profile: BusinessProfile, currency: String) {
    val imageFile = whatsappImageFile(context, invoice, profile, currency)
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      imageFile
    )
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/jpeg"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = android.content.ClipData.newUri(
        context.contentResolver,
        "Thermal receipt",
        uri
      )
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    // Prefer WhatsApp; support WhatsApp Business as a fallback.
    val targets = listOf("com.whatsapp", "com.whatsapp.w4b")
    var shared = false
    for (target in targets) {
      try {
        context.startActivity(Intent(sendIntent).setPackage(target))
        shared = true
        break
      } catch (_: ActivityNotFoundException) {
      } catch (_: SecurityException) {
      }
    }
    if (!shared) context.startActivity(Intent.createChooser(sendIntent, "Share thermal receipt").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context, "Receipt image ready / رسید کی تصویر تیار ہے", Toast.LENGTH_SHORT).show()
  }


  private fun receiptBitmap(title: String, statement: String, profile: BusinessProfile? = null,
    context: Context? = null, seal: ReceiptSeal? = null, shop: String = profile?.businessName.orEmpty(),
    urdu: Boolean = context?.let { BusinessPreferences(it).read("language", AppLanguage.URDU) == AppLanguage.URDU } ?: false
  ): Bitmap = thermalReceiptPage(title.trim(), com.example.business.AppBrand.receiptBody(statement),
    ReceiptFooter.load(context), seal, shop, urdu)

  internal fun khataStatementImageFile(context: Context, title: String, statement: String, profile:BusinessProfile?=null): File {
    val bitmap = receiptBitmap(title, statement, profile, context)
    val folder=File(context.cacheDir,"khata-whatsapp").apply { mkdirs() }
    val image=File(folder,"Khata_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png")
    try { image.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG,100,output)) { "Receipt image creation failed" } } }
    finally { bitmap.recycle() }
    return image
  }
  /** Share one transaction from fixed fields; statement rows cannot enter this API. */
  fun shareSingleTransactionReceipt(context:Context,title:String,businessName:String,receiptRef:String,partyLabel:String,partyName:String,transactionLabel:String,transactionValue:String,amountLabel:String,amount:String,dateLabel:String,date:String,accountLabel:String="Account",account:String="",detailsLabel:String="Details",details:String="",balanceLabel:String="Balance",balance:String="",stamp:String,profile:BusinessProfile?=null,pdf:Boolean=false) {
    val content=TransactionReceiptContent.build(businessName,receiptRef,partyLabel,partyName,transactionLabel,transactionValue,amountLabel,amount,dateLabel,date,accountLabel,account,detailsLabel,details,balanceLabel,balance,stamp = "")
    val send = singleTransactionReceiptIntent(context, title, content, profile ?: BusinessProfile(businessName = businessName), ReceiptSeal.transaction(stamp), pdf)
    shareTransactionImage(context, send)
  }

  internal fun singleTransactionReceiptIntent(
    context: Context, title: String, content: String, profile: BusinessProfile, seal: ReceiptSeal? = null, pdf: Boolean = false
  ): Intent {
    val bitmap = receiptBitmap(title, content, profile, context, seal)
    val folder = File(context.cacheDir, "khata-whatsapp").apply { mkdirs() }
    val image = File(folder, "TransactionReceipt_${UUID.randomUUID()}.${if (pdf) "pdf" else "png"}")
    try {
      image.outputStream().use { out ->
        if (pdf) writeReceiptPdf(bitmap, out)
        else check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Receipt image creation failed" }
      }
    } finally {
      bitmap.recycle()
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", image)
    return Intent(Intent.ACTION_SEND).apply {
      type = if (pdf) "application/pdf" else "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = android.content.ClipData.newUri(context.contentResolver, "Single transaction receipt", uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  private fun writeReceiptPdf(bitmap: Bitmap, out: java.io.OutputStream) {
    val document = android.graphics.pdf.PdfDocument()
    try {
      val page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create())
      val scale = minOf(547f / bitmap.width, 794f / bitmap.height)
      val left = (595f - bitmap.width * scale) / 2
      page.canvas.drawBitmap(bitmap, null, RectF(left, 24f, left + bitmap.width * scale, 24f + bitmap.height * scale),
        Paint(Paint.FILTER_BITMAP_FLAG))
      document.finishPage(page)
      document.writeTo(out)
    } finally {
      document.close()
    }
  }

  internal fun shareTransactionImage(context: Context, send: Intent) {
    context.startActivity(Intent.createChooser(send, "Share transaction receipt / لین دین کی رسید شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  /** Branded reminder card for WhatsApp; includes a caption and a shareable image. */
  fun sharePaymentReminder(context:Context,profile:BusinessProfile,partyName:String,amount:Double,currency:String,isUrdu:Boolean,isSupplier:Boolean=false,
    promisedDate: Long? = null, email: String = "") {
    val date=SimpleDateFormat("dd MMM yyyy",Locale("en","PK")).apply { timeZone=TimeZone.getTimeZone("Asia/Karachi") }.format(Date())
    val caption=PaymentReminderCopy.message(partyName,amount,currency,profile.businessName,profile.phone,date,isUrdu,isSupplier,promisedDate,ReceiptFooter.load(context).text)
    val bmp = paymentReminderBitmap(context, profile, partyName, amount, currency, date, isUrdu, isSupplier, promisedDate)
    val folder=File(context.cacheDir,"payment-reminders").apply { mkdirs() };val image=File(folder,"Reminder_"+System.currentTimeMillis()+"_"+UUID.randomUUID()+".png")
    try { image.outputStream().use { out -> check(bmp.compress(Bitmap.CompressFormat.PNG,100,out)) { "Reminder image creation failed" } } } finally { bmp.recycle() }
    val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",image)
    val send=Intent(Intent.ACTION_SEND).apply { type="image/png";putExtra(Intent.EXTRA_STREAM,uri);putExtra(Intent.EXTRA_TEXT,caption);if(email.isNotBlank())putExtra(Intent.EXTRA_EMAIL,arrayOf(email));putExtra(Intent.EXTRA_SUBJECT,if(isUrdu) "ادائیگی کی یاد دہانی" else "Payment reminder");clipData=android.content.ClipData.newUri(context.contentResolver,"Payment reminder card",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(Intent.createChooser(send,if(isUrdu) "ادائیگی کی یاد دہانی شیئر کریں" else "Share payment reminder").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context,if(isUrdu) "خوبصورت یاددہانی کارڈ تیار ہے" else "Branded reminder card is ready",Toast.LENGTH_SHORT).show()
  }

  internal fun paymentReminderBitmap(context: Context, profile: BusinessProfile, partyName: String,
    amount: Double, currency: String, date: String, urdu: Boolean, supplier: Boolean,
    promisedDate: Long? = null): Bitmap {
    fun w(en: String, ur: String) = if (urdu) ur else en
    val width = 1080
    val inset = 88
    val textWidth = width - inset * 2
    val primary = profile.brandPrimaryColorHex.toInt()
    val darkBrand = Color.rgb(Color.red(primary) * 64 / 100, Color.green(primary) * 64 / 100, Color.blue(primary) * 64 / 100)
    val ink = Color.rgb(24, 40, 51)
    val muted = Color.rgb(67, 83, 95)
    fun text(value: String, size: Float, color: Int, bold: Boolean = false, maxWidth: Int = textWidth): StaticLayout {
      val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
      }
      return StaticLayout.Builder.obtain(value, 0, value.length, paint, maxWidth)
        .setTextDirection(if(urdu) android.text.TextDirectionHeuristics.FIRSTSTRONG_RTL else android.text.TextDirectionHeuristics.FIRSTSTRONG_LTR)
        .setIncludePad(true).setLineSpacing(2f, 1.12f).build()
    }
    val logo = profile.logoImageUri.takeIf(String::isNotBlank)?.let { raw ->
      runCatching { context.contentResolver.openInputStream(Uri.parse(raw))?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
      } }.getOrNull()
    }
    val title = com.example.business.AppBrand.distinctIssuer(profile.businessName).takeIf(String::isNotBlank)?.let {
      text(it, 44f, Color.WHITE, true, if (logo != null) textWidth - 118 else textWidth)
    }
    val heading = text(if (supplier) w("Supplier payment reminder", "سپلائر ادائیگی کی یاد دہانی")
      else w("Payment reminder", "ادائیگی کی یاد دہانی"), 30f, Color.WHITE)
    val name = partyName.ifBlank { w("Valued customer", "معزز صارف") }
    val recipient = text(w("Dear $name", "محترم $name"), 38f, ink, true)
    val dateLine = text(w("Date $date", "تاریخ $date"), 27f, muted)
    val amountLabel = text(if (supplier) w("Amount payable to you", "آپ کو قابلِ ادائیگی رقم")
      else w("Outstanding balance", "واجب الادا رقم"), 29f, muted, maxWidth = textWidth - 64)
    val amountLine = text(String.format(Locale.US, "%s %,.2f",currency,amount), 65f, darkBrand, true, textWidth - 64)
    val promiseLine = promisedDate?.let { text(PaymentPromise.label(it, urdu), 32f, darkBrand, true) }
    val instructions = text(PaymentReminderCopy.instructions(urdu, supplier, promisedDate != null), 34f, ink)
    val contact = text(listOf(profile.phone, profile.address).filter(String::isNotBlank).joinToString("\n"), 28f, muted)
    val banner = 72 + maxOf(title?.height ?: 0, if (logo == null) 0 else 92) + heading.height + 52
    val amountHeight = 54 + amountLabel.height + amountLine.height
    val footer = text(ReceiptFooter.load(context).text, 24f, ink)
    val height = banner + recipient.height + dateLine.height + amountHeight + instructions.height +
      contact.height + footer.height + 292 + (promiseLine?.let { it.height + 16 } ?: 0)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    canvas.drawColor(Color.WHITE)
    paint.color = darkBrand
    canvas.drawRect(0f, 0f, width.toFloat(), banner.toFloat(), paint)
    fun draw(layout: StaticLayout, x: Float, y: Float) {
      canvas.save()
      canvas.translate(x, y)
      layout.draw(canvas)
      canvas.restore()
    }
    if (logo != null) {
      val scale = minOf(92f / logo.width, 92f / logo.height)
      canvas.drawBitmap(logo, null, RectF(inset.toFloat(), 48f, inset + logo.width * scale, 48f + logo.height * scale),
        Paint(Paint.FILTER_BITMAP_FLAG))
      logo.recycle()
    }
    title?.let { draw(it, if (logo == null) inset.toFloat() else inset + 118f, 48f) }
    draw(heading, inset.toFloat(), banner - heading.height - 30f)
    var y = banner + 35f
    draw(recipient, inset.toFloat(), y)
    y += recipient.height + 8
    draw(dateLine, inset.toFloat(), y)
    y += dateLine.height + 35
    paint.color = 0xFFF0F5F5.toInt()
    canvas.drawRoundRect(RectF(inset.toFloat(), y, width - inset.toFloat(), y + amountHeight), 26f, 26f, paint)
    draw(amountLabel, inset + 32f, y + 20f)
    draw(amountLine, inset + 32f, y + 25f + amountLabel.height)
    y += amountHeight + 38
    if (promiseLine != null) {
      draw(promiseLine, inset.toFloat(), y)
      y += promiseLine.height + 16
    }
    draw(instructions, inset.toFloat(), y)
    y += instructions.height + 47
    paint.color = 0xFFDCE4E6.toInt()
    canvas.drawRect(inset.toFloat(), y, width - inset.toFloat(), y + 2, paint)
    draw(contact, inset.toFloat(), y + 20)
    draw(footer, inset.toFloat(), (height - footer.height - 28).toFloat())
    return bitmap
  }

  fun shareKhataStatement(context: Context, title: String, statement: String, profile:BusinessProfile?=null) {
    val image=khataStatementImageFile(context,title,statement,profile)
    val uri=FileProvider.getUriForFile(context,context.packageName+".fileprovider",image)
    val send=Intent(Intent.ACTION_SEND).apply {
      type="image/png"
      putExtra(Intent.EXTRA_STREAM,uri)
      clipData=android.content.ClipData.newUri(context.contentResolver,"Khata receipt",uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(send,"Share Khata receipt / کھاتے کی رسید شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    Toast.makeText(context,"Khata receipt image ready / کھاتے کی رسید تیار ہے",Toast.LENGTH_SHORT).show()
  }

}
