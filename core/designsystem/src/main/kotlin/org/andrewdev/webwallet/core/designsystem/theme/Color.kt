package org.andrewdev.webwallet.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The web brand on Material 3 (docs/05 §1.1): cobalt accent, flat surfaces. The dark theme is near-black with
 * neutral steps for cards and raised surfaces (the owner found the Darcula grays too gray, 2026-12-31).
 */
internal val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0D52A8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAF1FB),
    onPrimaryContainer = Color(0xFF072D57),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4F4F5),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF15803D),
    onTertiary = Color(0xFFFFFFFF),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF4F4F5),
    surfaceContainerHigh = Color(0xFFEFEFF1),
    surfaceContainerHighest = Color(0xFFE9E9EC),
    outline = Color(0xFFD4D4D8),
    outlineVariant = Color(0xFFE4E4E7),
    inverseSurface = Color(0xFF2B2B2B),
    inverseOnSurface = Color(0xFFFAFAFA),
    scrim = Color(0xFF000000),
    // No elevation tint: surfaces stay flat like the web
    surfaceTint = Color(0xFFFFFFFF),
)

internal val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF7AAEF2),
    onPrimary = Color(0xFF072D57),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFC5DBF7),
    secondary = Color(0xFFABABAB),
    onSecondary = Color(0xFF0E0E10),
    secondaryContainer = Color(0xFF222326),
    onSecondaryContainer = Color(0xFFE6E6E6),
    tertiary = Color(0xFF6CC48A),
    onTertiary = Color(0xFF07301A),
    error = Color(0xFFF0716B),
    onError = Color(0xFF3B0A08),
    errorContainer = Color(0xFF4A2A28),
    onErrorContainer = Color(0xFFF7C5C2),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF18191B),
    onSurface = Color(0xFFE6E6E6),
    surfaceVariant = Color(0xFF222326),
    onSurfaceVariant = Color(0xFFABABAB),
    surfaceContainerLowest = Color(0xFF0E0E10),
    // What a bottom sheet stands on: the tone of a card, so the rows of a list inside it are not a second tone
    surfaceContainerLow = Color(0xFF18191B),
    surfaceContainer = Color(0xFF18191B),
    surfaceContainerHigh = Color(0xFF222326),
    surfaceContainerHighest = Color(0xFF2B2D30),
    outline = Color(0xFF45474C),
    outlineVariant = Color(0xFF2B2D30),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF18181B),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF18191B),
)
