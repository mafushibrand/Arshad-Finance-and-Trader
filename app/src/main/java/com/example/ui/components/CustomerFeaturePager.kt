package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val tourInk = Color(0xFF102828)
private val tourCream = Color(0xFFF7F0E3)
internal const val TOUR_INTERVAL = 5500L

internal fun nextTourPage(index: Int, count: Int): Int = if (count <= 1) 0 else (index + 1) % count

@Composable
internal fun CustomerFeatureTour(
  urdu: Boolean,
  onClose: (() -> Unit)?,
  onFree: (() -> Unit)?,
  onPlans: (() -> Unit)?,
  onBusiness: (() -> Unit)? = null,
  onOwnerQa: (() -> Unit)? = null,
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
  Column(Modifier.fillMaxSize().background(tourInk).testTag("feature_tour_screen")) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
      if (items.isNotEmpty()) HorizontalPager(pager, modifier = Modifier.matchParentSize().testTag("customer_features"),
        key = { items[it].id }) { index -> TourArtwork(items[index], urdu, Modifier.fillMaxSize()) }
      else Box(Modifier.matchParentSize().background(tourInk), contentAlignment = Alignment.Center) {
        Text(w("Arshad Finance", "ارشد فنانس"), color = Color.White, style = MaterialTheme.typography.headlineMedium)
      }
      Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 15.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(50), color = tourInk.copy(alpha = .88f)) {
          Text(w("Arshad Finance", "ارشد فنانس"), Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = Color.White, fontWeight = FontWeight.Bold)
        }
        if (onClose != null || onLanguage != null) Surface(shape = RoundedCornerShape(50), color = tourInk.copy(alpha = .88f)) {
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
            Text("${pager.currentPage + 1} / ${items.size}", style = MaterialTheme.typography.labelMedium)
            if (autoPlay) IconButton(onClick = { paused = !paused }, modifier = Modifier.size(44.dp)) {
              Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                if (paused) w("Play slideshow", "سلائیڈز چلائیں") else w("Pause slideshow", "سلائیڈز روکیں"))
            }
          }
          TextButton(onClick = { scope.launch { pager.animateScrollToPage(nextTourPage(pager.currentPage, items.size)) } }) {
            Text(w("Next", "اگلا"), color = tourInk)
          }
        }
        val primary = onBusiness ?: onOwnerQa ?: onFree
        if (primary != null) Button(onClick = primary,
          colors = ButtonDefaults.buttonColors(containerColor = tourInk, contentColor = Color.White),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(if (primary === onFree) "tour_open_free_khata" else "tour_start_workspace")) {
          Text(when {
            onBusiness != null -> w("Set up my business", "اپنا کاروبار شروع کریں")
            onOwnerQa != null -> w("Developer sign-in with PIN", "ڈیولپر PIN سے سائن اِن")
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
          if (onDeveloperSignIn != null && onOwnerQa == null) TextButton(onClick = onDeveloperSignIn, modifier = Modifier.weight(1f)) {
            Text(w("Developer sign-in", "ڈیولپر سائن اِن"), color = tourInk)
          }
        }
        if (onOwnerQa != null && onBusiness != null) TextButton(onClick = onOwnerQa, modifier = Modifier.fillMaxWidth()) {
          Text(w("Developer sign-in with PIN", "ڈیولپر PIN سے سائن اِن"), color = tourInk)
        }
      }
    }
  }
}

@Composable
private fun TourArtwork(slide: HomePromoSlideConfig, urdu: Boolean, modifier: Modifier) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val showCatalog = slide.imageUri.isBlank() && slide.id in setOf("tour-products", "tour-services")
  val title = if (urdu) slide.titleUr.ifBlank { slide.titleEn } else slide.titleEn.ifBlank { slide.titleUr }
  val subtitle = if (urdu) slide.subtitleUr.ifBlank { slide.subtitleEn } else slide.subtitleEn.ifBlank { slide.subtitleUr }
  BoxWithConstraints(modifier.background(tourInk)) {
    val compact = maxHeight < 300.dp
    val background = slide.imageUri.ifBlank {
      if (slide.id in setOf("tour-services", "tour-studio", "tour-reports", "tour-backup", "tour-import"))
        "file:///android_asset/tour-services.webp" else "file:///android_asset/tour-shop.webp"
    }
    AsyncImage(model = background,
      contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
      Color.Black.copy(alpha = .34f), Color.Transparent, tourInk.copy(alpha = .98f)
    ))))
    if (showCatalog && maxHeight >= 240.dp) {
      DigitalShopPreview(slide.id == "tour-services", urdu,
        Modifier.align(Alignment.Center).padding(start = 22.dp, end = 22.dp, bottom = 26.dp))
    } else if (slide.imageUri.isBlank() && maxHeight >= 330.dp) {
      val tools = when (slide.id) {
        "tour-sales" -> listOf(Icons.Default.PointOfSale to w("Fast checkout", "تیز بلنگ"), Icons.Default.Inventory2 to w("Stock updates", "اسٹاک اپڈیٹ"))
        "tour-studio" -> listOf(Icons.Default.Badge to w("Visiting cards", "وزٹنگ کارڈ"), Icons.Default.Description to w("Letters & invoices", "لیٹرہیڈ اور انوائس"), Icons.Default.ReceiptLong to w("Bills & quotations", "بل اور کوٹیشن"))
        "tour-cash" -> listOf(Icons.Default.Payments to w("Cash in / out", "آمدن اور ادائیگی"), Icons.Default.CalendarToday to w("Daily history", "روزانہ حساب"))
        "tour-budget" -> listOf(Icons.Default.CalendarToday to w("Monthly targets", "ماہانہ ہدف"), Icons.Default.Event to w("Yearly targets", "سالانہ ہدف"))
        "tour-reports" -> listOf(Icons.Default.Insights to w("Sales trends", "فروخت کا رجحان"), Icons.Default.BarChart to w("Spending", "اخراجات"), Icons.Default.Payments to w("Cash flow", "کیش فلو"))
        "tour-import" -> listOf(Icons.Default.FileDownload to w("Import records", "ریکارڈ امپورٹ"), Icons.Default.FileUpload to w("Export copies", "نقل ایکسپورٹ"))
        "tour-backup" -> listOf(Icons.Default.Lock to w("Encrypted backup", "محفوظ بیک اپ"), Icons.Default.Restore to w("Restore records", "ریکارڈ بحال کریں"))
        else -> listOf(Icons.Default.MenuBook to w("Customer ledgers", "گاہکوں کا حساب"), Icons.Default.ReceiptLong to w("Receipts", "رسیدیں"))
      }
      Row(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Top) {
        tools.forEach { (icon, label) ->
          Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Surface(shape = CircleShape, color = tourCream, contentColor = tourInk, shadowElevation = 6.dp) {
              Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(25.dp)) }
            }
            Surface(shape = RoundedCornerShape(14.dp), color = tourInk.copy(alpha = .92f), contentColor = Color.White) {
              Text(label, Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2)
            }
          }
        }
      }
    }
    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)) {
      if (slide.isSale) Text(w("Advertisement", "اشتہار"), color = Color(0xFFF8D49B), style = MaterialTheme.typography.labelLarge)
      if (title.isNotBlank()) Text(title, color = Color.White, style = if (compact) MaterialTheme.typography.titleLarge
        else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2)
      if (subtitle.isNotBlank()) Text(subtitle, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
    }
  }
}

@Composable
private fun DigitalShopPreview(services: Boolean, urdu: Boolean, modifier: Modifier) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val cards = if (services) listOf(
    Triple(R.drawable.af_demo_electronics, w("Device setup", "ڈیوائس سیٹ اپ"), w("Setup and support", "سیٹ اپ اور سپورٹ")),
    Triple(R.drawable.af_demo_personalcare, w("Salon booking", "سیلون بکنگ"), w("Appointment services", "اپائنٹمنٹ سروس"))
  ) else listOf(
    Triple(R.drawable.af_demo_grocery, w("Groceries", "کریانہ"), w("Food and household", "خوراک اور گھریلو سامان")),
    Triple(R.drawable.af_demo_fashion, w("Clothing", "ملبوسات"), w("Fashion and apparel", "فیشن اور کپڑے"))
  )
  Surface(modifier.widthIn(max = 440.dp).fillMaxWidth().testTag(if (services) "tour_service_catalog" else "tour_product_catalog"),
    shape = RoundedCornerShape(22.dp), color = tourCream, contentColor = tourInk, shadowElevation = 8.dp) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(w("Digital Shop", "ڈیجیٹل شاپ"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cards.forEach { (image, label, category) ->
          Surface(Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = Color.White, contentColor = tourInk) {
            Column(Modifier.padding(6.dp)) {
              AsyncImage(image, null, Modifier.fillMaxWidth().height(67.dp).clip(RoundedCornerShape(9.dp)), contentScale = ContentScale.Crop)
              Text(label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
              Text(category, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
        }
      }
    }
  }
}
