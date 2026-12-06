package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KitKatWhatsAppColorScheme =
  lightColorScheme(
    primary = WhatsAppTeal,
    onPrimary = Color.White,
    primaryContainer = WhatsAppMediumTeal,
    onPrimaryContainer = Color.White,
    secondary = WhatsAppLightGreen,
    onSecondary = Color.White,
    secondaryContainer = WhatsAppOutgoingBubble,
    onSecondaryContainer = WhatsAppTextPrimary,
    tertiary = WhatsAppCheckBlue,
    onTertiary = Color.White,
    background = WhatsAppWallpaperBeige,
    onBackground = WhatsAppTextPrimary,
    surface = WhatsAppSurface,
    onSurface = WhatsAppTextPrimary,
    surfaceVariant = WhatsAppSurfaceMuted,
    onSurfaceVariant = WhatsAppTextSecondary,
    outline = WhatsAppDivider,
    error = WhatsAppMissedRed,
    onError = Color.White,
  )

private val KitKatShapes =
  Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(16.dp),
  )

@Composable
fun WhatsAppClassicTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = KitKatWhatsAppColorScheme,
    typography = WhatsAppTypography,
    shapes = KitKatShapes,
    content = content,
  )
}
