package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// HER ERA AI Editorial Palette — Warm Cream Daylight & Soft Evening Plum
val WarmCream = Color(0xFFFFF9F5)
val PureWhite = Color(0xFFFFFFFF)
val SoftBlush = Color(0xFFF8E8EF)
val BlushMist = Color(0xFFF5DCE7)
val ChampagneBorder = Color(0xFFE9D8C5)
val RoseAccent = Color(0xFFD98BB7)
val MauveAccent = Color(0xFF80566C)
val EspressoInk = Color(0xFF42353C)

val EveningPlum = Color(0xFF1D151A)
val PlumSurface = Color(0xFF2A1F26)
val PlumContainer = Color(0xFF33252E)
val PlumElevated = Color(0xFF3A2832)
val PlumBorder = Color(0xFF3D2D36)
val SoftRoseLight = Color(0xFFF8E8EF)

val CormorantGaramondFamily = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Normal),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

private val HerEraLightColors = lightColorScheme(
    primary = RoseAccent,
    onPrimary = PureWhite,
    primaryContainer = SoftBlush,
    onPrimaryContainer = EspressoInk,
    secondary = MauveAccent,
    onSecondary = PureWhite,
    secondaryContainer = BlushMist,
    onSecondaryContainer = EspressoInk,
    tertiary = MauveAccent,
    background = WarmCream,
    onBackground = EspressoInk,
    surface = PureWhite,
    onSurface = EspressoInk,
    surfaceVariant = SoftBlush,
    onSurfaceVariant = MauveAccent,
    outline = ChampagneBorder,
    outlineVariant = ChampagneBorder.copy(alpha = 0.6f),
    error = Color(0xFFB33A55),
    onError = PureWhite,
    errorContainer = Color(0xFFFCE8EE),
    onErrorContainer = Color(0xFF6B1D2F)
)

private val HerEraDarkColors = darkColorScheme(
    primary = RoseAccent,
    onPrimary = EveningPlum,
    primaryContainer = PlumContainer,
    onPrimaryContainer = SoftRoseLight,
    secondary = RoseAccent,
    onSecondary = EveningPlum,
    secondaryContainer = PlumElevated,
    onSecondaryContainer = SoftRoseLight,
    tertiary = ChampagneBorder,
    background = EveningPlum,
    onBackground = SoftRoseLight,
    surface = PlumSurface,
    onSurface = SoftRoseLight,
    surfaceVariant = PlumContainer,
    onSurfaceVariant = RoseAccent,
    outline = PlumBorder,
    outlineVariant = PlumBorder.copy(alpha = 0.7f),
    error = Color(0xFFFF8CA1),
    onError = EveningPlum,
    errorContainer = Color(0xFF4D232E),
    onErrorContainer = SoftRoseLight
)

val HerEraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp
    ),
    displayMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val HerEraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HerEraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) HerEraDarkColors else HerEraLightColors,
        typography = HerEraTypography,
        shapes = HerEraShapes,
        content = content
    )
}
