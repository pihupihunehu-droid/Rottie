package dev.rottie.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Locked design system — research once, apply everywhere (see docs/DESIGN_SYSTEM.md).
 *
 * Direction (Refero DESIGN.md, LaunchDarkly dark dev-tool system
 * 18a75348-513a-49d8-94f5-e2df8c118b6b): near-black canvas, ONE blue-violet
 * accent used as paint (not ten fills), hairline borders, glow over shadow,
 * and one blue-grey family for all secondary text. Radii come from one scale:
 * 8 (micro) / 12 (small) / 16 (medium) / 20 (cards) / 28 (sheets).
 */
val RottieAccent = Color(0xFF8FA3FF)
val RottieMuted = Color(0xFFA8B3C7)

private val RottiePrimary = Color(0xFF405BFF) // Voltage Blue — button/slider fills
private val RottieSecondary = Color(0xFF7084FF) // Signal Violet — supporting accent

val RottieColorScheme = darkColorScheme(
    primary = RottiePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E3E75),
    onPrimaryContainer = Color(0xFFD6DEFF),
    secondary = RottieSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF232B45),
    onSecondaryContainer = Color(0xFFC7D2FF),
    tertiary = RottieAccent,
    onTertiary = Color(0xFF0A0F1E),
    background = Color(0xFF080C18),
    onBackground = Color.White,
    surface = Color(0xFF0D1420),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF16202F),
    onSurfaceVariant = RottieMuted,
    outline = Color(0xFF26334A),
    outlineVariant = Color(0xFF1B2638),
)

/** One type ramp (grotesk/system sans): 28 display → 20 sheet titles → 16 card titles → 12 body → 10 micro labels. */
val RottieTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp),
)

val RottieShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
