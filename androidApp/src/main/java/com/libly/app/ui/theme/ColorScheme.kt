package com.libly.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

val LiblyLightColorScheme = lightColorScheme(
    primary = Charcoal,
    secondary = SoftBlueDark,
    background = LightBackground,
    surface = LightBackground,
    onPrimary = DarkText,
    onSecondary = LightText,
    onBackground = LightText,
    onSurface = LightText,
    error = Danger
)

val LiblyDarkColorScheme = darkColorScheme(
    primary = SoftBlue,
    secondary = SoftBlue,
    background = DarkBackground,
    surface = CharcoalDark,
    onPrimary = LightText,
    onSecondary = LightText,
    onBackground = DarkText,
    onSurface = DarkText,
    error = Danger
)
