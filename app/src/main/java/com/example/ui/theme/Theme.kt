package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun lightScheme(p: AppThemePalette) = lightColorScheme(
  primary=p.primary,onPrimary=p.onPrimary,primaryContainer=p.container,onPrimaryContainer=p.primary,
  secondary=p.secondary,onSecondary=Color.White,secondaryContainer=p.container.copy(alpha=.72f),onSecondaryContainer=p.primary,
  tertiary=p.tertiary,onTertiary=Color.White,tertiaryContainer=p.container,onTertiaryContainer=p.primary,
  background=p.background,onBackground=TextPrimary,surface=p.surface,onSurface=TextPrimary,
  surfaceVariant=p.container.copy(alpha=.55f),onSurfaceVariant=TextSecondary,outline=LightOutline,outlineVariant=LightOutlineVariant,
  error=ExpenseRed,onError=Color.White,errorContainer=ExpenseRedContainer,onErrorContainer=OnExpenseRedContainer
)

private fun darkScheme(p: AppThemePalette) = darkColorScheme(
  primary=p.primary.copy(red=(p.primary.red*.75f+.25f).coerceAtMost(1f),green=(p.primary.green*.75f+.25f).coerceAtMost(1f),blue=(p.primary.blue*.75f+.25f).coerceAtMost(1f)),
  onPrimary=Color(0xFF101318),primaryContainer=p.primary.copy(alpha=.35f),onPrimaryContainer=Color(0xFFF4F5F8),
  secondary=p.secondary,onSecondary=Color(0xFF101318),secondaryContainer=Color(0xFF35404A),onSecondaryContainer=Color(0xFFE7EAF0),
  tertiary=p.tertiary,onTertiary=Color(0xFF101318),background=Color(0xFF111318),onBackground=Color(0xFFE2E2E9),
  surface=Color(0xFF191C20),onSurface=Color(0xFFE2E2E9),surfaceVariant=Color(0xFF343941),onSurfaceVariant=Color(0xFFC4C6CF),
  outline=Color(0xFF8E9099),error=Color(0xFFFFB4AB),onError=Color(0xFF690005)
)

@Composable
fun MyApplicationTheme(themeId:String="default",darkTheme:Boolean=false,dynamicColor:Boolean=false,content:@Composable ()->Unit) {
  val palette=AppThemePalettes.get(themeId)
  val scheme=if(darkTheme) darkScheme(palette) else lightScheme(palette)
  MaterialTheme(colorScheme=scheme,typography=Typography,shapes=androidx.compose.material3.Shapes(
    small=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large=androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
  ),content=content)
}
