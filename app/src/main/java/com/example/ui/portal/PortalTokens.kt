package com.example.ui.portal

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Dedicated Luck Six Fintech color tokens for Admin Dashboard & Reseller Portal.
 * Kept intentionally separate from the dark Game screen tokens so the User App stays untouched.
 */
object PortalColors {
    val DeepNavy = Color(0xFF101C35)
    val NavyDark = Color(0xFF0A1326)
    val NavySurface = Color(0xFF162544)
    val NavyHover = Color(0xFF1E3259)
    val RoyalBlue = Color(0xFF2864E8)
    val RoyalBlueDark = Color(0xFF1B4BC2)
    val SkyBlue = Color(0xFF3B82F6)
    val Golden = Color(0xFFF5B942)
    val GoldenDark = Color(0xFFD9941A)
    val GoldenSoft = Color(0xFFFFF6DF)

    val Background = Color(0xFFF4F6FA)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFF8FAFD)
    val BorderLight = Color(0xFFE3E9F3)
    val BorderStrong = Color(0xFFCBD5E1)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
    val TextOnNavy = Color(0xFFF8FAFC)
    val TextOnNavyMuted = Color(0xFF9FB0D1)

    // KPI & Semantic Accent Colors
    val Emerald = Color(0xFF059669)
    val EmeraldBright = Color(0xFF10B981)
    val EmeraldSoft = Color(0xFFE6F9F2)

    val Purple = Color(0xFF6D28D9)
    val PurpleBright = Color(0xFF8B5CF6)
    val PurpleSoft = Color(0xFFF1ECFE)

    val Rose = Color(0xFFE11D48)
    val RoseBright = Color(0xFFF43F5E)
    val RoseSoft = Color(0xFFFFECEF)

    val Orange = Color(0xFFF97316)
    val OrangeBright = Color(0xFFFB923C)
    val OrangeSoft = Color(0xFFFFF2E5)

    val Teal = Color(0xFF0D9488)
    val TealBright = Color(0xFF14B8A6)
    val TealSoft = Color(0xFFE6F7F5)

    val BlueSoft = Color(0xFFEAF1FE)

    val BkashPink = Color(0xFFE2136E)
    val NagadOrange = Color(0xFFF7630C)

    // Gradients matching Admin Dashboard & Reseller Portal mockups
    val BlueGradient = Brush.linearGradient(listOf(Color(0xFF2864E8), Color(0xFF1576F6)))
    val EmeraldGradient = Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
    val PurpleGradient = Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFF8B5CF6)))
    val RoseGradient = Brush.linearGradient(listOf(Color(0xFFE11D48), Color(0xFFF43F5E)))
    val NavyHeaderGradient = Brush.verticalGradient(listOf(Color(0xFF101C35), Color(0xFF162749)))
    val GoldGradient = Brush.linearGradient(listOf(Color(0xFFF8CB63), Color(0xFFD9941A)))
    val LavenderTint = Brush.linearGradient(listOf(Color(0xFFF5F0FF), Color(0xFFEBE4FF)))
    val CreamTint = Brush.linearGradient(listOf(Color(0xFFFFF8EB), Color(0xFFFFF0D4)))
    val MintTint = Brush.linearGradient(listOf(Color(0xFFF1FDF7), Color(0xFFE3F9EE)))
    val TealTint = Brush.linearGradient(listOf(Color(0xFFF0FBFA), Color(0xFFDDF5F2)))
    val SoftBlueTint = Brush.linearGradient(listOf(Color(0xFFF4F0FF), Color(0xFFEAE5FF)))
}

private val PortalLightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = PortalColors.RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = PortalColors.BlueSoft,
    onPrimaryContainer = PortalColors.DeepNavy,
    secondary = PortalColors.DeepNavy,
    onSecondary = Color.White,
    secondaryContainer = PortalColors.SurfaceMuted,
    onSecondaryContainer = PortalColors.TextPrimary,
    tertiary = PortalColors.GoldenDark,
    onTertiary = Color.White,
    background = PortalColors.Background,
    onBackground = PortalColors.TextPrimary,
    surface = PortalColors.SurfaceWhite,
    onSurface = PortalColors.TextPrimary,
    surfaceVariant = PortalColors.SurfaceMuted,
    onSurfaceVariant = PortalColors.TextSecondary,
    outline = PortalColors.BorderStrong,
    outlineVariant = PortalColors.BorderLight,
    error = PortalColors.Rose,
    onError = Color.White,
    errorContainer = PortalColors.RoseSoft,
    onErrorContainer = PortalColors.Rose
)

/**
 * Forces crisp dark-on-light typography, icons, OutlinedTextFields, and AlertDialogs inside
 * the Admin Dashboard & Reseller Portal regardless of the outer dark LuxDiceTheme.
 */
@androidx.compose.runtime.Composable
fun PortalTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.material3.MaterialTheme(
        colorScheme = PortalLightColorScheme
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides PortalColors.TextPrimary,
            content = content
        )
    }
}

