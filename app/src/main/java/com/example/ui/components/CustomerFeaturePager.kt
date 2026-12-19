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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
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
import com.example.business.AppBrand
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val tourInk: Color @Composable get() = MaterialTheme.colorScheme.onBackground
private val tourCream: Color @Composable get() = MaterialTheme.colorScheme.background
private val tourAccent: Color @Composable get() = MaterialTheme.colorScheme.primary
private val tourMint: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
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
  onLanguage: (() -> Unit)? = null,
  onAccount: (() -> Unit)? = null,
  onAppearance: (() -> Unit)? = null,
  accountLabel: String? = null,
  businessLabel: String? = null
) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val context = LocalContext.current
  val items = remember { HomeExperiencePrefs.tourSlides(context) }
  val autoPlay = remember { HomeExperiencePrefs.enabled(context, HomeExperiencePrefs.TOUR_AUTOPLAY) }
  val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
  val pager = rememberPagerState(pageCount = { items.size })
  val dragged by pager.interactionSource.collectIsDraggedAsState()
  val screenScroll = rememberScrollState()
  LaunchedEffect(pager.settledPage) { screenScroll.scrollTo(0) }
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
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
      if (onAccount != null) TextButton(onClick = onAccount, modifier = Modifier.weight(1f)) {
        Text(accountLabel ?: w("Account", "اکاؤنٹ"), color = tourInk)
      }
      if (onAppearance != null) IconButton(onClick = onAppearance, modifier = Modifier.testTag("tour_appearance")) {
        Icon(Icons.Default.Palette, w("Language and theme", "زبان اور تھیم"), tint = tourInk)
      }
      if (onClose != null) IconButton(onClick = onClose) {
        Icon(Icons.Default.Close, w("Close tour", "تعارف بند کریں"), tint = tourInk)
      } else if (onLanguage != null) TextButton(onClick = onLanguage) {
        Text(w("اردو", "English"), color = tourInk)
      }
    }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(screenScroll)) {
      if (items.isNotEmpty()) HorizontalPager(pager, modifier = Modifier.fillMaxWidth().testTag("customer_features"),
        key = { items[it].id }) { index -> TourArtwork(items[index], urdu, Modifier.fillMaxWidth()) }
      Surface(color = tourCream, contentColor = tourInk) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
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
            colors = ButtonDefaults.buttonColors(containerColor = tourAccent, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(if (primary === onFree) "tour_open_free_khata" else "tour_start_workspace")) {
            Text(when {
              onBusiness != null -> businessLabel ?: w("Set up my business", "اپنا کاروبار شروع کریں")
              onVerifyDeveloper != null -> w("Developer sign-in", "ڈیولپر سائن اِن")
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
            Text(w("Developer sign-in", "ڈیولپر سائن اِن"), color = tourInk)
          }
        }
      }
    }
    Surface(Modifier.fillMaxWidth().testTag("tour_fixed_footer"), tonalElevation = 3.dp) {
      Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(AppBrand.name, Modifier.fillMaxWidth().testTag("tour_app_brand"), textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold,
          style = MaterialTheme.typography.labelSmall)
        Text(AppBrand.footer, Modifier.fillMaxWidth().testTag("tour_developer_footer"), textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
  fun benefit(icon: androidx.compose.ui.graphics.vector.ImageVector, en: String, ur: String,
    detailEn: String, detailUr: String) = TourBenefit(icon, w(en, ur), w(detailEn, detailUr))
  val tools = when (slide.id) {
    "tour-products" -> listOf(
      benefit(Icons.Default.Storefront, "Digital shop", "ڈیجیٹل دکان", "Show products from any trade", "ہر کاروبار کی مصنوعات دکھائیں"),
      benefit(Icons.Default.Inventory2, "Catalog", "کیٹلاگ", "Organize items and prices", "اشیا اور قیمتیں ترتیب دیں"))
    "tour-services" -> listOf(
      benefit(Icons.Default.Handyman, "Services", "سروسز", "List the work you offer", "اپنی خدمات دکھائیں"),
      benefit(Icons.Default.Event, "Bookings", "بکنگ", "Plan jobs and appointments", "کام اور ملاقاتیں ترتیب دیں"))
    "tour-sales" -> listOf(
      benefit(Icons.Default.ShoppingCart, "Fast checkout", "تیز بلنگ", "Create a bill at the counter", "کاؤنٹر سے بل بنائیں"),
      benefit(Icons.Default.Inventory2, "Stock updates", "اسٹاک اپڈیٹ", "Deduct sold quantities", "فروخت پر اسٹاک کم کریں"))
    "tour-studio" -> listOf(
      benefit(Icons.Default.Badge, "Visiting cards", "وزٹنگ کارڈ", "Design both sides", "دونوں رخ ڈیزائن کریں"),
      benefit(Icons.Default.Description, "Letterheads", "لیٹرہیڈ", "Use your business branding", "اپنی کاروباری شناخت شامل کریں"),
      benefit(Icons.Default.ReceiptLong, "Invoices and bills", "انوائس اور بل", "Share a clear payment record", "ادائیگی کی واضح تفصیل بھیجیں"),
      benefit(Icons.Default.RequestQuote, "Quotations", "کوٹیشن", "Send a price estimate", "قیمت کا تخمینہ بھیجیں"))
    "tour-cash" -> listOf(
      benefit(Icons.Default.Payments, "Cash in and out", "آمدن اور ادائیگی", "Record every cash movement", "ہر نقد لین دین درج کریں"),
      benefit(Icons.Default.CalendarToday, "Daily history", "روزانہ حساب", "See transactions by date", "تاریخ وار لین دین دیکھیں"))
    "tour-budget" -> listOf(
      benefit(Icons.Default.CalendarToday, "Monthly budget", "ماہانہ بجٹ", "Plan regular spending", "روزمرہ خرچ کی حد مقرر کریں"),
      benefit(Icons.Default.Event, "Yearly budget", "سالانہ بجٹ", "Track longer-term targets", "سالانہ ہدف کی پیش رفت دیکھیں"))
    "tour-reports" -> listOf(
      benefit(Icons.Default.Insights, "Sales trends", "فروخت کا رجحان", "Compare sales by date", "تاریخ وار فروخت کا موازنہ کریں"),
      benefit(Icons.Default.BarChart, "Spending", "اخراجات", "See where money goes", "اخراجات کی تفصیل دیکھیں"),
      benefit(Icons.Default.Payments, "Cash flow", "کیش فلو", "Track money coming in and out", "آمدن اور ادائیگی دیکھیں"))
    "tour-import" -> listOf(
      benefit(Icons.Default.MenuBook, "Khata", "کھاتہ", "Bring in older ledgers", "پرانے کھاتے درآمد کریں"),
      benefit(Icons.Default.Inventory2, "Products", "مصنوعات", "Import and export product lists", "مصنوعات کی فہرست درآمد اور برآمد کریں"),
      benefit(Icons.Default.Payments, "Roznamcha", "روزنامچہ", "Keep a copy of cash entries", "نقد اندراجات کی کاپی رکھیں"))
    "tour-backup" -> listOf(
      benefit(Icons.Default.Lock, "Encrypted backup", "محفوظ بیک اپ", "Save a protected copy", "ریکارڈ کی محفوظ کاپی رکھیں"),
      benefit(Icons.Default.Restore, "Restore records", "ریکارڈ بحال کریں", "Recover from a saved backup", "محفوظ بیک اپ سے ریکارڈ واپس لائیں"))
    "tour-khata" -> listOf(
      benefit(Icons.Default.Person, "Customers and suppliers", "گاہک اور سپلائر", "See each party’s balance", "ہر فریق کا بقایا دیکھیں"),
      benefit(Icons.Default.ReceiptLong, "Receipts", "رسیدیں", "Share a dated payment record", "تاریخ کے ساتھ رسید بھیجیں"))
    else -> emptyList()
  }
  Box(modifier.background(tourCream)) {
    Column(Modifier.fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 5.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)) {
      val lightAccent = tourAccent
      val deep = if (lightAccent.luminance() < .18f) lightAccent else Color(0xFF203552)
      val artworkAccent = when (slide.id) {
        "tour-products", "tour-services" -> Color(0xFF125747)
        "tour-studio" -> Color(0xFF503A6D)
        "tour-reports", "tour-budget" -> Color(0xFF274D78)
        "tour-import", "tour-backup" -> Color(0xFF324969)
        else -> Color(0xFF243D57)
      }
      val heroShape = RoundedCornerShape(26.dp)
      Row(Modifier.fillMaxWidth().clip(heroShape)
        .background(Brush.linearGradient(listOf(deep, Color(0xFF182A30), artworkAccent)))
        .drawBehind {
          val origin = Offset(size.width * .84f, size.height * .26f)
          for (ring in 1..3) {
            drawCircle(Color.White.copy(alpha = .11f), radius = size.height * (.22f + .19f * ring),
              center = origin, style = Stroke(1.dp.toPx()))
          }
        }.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (title.isNotBlank()) Text(title, color = Color.White,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          if (subtitle.isNotBlank()) Text(subtitle, color = Color(0xFFE3EEF2),
            style = MaterialTheme.typography.bodyMedium)
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Color.White.copy(alpha = .16f),
          contentColor = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .3f))) {
          Box(Modifier.size(49.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(25.dp)) }
        }
      }
      if (tools.isNotEmpty()) TourBenefitDiagram(icon, tools)
      if (slide.imageUri.isNotBlank()) {
        AsyncImage(model = slide.imageUri, contentDescription = null,
          contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 290.dp).clip(RoundedCornerShape(20.dp)))
      } else if (slide.id in setOf("tour-products", "tour-services")) {
        DigitalShopPreview(slide.id == "tour-services", urdu, Modifier)
      } else if (tools.isNotEmpty()) {
        TourFeaturePreview(slide.id, urdu)
      }
    }
  }
}

private data class TourBenefit(val icon: androidx.compose.ui.graphics.vector.ImageVector, val title: String, val detail: String)

@Composable
private fun TourBenefitDiagram(hub: androidx.compose.ui.graphics.vector.ImageVector, benefits: List<TourBenefit>) {
  val split = (benefits.size + 1) / 2
  val branchInk = tourAccent
  Row(Modifier.fillMaxWidth().testTag("tour_feature_diagram").drawBehind {
    val center = Offset(size.width / 2, size.height / 2)
    val branchOffset = 48.dp.toPx().coerceAtMost(size.width / 3)
    val lineColor = branchInk.copy(alpha = .45f)
    listOf(-1 to split, 1 to benefits.size - split).forEach { (direction, count) ->
      repeat(count) { index ->
        val x = center.x + direction * branchOffset
        val y = size.height * (index + .5f) / count
        val branch = Path().apply {
          moveTo(center.x, center.y)
          cubicTo(center.x + direction * branchOffset * .62f, center.y, center.x + direction * branchOffset * .5f, y, x, y)
        }
        drawPath(branch, color = lineColor, style = Stroke(1.3.dp.toPx()))
        drawCircle(branchInk, radius = 2.2.dp.toPx(), center = Offset(x, y))
      }
    }
  }, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      benefits.take(split).forEach { TourBenefitCard(it) }
    }
    Surface(shape = CircleShape, color = tourMint, border = androidx.compose.foundation.BorderStroke(1.dp, tourAccent.copy(alpha = .45f))) {
      Box(Modifier.size(65.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = tourAccent, contentColor = MaterialTheme.colorScheme.onPrimary) {
          Box(Modifier.size(49.dp), contentAlignment = Alignment.Center) { Icon(hub, null, Modifier.size(27.dp)) }
        }
      }
    }
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      benefits.drop(split).forEach { TourBenefitCard(it) }
    }
  }
}

@Composable
private fun TourBenefitCard(benefit: TourBenefit) {
  Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Surface(shape = CircleShape, color = tourMint, contentColor = tourAccent) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) { Icon(benefit.icon, null, Modifier.size(16.dp)) }
      }
      Text(benefit.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      Text(benefit.detail, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
private fun TourFeaturePreview(id: String, urdu: Boolean) {
  fun w(en: String, ur: String) = if (urdu) ur else en
  val shape = RoundedCornerShape(16.dp)
  val panel = Modifier.fillMaxWidth().testTag("tour_preview_" + id.removePrefix("tour-"))
  if (id == "tour-studio") {
    Row(panel, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(Modifier.weight(1f).height(86.dp), shape = shape, color = tourAccent, contentColor = MaterialTheme.colorScheme.onPrimary) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.Center) {
          Icon(Icons.Default.Badge, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
          Spacer(Modifier.height(5.dp))
          Text(AppBrand.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
      }
      Surface(Modifier.weight(1f).height(86.dp), shape = shape, color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(w("Invoice", "انوائس"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          listOf(.9f, .7f, .8f).forEach { fraction ->
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(CircleShape).background(tourMint))
          }
          HorizontalDivider(color = tourMint)
        }
      }
    }
    return
  }
  val exampleIcon = when (id) {
    "tour-reports" -> Icons.Default.BarChart
    "tour-budget" -> Icons.Default.Event
    "tour-khata" -> Icons.Default.MenuBook
    "tour-cash" -> Icons.Default.Payments
    "tour-sales" -> Icons.Default.PointOfSale
    "tour-import" -> Icons.Default.ImportExport
    else -> Icons.Default.Shield
  }
  Surface(panel, shape = shape, color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
      if (id == "tour-sales") {
        Image(painterResource(R.drawable.af_demo_grocery), null, Modifier.size(70.dp).clip(RoundedCornerShape(10.dp)),
          contentScale = ContentScale.Crop)
      } else {
        val outline = tourAccent.copy(alpha = .35f)
        val paper = MaterialTheme.colorScheme.surface
        Box(Modifier.size(70.dp).clip(RoundedCornerShape(15.dp)).background(tourMint).drawBehind {
          val w = size.width
          val h = size.height
          val rounded = androidx.compose.ui.geometry.CornerRadius(w * .09f)
          drawRoundRect(color = outline, topLeft = Offset(w * .23f, h * .14f),
            size = androidx.compose.ui.geometry.Size(w * .55f, h * .62f), cornerRadius = rounded)
          drawRoundRect(color = paper, topLeft = Offset(w * .16f, h * .22f),
            size = androidx.compose.ui.geometry.Size(w * .56f, h * .63f), cornerRadius = rounded)
        }, contentAlignment = Alignment.Center) {
          Icon(exampleIcon, null, Modifier.offset(x = (-3).dp, y = 3.dp).size(25.dp), tint = tourAccent)
        }
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (id == "tour-reports" || id == "tour-budget") {
          val report = id == "tour-reports"
          Text(if (report) w("Sales this week", "اس ہفتے کی فروخت") else w("Monthly budget used", "ماہانہ بجٹ کا استعمال"),
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          if (report) Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom) {
            listOf(.4f, .57f, .37f, .71f, .62f, .92f, .78f).forEach { height ->
              Box(Modifier.weight(1f).fillMaxHeight(height).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                .background(if (height > .7f) tourAccent else tourMint))
            }
          } else {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(tourMint)) {
              Box(Modifier.fillMaxWidth(.62f).fillMaxHeight().background(tourAccent))
            }
            Text(w("Rs 6,200 of Rs 10,000", "۱۰٬۰۰۰ روپے میں سے ۶٬۲۰۰ روپے"), style = MaterialTheme.typography.labelSmall)
          }
        } else {
          val rows = when (id) {
            "tour-khata" -> listOf(w("Customer balance", "گاہک کا بقایا") to "Rs 2,500", w("Payment received", "رقم وصول") to "Rs 1,500")
            "tour-cash" -> listOf(w("Cash in", "نقد وصولی") to "+ Rs 4,200", w("Cash out", "نقد ادائیگی") to "− Rs 950")
            "tour-sales" -> listOf(w("Catalog item × 2", "کیٹلاگ کی شے × ۲") to "Rs 600", w("Bill total", "کل بل") to "Rs 1,200")
            "tour-import" -> listOf(w("Products.csv", "مصنوعات.csv") to w("Import", "درآمد"), w("Khata statement", "کھاتے کی تفصیل") to w("Export", "برآمد"))
            else -> listOf(w("Local records", "مقامی ریکارڈ") to w("Backup", "بیک اپ"), w("Saved backup", "محفوظ بیک اپ") to w("Restore", "بحال کریں"))
          }
          rows.forEachIndexed { index, (title, value) ->
            if (index != 0) HorizontalDivider(color = tourMint)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
              Text(value, style = MaterialTheme.typography.labelMedium, color = tourAccent, fontWeight = FontWeight.Bold)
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
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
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
