package at.felicit.karty.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val KartyBackground = Color(0xFF0F0B1F)
val KartySurface = Color(0xFF1A1530)
val KartySurfaceVariant = Color(0xFF251E42)
val KartyOutline = Color(0xFF362C58)
val KartyOnSurfaceMuted = Color(0xFFA79BC7)
val KartyViolet = Color(0xFF8B5CF6)
val KartyPink = Color(0xFFEC4899)
val KartySuccess = Color(0xFF34D399)
val KartyError = Color(0xFFFB7185)

val KartyBrandGradient = Brush.linearGradient(listOf(KartyViolet, KartyPink))

private val KartyColorScheme = darkColorScheme(
    primary = KartyViolet,
    onPrimary = Color.White,
    secondary = KartyPink,
    onSecondary = Color.White,
    background = KartyBackground,
    onBackground = Color(0xFFF5F3FF),
    surface = KartySurface,
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = KartySurfaceVariant,
    onSurfaceVariant = KartyOnSurfaceMuted,
    outline = KartyOutline,
    error = KartyError,
    onError = Color.White
)

private val KartyShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val baseTypography = Typography()
private val KartyTypography = baseTypography.copy(
    headlineLarge = baseTypography.headlineLarge.copy(
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = baseTypography.headlineMedium.copy(
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = baseTypography.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = baseTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = baseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = baseTypography.bodyLarge.copy(lineHeight = 24.sp),
    labelLarge = baseTypography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun KartyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KartyColorScheme,
        shapes = KartyShapes,
        typography = KartyTypography,
        content = content
    )
}
