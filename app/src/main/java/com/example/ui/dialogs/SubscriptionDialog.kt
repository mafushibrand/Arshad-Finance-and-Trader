package com.example.ui.dialogs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.business.SubscriptionPolicy
import com.example.business.AppBrand
import com.example.util.PaymentProofImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDialog(state:SubscriptionState,language:AppLanguage,onDismiss:()->Unit,
  importFile:(Uri,(String?)->Unit)->Unit,onUsePersonal:()->Unit={},onStartBusiness:()->Unit={}) {
  val ur=language==AppLanguage.URDU
  fun t(en:String,u:String)=if(ur)u else en
  val context=LocalContext.current;val clipboard=LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var preparingProof by remember { mutableStateOf(false) }
  val activationTypes = arrayOf("text/plain", "application/json", "application/octet-stream")
  var plan by rememberSaveable { mutableStateOf("YEARLY") }
  var method by rememberSaveable { mutableStateOf("") }
  var checkout by rememberSaveable { mutableStateOf(false) }
  val paidAccess = state.isActivated && state.hasBusinessAccess
  val activeTrial = !state.developerAccess && !paidAccess && state.hasBusinessAccess
  val newTrial = SubscriptionPolicy.canStartTrial(state, System.currentTimeMillis())
  val amount = if (plan == "YEARLY") state.yearlyPricePkr else state.monthlyPricePkr
  val annualSaving = SubscriptionPolicy.yearlySaving(state)
  fun price(value: Int) = "PKR " + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(value)
  var proof by remember {mutableStateOf<Uri?>(null)};var reference by remember {mutableStateOf("")};var message by remember {mutableStateOf("")}
  val merchant=remember(state.merchantConfig,state.merchantTitle,state.merchantContact,state.merchantJazzCash,state.merchantMeezanIban){
    runCatching {
      val title=state.merchantTitle.trim()
      val contact=state.merchantContact.trim().replace(" ","").replace("-","")
      val jazz=state.merchantJazzCash.trim().replace(" ","").replace("-","")
      val iban=state.merchantMeezanIban.trim().replace(" ","").uppercase()
      require(title.isNotBlank() && contact.matches(Regex("[+]?[0-9]{10,15}")))
      require(jazz.matches(Regex("[+]?[0-9]{10,15}")) || iban.matches(Regex("PK[0-9A-Z]{22}")))
      org.json.JSONObject().put("type","merchant").put("title",title).put("contact",contact).put("jazzcash",jazz).put("meezanIban",iban)
    }.getOrNull() ?: runCatching { SubscriptionPolicy.merchant(state.merchantConfig) }.getOrNull()
  }
  val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      val mime = context.contentResolver.getType(uri).orEmpty()
      val wrongFile = t("Choose a signed activation file. Use the separate receipt button for screenshots.",
        "دستخط شدہ ایکٹیویشن فائل منتخب کریں۔ اسکرین شاٹ کے لیے رسید کا الگ بٹن استعمال کریں۔")
      if (mime.startsWith("image/") || mime == "application/pdf") message = wrongFile
      else importFile(uri) { error ->
        message = when {
          error == null -> t("Verified file applied. You can continue.", "تصدیق شدہ فائل لگ گئی۔ آپ جاری رکھ سکتے ہیں۔")
          error.equals("File too large", ignoreCase = true) -> wrongFile
          else -> error
        }
      }
    }
  }
  val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) scope.launch {
      preparingProof = true
      message = ""
      try {
        proof = withContext(Dispatchers.IO) { PaymentProofImage.prepare(context, uri) }
      } catch (cancelled: CancellationException) {
        throw cancelled
      } catch (_: Exception) {
        message = t("Could not read this receipt. Choose a valid image.", "یہ رسید پڑھی نہیں جا سکی۔ درست تصویر منتخب کریں۔")
      } finally {
        preparingProof = false
      }
    }
  }
  val paymentMethods = listOf("JazzCash" to "jazzcash", "Meezan Bank" to "meezanIban")
    .filter { (_, key) -> merchant?.optString(key).orEmpty().isNotBlank() }
  LaunchedEffect(paymentMethods) {
    if (paymentMethods.none { it.first == method }) method = paymentMethods.firstOrNull()?.first.orEmpty()
  }
  val accountConfigured = paymentMethods.any { it.first == method }
  fun share(addon:String="") {
    if(merchant==null){message=t("Receiving account setup is pending. Do not pay yet.","وصولی اکاؤنٹ کا سیٹ اپ باقی ہے۔ ابھی ادائیگی نہ کریں۔");return}
    val selectedAccount=if(method=="JazzCash")merchant.optString("jazzcash") else merchant.optString("meezanIban")
    if(addon.isEmpty() && selectedAccount.isBlank()){message=t("This payment method is not configured. Choose the configured method.","یہ ادائیگی کا طریقہ درج نہیں۔ دستیاب طریقہ منتخب کریں۔");return}
    if(addon.isEmpty() && (proof==null||reference.isBlank())) {message=t("Choose payment screenshot and enter transaction reference.","ادائیگی کی تصویر منتخب کریں اور ٹرانزیکشن نمبر درج کریں۔");return}
    val text=AppBrand.name+" • "+(if(addon.isEmpty())"Payment verification" else "Add-on request: $addon")+"\nContact: "+merchant.optString("contact")+"\nPhone ID: "+state.deviceId+"\nPlan: "+plan+"\nAmount: Rs. "+amount+"\nMethod: "+method+"\nReference: "+reference
    runCatching {
      val intent=Intent(Intent.ACTION_SEND).apply {type=if(proof!=null&&addon.isEmpty())"image/jpeg" else "text/plain";putExtra(Intent.EXTRA_TEXT,text);if(proof!=null&&addon.isEmpty()){putExtra(Intent.EXTRA_STREAM,proof);clipData=android.content.ClipData.newRawUri("Payment proof",proof);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)}}
      context.startActivity(Intent.createChooser(intent,t("Send to ","یہاں بھیجیں: ")+merchant.optString("contact")))
    }.onFailure {message=t("No sharing app available","بھیجنے کی ایپ دستیاب نہیں")}
  }
  val scroll = rememberScrollState()
  LaunchedEffect(checkout) { scroll.scrollTo(0) }
  Dialog(onDismissRequest={ if (checkout) checkout = false else onDismiss() },properties=DialogProperties(usePlatformDefaultWidth=false)) {
    Scaffold(containerColor=MaterialTheme.colorScheme.background,topBar={TopAppBar(title={Text(if (checkout) t("Business payment", "کاروباری ادائیگی") else t("Plans and pricing", "پلان اور قیمتیں"),fontWeight=FontWeight.Bold)},navigationIcon={IconButton(onClick={ if (checkout) checkout = false else onDismiss() }) { Icon(if (checkout) Icons.Default.ArrowBack else Icons.Default.Close, t("Back", "واپس")) }})}) {padding->
      Column(Modifier.padding(padding).fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 12.dp).testTag("subscription_screen"),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        if (!checkout) {
          ElevatedCard(Modifier.fillMaxWidth().testTag("plan_free_personal")) {
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(t("Personal Khata", "ذاتی کھاتہ"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(t("PKR 0 · Always free", "۰ روپے · ہمیشہ مفت"), style = MaterialTheme.typography.titleMedium)
              PlanFeature(t("Personal ledgers, money given and received", "ذاتی حساب، دی گئی اور وصول شدہ رقم"))
              PlanFeature(t("Share dated receipts and statements", "تاریخ وار رسیدیں اور اسٹیٹمنٹ شیئر کریں"))
              PlanFeature(t("Import previous records, back up and restore on this device", "پرانا ریکارڈ درآمد کریں، بیک اپ لیں اور بحال کریں"))
              OutlinedButton(onClick = onUsePersonal, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .testTag("continue_free_personal_khata")) { Text(t("Use free Personal Khata", "مفت ذاتی کھاتہ استعمال کریں")) }
            }
          }
          Text(t("Business", "کاروبار"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          if (paidAccess || activeTrial) {
            Text(if (paidAccess) t("Business plan active", "بزنس پلان فعال ہے")
              else t("Trial • ${state.remainingDays} days left", "ٹرائل • ${state.remainingDays} دن باقی"))
          }
          PlanFeature(t("Retail and service billing, POS and inventory", "ریٹیل اور سروس بلنگ، پی او ایس اور اسٹاک"))
          PlanFeature(t("Customer and supplier Khata, Roznamcha and reports", "گاہک اور سپلائر کا کھاتہ، روزنامچہ اور رپورٹس"))
          PlanFeature(t("Business Studio templates and PDF / PNG export", "بزنس اسٹوڈیو ٹیمپلیٹس اور PDF / PNG ایکسپورٹ"))
          if (newTrial || paidAccess || activeTrial) {
            OutlinedButton(onClick = onStartBusiness, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
              Text(if (newTrial) t("Start 30-day business trial", "کاروبار کا ۳۰ دن مفت ٹرائل شروع کریں")
                else t("Open business workspace", "کاروباری ورک اسپیس کھولیں"))
            }
          }
          PriceOption(t("Monthly plan", "ماہانہ پلان"), price(state.monthlyPricePkr) + t(" / month", " / ماہ"),
            t("One month of Business access", "ایک ماہ کی کاروباری رسائی"), plan == "MONTHLY") { if (plan != "MONTHLY") { plan = "MONTHLY"; proof = null; reference = "" } }
          PriceOption(t("Yearly plan", "سالانہ پلان"), price(state.yearlyPricePkr) + t(" / year", " / سال"),
            if (annualSaving > 0) t("Save ${price(annualSaving)} compared with 12 monthly payments",
              "۱۲ ماہانہ ادائیگیوں کے مقابلے میں ${price(annualSaving)} کی بچت")
            else t("One year of Business access", "ایک سال کی کاروباری رسائی"), plan == "YEARLY") { if (plan != "YEARLY") { plan = "YEARLY"; proof = null; reference = "" } }
          Button(onClick = { checkout = true; message = "" }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .testTag("customer_payment_checkout")) { Text(t("Continue to payment", "ادائیگی کے لیے آگے بڑھیں")) }
          OutlinedButton(onClick = { filePicker.launch(activationTypes) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("import_signed_activation")) {
            Text(t("Already have an activation file?", "ایکٹیویشن فائل موجود ہے؟"))
          }
          if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        } else {
          Text(price(amount), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
          Text(if (plan == "YEARLY") t("Yearly Business plan", "سالانہ بزنس پلان") else t("Monthly Business plan", "ماہانہ بزنس پلان"))
          Text(t("Choose a receiving account", "وصولی اکاؤنٹ منتخب کریں"), style = MaterialTheme.typography.titleLarge)
          if (paymentMethods.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            paymentMethods.forEach { (name, _) ->
              FilterChip(selected = method == name, onClick = { method = name; proof = null; reference = ""; message = "" },
                label = { Text(name) })
            }
          }
          if(merchant==null)Text(t("Payment receiving details are not configured yet. Please wait for verified account details.","ادائیگی وصول کرنے کی تفصیل ابھی درج نہیں۔ تصدیق شدہ اکاؤنٹ تفصیل کا انتظار کریں۔"),color=MaterialTheme.colorScheme.error)
          else {
            val account=if(method=="JazzCash")merchant.optString("jazzcash") else merchant.optString("meezanIban")
            Text(merchant.optString("title"),style=MaterialTheme.typography.titleMedium)
            Text(if(account.isBlank())t("This payment method is not configured","اس ادائیگی کا اکاؤنٹ درج نہیں") else account)
            if(account.isNotBlank())OutlinedButton(onClick={clipboard.setText(AnnotatedString(account));message=t("Account copied","اکاؤنٹ کاپی ہو گیا")},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Icon(Icons.Default.ContentCopy,null);Text(t("Copy account number","اکاؤنٹ نمبر کاپی کریں"))}
            Text(t("Only pay to this verified account. Review the name and amount in your banking app.","صرف اس تصدیق شدہ اکاؤنٹ میں ادائیگی کریں۔ بینک ایپ میں نام اور رقم دیکھیں۔"))
          }
          HorizontalDivider()
          Text(t("Payment receipt", "ادائیگی کی رسید"), style = MaterialTheme.typography.titleLarge)
          OutlinedButton(onClick = { proofPicker.launch(arrayOf("image/*")) }, enabled = !preparingProof,
            modifier = Modifier.fillMaxWidth().testTag("pick_payment_receipt")) {
            Icon(Icons.Default.AddPhotoAlternate, null)
            Spacer(Modifier.width(7.dp))
            Text(when {
              preparingProof -> t("Preparing image…", "تصویر تیار ہو رہی ہے…")
              proof != null -> t("Receipt selected · change image", "رسید منتخب ہے · تصویر بدلیں")
              else -> t("Choose receipt image", "رسید کی تصویر منتخب کریں")
            })
          }
          if (accountConfigured) {
            BusinessField(reference, t("Transaction reference", "ٹرانزیکشن نمبر")) { reference = it; message = "" }
            Button(onClick = { share() }, enabled = !preparingProof && reference.isNotBlank() && proof != null,
              modifier = Modifier.fillMaxWidth()) {
              Icon(Icons.Default.Share, null)
              Spacer(Modifier.width(7.dp))
              Text(t("Send proof for verification", "تصدیق کے لیے رسید بھیجیں"))
            }
          }
          Text(if (accountConfigured)
            t("After verification, use the signed activation file you receive.", "تصدیق کے بعد موصول ہونے والی دستخط شدہ ایکٹیویشن فائل استعمال کریں۔")
            else t("Sending opens once a verified receiving account is available.", "تصدیق شدہ وصولی اکاؤنٹ دستیاب ہونے کے بعد رسید بھیجی جا سکے گی۔"),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          HorizontalDivider()
          Text(t("Activate with a verified file","تصدیق شدہ فائل سے ایکٹیویٹ کریں"),style=MaterialTheme.typography.titleLarge)
          Button(onClick={filePicker.launch(activationTypes)},modifier=Modifier.fillMaxWidth().heightIn(min=54.dp).testTag("checkout_signed_activation")){Icon(Icons.Default.VerifiedUser,null);Text(t("Choose activation / setup file","ایکٹیویشن / سیٹ اپ فائل منتخب کریں"))}
          OutlinedButton(onClick={clipboard.setText(AnnotatedString(state.deviceId));message=t("Phone ID copied","فون آئی ڈی کاپی ہو گئی")},modifier=Modifier.fillMaxWidth()){Text(t("Copy phone ID","فون آئی ڈی کاپی کریں"))}
          HorizontalDivider()
          Text(t("Optional add-ons","اختیاری اضافے"),style=MaterialTheme.typography.titleMedium)
          val addOns = listOf("Installment plan" to "قسطوں کا پلان", "Multi-branch / Multi-outlet" to "کئی برانچیں / دکانیں", "Custom reports" to "حسب ضرورت رپورٹس")
          if (merchant != null) {
            addOns.forEach { (en, urdu) -> OutlinedButton(onClick = { share(en) }, modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(t(en,urdu))} }
          } else {
            Text(addOns.joinToString(" • ") { (en, urdu) -> t(en, urdu) }, style=MaterialTheme.typography.bodyMedium)
            Text(t("Requests open when verified contact details are available.", "تصدیق شدہ رابطہ دستیاب ہونے پر درخواست بھیج سکیں گے۔"),
              style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if(message.isNotBlank()) Text(message,color=MaterialTheme.colorScheme.primary)
        }
      }
    }
  }
}
@Composable
private fun PriceOption(title:String,price:String,subtitle:String,selected:Boolean,click:()->Unit) {
  Card(onClick=click,shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=if(selected)MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)) {
    Row(Modifier.fillMaxWidth().padding(18.dp)) {RadioButton(selected,click);Column(Modifier.weight(1f)){Text(title,style=MaterialTheme.typography.titleMedium);Text(price,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text(subtitle,style=MaterialTheme.typography.bodyMedium)}}
  }
}

@Composable
private fun PlanFeature(label: String) {
  Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
    Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
    Text(label, style = MaterialTheme.typography.bodyMedium)
  }
}
