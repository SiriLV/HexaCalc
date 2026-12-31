package com.hexacalc.app.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Primary brand palette: royal violet + high-contrast sunset orange
val VioletLight = Color(0xFF6B3FA0)
val VioletContainerLight = Color(0xFFEDE1FF)
val OnVioletContainerLight = Color(0xFF280B52)
val OrangeLight = Color(0xFFAD4500) // WCAG AA 5.79:1 on white, 5.49:1 on surface
val OrangeContainerLight = Color(0xFFFFE1CC)
val OnOrangeContainerLight = Color(0xFF471A00)

val VioletDark = Color(0xFFD5BBFF)
val OnVioletDark = Color(0xFF3C1470)
val VioletContainerDark = Color(0xFF532888)
val OnVioletContainerDark = Color(0xFFEDE1FF)
val OrangeDark = Color(0xFFFF8A33)
val OnOrangeDark = Color(0xFF3D1600)
val OrangeContainerDark = Color(0xFF702E00)
val OnOrangeContainerDark = Color(0xFFFFE1CC)

val HexaLightColorScheme = lightColorScheme(
    primary = VioletLight,
    onPrimary = Color.White,
    primaryContainer = VioletContainerLight,
    onPrimaryContainer = OnVioletContainerLight,
    secondary = Color(0xFF635872),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9DEF8),
    onSecondaryContainer = Color(0xFF1F162C),
    tertiary = OrangeLight,
    onTertiary = Color.White,
    tertiaryContainer = OrangeContainerLight,
    onTertiaryContainer = OnOrangeContainerLight,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAF8FD),
    onBackground = Color(0xFF1D1A22),
    surface = Color(0xFFFAF8FD),
    onSurface = Color(0xFF1D1A22),
    surfaceVariant = Color(0xFFE8E0EF),
    onSurfaceVariant = Color(0xFF4A4452),
    outline = Color(0xFF7B7485),
    outlineVariant = Color(0xFFCBC3D4),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F1FA),
    surfaceContainer = Color(0xFFEFEAF5),
    surfaceContainerHigh = Color(0xFFE9E3F0),
    surfaceContainerHighest = Color(0xFFE3DCEB),
)

val HexaDarkColorScheme = darkColorScheme(
    primary = VioletDark,
    onPrimary = OnVioletDark,
    primaryContainer = VioletContainerDark,
    onPrimaryContainer = OnVioletContainerDark,
    secondary = Color(0xFFCCC2DB),
    onSecondary = Color(0xFF342A42),
    secondaryContainer = Color(0xFF4B4059),
    onSecondaryContainer = Color(0xFFE9DEF8),
    tertiary = OrangeDark,
    onTertiary = OnOrangeDark,
    tertiaryContainer = OrangeContainerDark,
    onTertiaryContainer = OnOrangeContainerDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF141118),
    onBackground = Color(0xFFE8E1EE),
    surface = Color(0xFF141118),
    onSurface = Color(0xFFE8E1EE),
    surfaceVariant = Color(0xFF312A39),
    onSurfaceVariant = Color(0xFFCBC3D4),
    outline = Color(0xFF948C9E),
    outlineVariant = Color(0xFF4A4452),
    surfaceContainerLowest = Color(0xFF0F0C13),
    surfaceContainerLow = Color(0xFF1C1821),
    surfaceContainer = Color(0xFF211C26),
    surfaceContainerHigh = Color(0xFF2C2632),
    surfaceContainerHighest = Color(0xFF37303E),
)

val HexaAmoledColorScheme = HexaDarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0A10),
    surfaceContainer = Color(0xFF141119),
    surfaceContainerHigh = Color(0xFF1C1823),
    surfaceContainerHighest = Color(0xFF262030),
)

// Category tile colors (soft tint in light, rich dark tint in dark/AMOLED)
data class CategoryPalette(val lightBg: Color, val lightFg: Color, val darkBg: Color, val darkFg: Color)

val PaletteMath = CategoryPalette(Color(0xFFE9E0FF), Color(0xFF45248A), Color(0xFF352857), Color(0xFFDCCEFF))
val PaletteEveryday = CategoryPalette(Color(0xFFFFE4CF), Color(0xFF833600), Color(0xFF4A2B18), Color(0xFFFFD0AA))
val PaletteData = CategoryPalette(Color(0xFFD9F0E5), Color(0xFF125A40), Color(0xFF1B3F34), Color(0xFFB7ECD4))
val PaletteScience = CategoryPalette(Color(0xFFD7ECFA), Color(0xFF125175), Color(0xFF1B394B), Color(0xFFB8E2FA))
