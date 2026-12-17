package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val tourInk = Color(0xFF102828)
private val tourCream = Color(0xFFF7F5EF)
private val tourAccent = Color(0xFF286653)
private val tourMint = Color(0xFFE2EFE8)
internal const val TOUR_INTERVAL = 5500L

internal fun nextTourPage(index: Int, count: Int): Int = if (count <= 1) 0 else (index + 1) % count

@Composable
internal fun CustomerFeatureTour(
  urdu: Boolean,
  onClose: (() -> Unit)?,
  onFree: (() -> Unit)?,
  onPlans: (() -> Unit)?,
  onBusiness: (() -> Unit)? = null,
  onVerifyDeveloper: (() -> Unit)? = null,
  onDeveloperSignIn: (() -> Unit)? = null,
  onLanguage: (() -> Unit)? = null
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val context = LocalContext.current
  val items = remember { HomeExperiencePrefs.tourSlides(context) }
  val autoPlay = remember { HomeExperiencePrefs.enabled(context, HomeExperiencePrefs.TOUR_AUTOPLAY) }
  val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
  val pager = rememberPagerState(pageCount = { items.size })
  val dragged by pager.interactionSource.collectIsDraggedAsState()
  val scope = rememberCoroutineScope()
  var paused by remember { mutableStateOf(false) }
  LaunchedEffect(autoPlay, paused, dragged, pager.settledPage, lifecycle) {
    if (autoPlay && !paused && !dragged && items.size > 1 && lifecycle.isAtLeast(Lifecycle.State.RESUMED)) {
      delay(TOUR_INTERVAL)
      pager.animateScrollToPage(nextTourPage(pager.settledPage, items.size))
    }
  }
  BackHandler(enabled = onClose != null) { onClose?.invoke() }
  Column(Modifier.fillMaxSize().background(tourCream).testTag("feature_tour_screen")) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
      if (items.isNotEmpty()) HorizontalPager(pager, modifier = Modifier.matchParentSize().testTag("customer_features"),
        key = { items[it].id }) { index -> TourArtwork(items[index], urdu, Modifier.fillMaxSize()) }
      else Box(Modifier.matchParentSize().background(tourCream), contentAlignment = Alignment.Center) {
        Text(w("Arshad Finance", "ارشد فنانس"), color = tourInk, style = MaterialTheme.typography.headlineMedium)
      }
      Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 15.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(50), color = tourInk) {
          Text(w("Arshad Finance", "ارشد فنانس"), Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = Color.White, fontWeight = FontWeight.Bold)
        }
        if (onClose != null || onLanguage != null) Surface(shape = RoundedCornerShape(50), color = tourInk) {
          if (onClose != null) IconButton(onClick = onClose) { Icon(Icons.Default.Close, w("Close tour", "تعارف بند کریں"), tint = Color.White) }
          else TextButton(onClick = { onLanguage?.invoke() }) { Text(w("اردو", "English"), color = Color.White) }
        }
      }
    }
    Surface(color = tourCream, contentColor = tourInk) {
      Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 18.dp, vertical = 6.dp)) {
        if (items.size > 1) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween) {
          TextButton(onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1 + items.size) % items.size) } }) {
            Text(w("Previous", "پچھلا"), color = tourInk)
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (items.size <= 12) Row(horizontalArrangement = Arrangement.spacedBy(3.dp),
              modifier = Modifier.testTag("tour_page_dots")) {
              repeat(items.size) { page ->
                val active = pager.currentPage == page
                Box(Modifier.size(if (active) 7.dp else 4.dp).clip(CircleShape)
                  .background(if (active) tourAccent else tourAccent.copy(alpha = .38f))
                  .align(Alignment.CenterVertically))
              }
            }
            if (autoPlay) IconButton(onClick = { paused = !paused }, modifier = Modifier.size(44.dp)) {
              Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                if (paused) w("Play slideshow", "سلائیڈز چلائیں") else w("Pause slideshow", "سلائیڈز روکیں"))
            }
          }
          TextButton(onClick = { scope.launch { pager.animateScrollToPage(nextTourPage(pager.currentPage, items.size)) } }) {
            Text(w("Next", "اگلا"), color = tourInk)
          }
        }
        val primary = onBusiness ?: onVerifyDeveloper ?: onFree
        if (primary != null) Button(onClick = primary,
          colors = ButtonDefaults.buttonColors(containerColor = tourInk, contentColor = Color.White),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(if (primary === onFree) "tour_open_free_khata" else "tour_start_workspace")) {
          Text(when {
            onBusiness != null -> w("Set up my business", "اپنا کاروبار شروع کریں")
            onVerifyDeveloper != null -> w("Developer sign-in with Google", "Google سے ڈیولپر سائن اِن")
            else -> w("Open free Personal Khata", "مفت ذاتی کھاتہ کھولیں")
          })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          if (onPlans != null) TextButton(onClick = onPlans, modifier = Modifier.weight(1f)) {
            Text(w("Plans & pricing", "پلان اور قیمتیں"), color = tourInk)
          }
          if (onFree != null && primary !== onFree) TextButton(onClick = onFree, modifier = Modifier.weight(1f).testTag("tour_open_free_khata")) {
            Text(w("Free Personal Khata", "مفت ذاتی کھاتہ"), color = tourInk)
          }
          if (onDeveloperSignIn != null && onVerifyDeveloper == null) TextButton(onClick = onDeveloperSignIn, modifier = Modifier.weight(1f)) {
            Text(w("Developer sign-in", "ڈیولپر سائن اِن"), color = tourInk)
          }
        }
        if (onVerifyDeveloper != null && onBusiness != null) TextButton(onClick = onVerifyDeveloper, modifier = Modifier.fillMaxWidth()) {
          Text(w("Developer sign-in with Google", "Google سے ڈیولپر سائن اِن"), color = tourInk)
        }
      }
    }
  }
}

@Composable
private fun TourArtwork(slide: HomePromoSlideConfig, urdu: Boolean, modifier: Modifier) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val title = if (urdu) slide.titleUr.ifBlank { slide.titleEn } else slide.titleEn.ifBlank { slide.titleUr }
  val subtitle = if (urdu) slide.subtitleUr.ifBlank { slide.subtitleEn } else slide.subtitleEn.ifBlank { slide.subtitleUr }
  val icon = when (slide.id) {
    "tour-products" -> Icons.Default.Storefront
    "tour-services" -> Icons.Default.Handyman
    "tour-sales" -> Icons.Default.PointOfSale
    "tour-cash" -> Icons.Default.Payments
    "tour-studio" -> Icons.Default.Description
    "tour-budget" -> Icons.Default.Event
    "tour-reports" -> Icons.Default.Insights
    "tour-import" -> Icons.Default.ImportExport
    "tour-backup" -> Icons.Default.Shield
    else -> Icons.Default.MenuBook
  }
  val tools = when (slide.id) {
    "tour-sales" -> listOf(Icons.Default.ShoppingCart to w("Fast checkout", "تیز بلنگ"), Icons.Default.Inventory2 to w("Stock updates", "اسٹاک اپڈیٹ"))
    "tour-studio" -> listOf(Icons.Default.Badge to w("Visiting cards", "وزٹنگ کارڈ"), Icons.Default.Description to w("Letterheads and invoices", "لیٹرہیڈ اور انوائس"), Icons.Default.ReceiptLong to w("Bills and quotations", "بل اور کوٹیشن"))
    "tour-cash" -> listOf(Icons.Default.Payments to w("Cash in and out", "آمدن اور ادائیگی"), Icons.Default.CalendarToday to w("Daily history", "روزانہ حساب"))
    "tour-budget" -> listOf(Icons.Default.CalendarToday to w("Monthly targets", "ماہانہ ہدف"), Icons.Default.Event to w("Yearly targets", "سالانہ ہدف"))
    "tour-reports" -> listOf(Icons.Default.Insights to w("Sales trends", "فروخت کا رجحان"), Icons.Default.BarChart to w("Spending", "اخراجات"), Icons.Default.Payments to w("Cash flow", "کیش فلو"))
    "tour-import" -> listOf(Icons.Default.MenuBook to w("Khata", "کھاتہ"), Icons.Default.Inventory2 to w("Products", "مصنوعات"), Icons.Default.Payments to w("Roznamcha", "روزنامچہ"))
    "tour-backup" -> listOf(Icons.Default.Lock to w("Encrypted backup", "محفوظ بیک اپ"), Icons.Default.Restore to w("Restore records", "ریکارڈ بحال کریں"))
    else -> listOf(Icons.Default.Person to w("Customers & suppliers", "گاہک اور سپلائر"), Icons.Default.ReceiptLong to w("Receipts", "رسیدیں"))
  }
  BoxWithConstraints(modifier.background(tourCream).statusBarsPadding().padding(top = 61.dp)) {
    val availableHeight = maxHeight
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = availableHeight)
      .padding(horizontal = 20.dp, vertical = 15.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
      Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = CircleShape, color = tourMint, contentColor = tourAccent) {
          Box(Modifier.size(51.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(27.dp)) }
        }
        if (title.isNotBlank()) Text(title, color = tourInk,
          style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (subtitle.isNotBlank()) Text(subtitle, color = tourInk.copy(alpha = .85f), style = MaterialTheme.typography.bodyLarge)
      }
      when {
        slide.imageUri.isNotBlank() -> AsyncImage(model = slide.imageUri, contentDescription = null,
          contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp).clip(RoundedCornerShape(20.dp)))
        slide.id in setOf("tour-products", "tour-services") -> DigitalShopPreview(slide.id == "tour-services", urdu, Modifier)
        else -> Surface(shape = RoundedCornerShape(22.dp), color = Color.White, contentColor = tourInk) {
          Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tools.forEach { (toolIcon, label) ->
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = tourMint, contentColor = tourAccent) {
                  Box(Modifier.size(39.dp), contentAlignment = Alignment.Center) { Icon(toolIcon, null, Modifier.size(20.dp)) }
                }
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DigitalShopPreview(services: Boolean, urdu: Boolean, modifier: Modifier) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val cards = if (services) listOf(
    Triple(R.drawable.af_demo_electronics, w("Device setup", "ڈیوائس سیٹ اپ"), w("Setup and support", "سیٹ اپ اور سپورٹ")),
    Triple(R.drawable.af_demo_personalcare, w("Salon booking", "سیلون بکنگ"), w("Appointments", "اپائنٹمنٹ")),
    Triple(R.drawable.af_demo_bakery, w("Custom orders", "حسبِ ضرورت آرڈر"), w("Order scheduling", "آرڈر کا شیڈول")),
    Triple(R.drawable.af_demo_kitchen, w("Kitchen fitting", "کچن فٹنگ"), w("Home services", "گھریلو سروسز"))
  ) else listOf(
    Triple(R.drawable.af_demo_grocery, w("Groceries", "کریانہ"), w("Food and household", "خوراک اور گھریلو سامان")),
    Triple(R.drawable.af_demo_fashion, w("Clothing", "ملبوسات"), w("Fashion and apparel", "فیشن اور کپڑے")),
    Triple(R.drawable.af_demo_electronics, w("Electronics", "الیکٹرانکس"), w("Devices and accessories", "ڈیوائسز اور لوازمات")),
    Triple(R.drawable.af_demo_stationery, w("Stationery", "اسٹیشنری"), w("Office and school", "دفتر اور اسکول"))
  )
  Surface(modifier.widthIn(max = 440.dp).fillMaxWidth().testTag(if (services) "tour_service_catalog" else "tour_product_catalog"),
    shape = RoundedCornerShape(22.dp), color = tourCream, contentColor = tourInk, shadowElevation = 8.dp) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(if (services) w("Service catalog", "سروسز کی فہرست") else w("Shop catalog", "دکان کا کیٹلاگ"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
      cards.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          row.forEach { (image, label, category) ->
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = Color.White, contentColor = tourInk) {
              Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Image(painterResource(image), null, Modifier.fillMaxWidth().height(83.dp).clip(RoundedCornerShape(9.dp)),
                  contentScale = ContentScale.Crop)
                Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                Text(category, style = MaterialTheme.typography.labelSmall, maxLines = 2)
              }
            }
          }
        }
      }
    }
  }
}
