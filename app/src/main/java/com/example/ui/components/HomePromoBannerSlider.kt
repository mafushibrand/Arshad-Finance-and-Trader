package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
  if (slides.size > 1) LaunchedEffect(pager, slides.size) {
    while (true) {
      delay(5000)
      if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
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
          AsyncImage(model = if (image.isNotBlank()) image else demo,
            contentDescription = title.ifBlank { if (isUrdu) "تشہیری تصویر" else "Promotional image" },
            modifier = Modifier.fillMaxWidth().height(imageHeight).padding(8.dp).testTag("home_promo_artwork"),
            contentScale = homeBannerContentScale)
          if (hasText || slide.isSale) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)) {
              if (slide.isSale) Text(if (isUrdu) "سیل" else "SALE", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
              if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
              if (action.isNotBlank()) Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(slides.size) { index ->
          val active = pager.currentPage == index
          Box(Modifier.padding(horizontal = 3.dp).size(if (active) 22.dp else 7.dp, 7.dp).clip(CircleShape)
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            .testTag("home_promo_dot_$index"))
        }
      }
    }
  }
}
