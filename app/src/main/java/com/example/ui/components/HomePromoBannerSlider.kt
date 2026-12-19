package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppMode
import kotlinx.coroutines.delay

internal val homeBannerContentScale = ContentScale.Fit

@Composable
fun HomePromoBannerSlider(
  appMode: AppMode,
  isUrdu: Boolean,
  onPosClick: () -> Unit,
  onProductsClick: () -> Unit,
  onServicesClick: () -> Unit,
  onKhataClick: () -> Unit,
  bannerImageUri: String = ""
) {
  val context = LocalContext.current
  val enabled = HomeExperiencePrefs.enabled(context, HomeExperiencePrefs.SLIDER_ENABLED, true)
  val slides = remember(appMode) {
    HomeExperiencePrefs.slides(context, appMode == AppMode.PERSONAL_KHATA).filter { it.enabled }
  }
  if (!enabled || slides.isEmpty()) return

  val pager = rememberPagerState(pageCount = { slides.size })
  var paused by rememberSaveable { mutableStateOf(false) }
  LaunchedEffect(pager.settledPage, slides.size, paused) {
    while (!paused && slides.size > 1) {
      delay(5000)
      if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.settledPage + 1) % slides.size)
    }
  }
  BoxWithConstraints(Modifier.fillMaxWidth().testTag("home_promo_banner_slider")) {
    val imageHeight = (maxWidth * .57f).coerceIn(166.dp, 300.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 10.dp) { index ->
        val slide = slides[index]
        val image = slide.imageUri.ifBlank { if (slide.id == "sale") "" else bannerImageUri }
        val title = if (isUrdu) slide.titleUr.ifBlank { slide.titleEn } else slide.titleEn.ifBlank { slide.titleUr }
        val subtitle = if (isUrdu) slide.subtitleUr.ifBlank { slide.subtitleEn } else slide.subtitleEn.ifBlank { slide.subtitleUr }
        val action = if (isUrdu) slide.buttonUr.ifBlank { slide.buttonEn } else slide.buttonEn.ifBlank { slide.buttonUr }
        val hasText = title.isNotBlank() || subtitle.isNotBlank() || action.isNotBlank()
        val onClick = when (slide.action) {
          "POS" -> onPosClick
          "SERVICES" -> onServicesClick
          "KHATA" -> onKhataClick
          else -> onProductsClick
        }
        val demo = when (index % 3) {
          0 -> R.drawable.af_demo_grocery
          1 -> R.drawable.af_demo_fashion
          else -> R.drawable.af_demo_electronics
        }
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("home_promo_banner_$index"),
          shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
          Box(Modifier.fillMaxWidth().height(imageHeight)) {
            AsyncImage(model = if (image.isNotBlank()) image else demo,
              contentDescription = title.ifBlank { if (isUrdu) "تشہیری تصویر" else "Promotional image" },
              modifier = Modifier.fillMaxSize().testTag("home_promo_artwork"),
              contentScale = homeBannerContentScale)
            if (hasText) {
              Box(Modifier.matchParentSize().background(
                Brush.horizontalGradient(
                  colors = if (isUrdu) listOf(Color.Transparent, Color(0xC9002016)) else listOf(Color(0xC9002016), Color.Transparent)
                )
              ))
              Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.76f).padding(16.dp)
                .testTag("home_promo_text_overlay"), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (title.isNotBlank()) Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold, maxLines = 2)
                if (subtitle.isNotBlank()) Text(subtitle, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                if (action.isNotBlank()) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                  Text(action, Modifier.padding(horizontal = 14.dp, vertical = 7.dp), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
              }
            }
            if (slide.isSale) Surface(Modifier.align(Alignment.TopEnd).padding(10.dp), shape = CircleShape,
              color = MaterialTheme.colorScheme.primary) {
              Text(if (isUrdu) "سیل" else "SALE", Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
            }
          }

        }
      }
      if (slides.size > 1) Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          repeat(slides.size) { index ->
            val active = pager.currentPage == index
            Box(Modifier.padding(horizontal = 3.dp).size(if (active) 22.dp else 7.dp, 7.dp).clip(CircleShape)
              .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
              .testTag("home_promo_dot_$index"))
          }
        }
        IconButton(onClick = { paused = !paused }, modifier = Modifier.align(Alignment.CenterEnd)) {
          Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
            if (paused) (if (isUrdu) "سلائیڈز چلائیں" else "Play slides")
            else (if (isUrdu) "سلائیڈز روکیں" else "Pause slides"))
        }
      }
    }
  }
}
