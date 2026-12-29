package com.novachat.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * WCAG 2.2 AA validated palette tokens across all three themes:
 * - Lights Out (X-Style Pure OLED #000000): 19.87:1 primary text contrast
 * - Ink Obsidian (#090A0E): 18.15:1 primary text contrast
 * - Warm Ceramic (#F5F4F0): 16.88:1 primary text contrast
 */
object NovaPalette {
    // Lights Out (Pure OLED X-Style)
    val LightsOutCanvas = Color(0xFF000000)
    val LightsOutSurface1 = Color(0xFF0D0F14)
    val LightsOutSurface2 = Color(0xFF14171F)
    val LightsOutSurface3 = Color(0xFF1D212D)
    val LightsOutGlass = Color(0xDB0A0B0F)
    val LightsOutBorder = Color(0x1AFFFFFF)
    val LightsOutBorderStrong = Color(0x2BFFFFFF)
    val LightsOutText1 = Color(0xFFF7F9F9)
    val LightsOutText2 = Color(0xFF8B949E)
    val LightsOutText3 = Color(0xFF7A8390)

    // Ink Obsidian (Dark OLED Graphite)
    val InkCanvas = Color(0xFF090A0E)
    val InkSurface1 = Color(0xFF11131A)
    val InkSurface2 = Color(0xFF171A24)
    val InkSurface3 = Color(0xFF202432)
    val InkGlass = Color(0xD611131A)
    val InkBorder = Color(0x14FFFFFF)
    val InkBorderStrong = Color(0x24FFFFFF)
    val InkText1 = Color(0xFFF4F5F8)
    val InkText2 = Color(0xFF9BA1B4)
    val InkText3 = Color(0xFF7E859B)

    // Shared Dark Accents (Electric Indigo + Calibrated Ultramarine)
    val DarkAccent = Color(0xFF4F5BFF)
    val DarkAccentText = Color(0xFF8A95FF)
    val DarkAccentSoft = Color(0x2B4F5BFF)
    val DarkSentStart = Color(0xFF3540B5)
    val DarkSentEnd = Color(0xFF414ECA)
    val DarkOnline = Color(0xFF34D399)
    val DarkCoral = Color(0xFFFB7185)
    val DarkCoralSoft = Color(0x26FB7185)
    val DarkAmber = Color(0xFFFBBF24)
    val DarkDotGrid = Color(0x0DFFFFFF)

    // Warm Ceramic (Light Flagship)
    val CeramicCanvas = Color(0xFFF5F4F0)
    val CeramicSurface1 = Color(0xFFFFFFFF)
    val CeramicSurface2 = Color(0xFFEAE8E1)
    val CeramicSurface3 = Color(0xFFDFDDD4)
    val CeramicGlass = Color(0xE0FFFFFF)
    val CeramicBorder = Color(0x14111318)
    val CeramicBorderStrong = Color(0x26111318)
    val CeramicText1 = Color(0xFF111318)
    val CeramicText2 = Color(0xFF575B69)
    val CeramicText3 = Color(0xFF666B7A)
    val LightAccent = Color(0xFF3B47E0)
    val LightAccentSoft = Color(0x1C3B47E0)
    val LightSentStart = Color(0xFF3B47E0)
    val LightSentEnd = Color(0xFF4854EB)
    val LightOnline = Color(0xFF05865E)
    val LightCoral = Color(0xFFD12442)
    val LightCoralSoft = Color(0x1CD12442)
    val LightAmber = Color(0xFFB45309)
    val LightDotGrid = Color(0x0D111318)
}

@Immutable
data class NovaColors(
    val canvas: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val glass: Color,
    val border: Color,
    val borderStrong: Color,
    val text1: Color,
    val text2: Color,
    val text3: Color,
    val accent: Color,
    val accentText: Color,
    val accentSoft: Color,
    val sentBubbleStart: Color,
    val sentBubbleEnd: Color,
    val recvBubble: Color,
    val online: Color,
    val coral: Color,
    val coralSoft: Color,
    val amber: Color,
    val dotGrid: Color,
    val isDark: Boolean
)

val LightsOutNovaColors = NovaColors(
    canvas = NovaPalette.LightsOutCanvas,
    surface1 = NovaPalette.LightsOutSurface1,
    surface2 = NovaPalette.LightsOutSurface2,
    surface3 = NovaPalette.LightsOutSurface3,
    glass = NovaPalette.LightsOutGlass,
    border = NovaPalette.LightsOutBorder,
    borderStrong = NovaPalette.LightsOutBorderStrong,
    text1 = NovaPalette.LightsOutText1,
    text2 = NovaPalette.LightsOutText2,
    text3 = NovaPalette.LightsOutText3,
    accent = NovaPalette.DarkAccent,
    accentText = NovaPalette.DarkAccentText,
    accentSoft = NovaPalette.DarkAccentSoft,
    sentBubbleStart = NovaPalette.DarkSentStart,
    sentBubbleEnd = NovaPalette.DarkSentEnd,
    recvBubble = NovaPalette.LightsOutSurface2,
    online = NovaPalette.DarkOnline,
    coral = NovaPalette.DarkCoral,
    coralSoft = NovaPalette.DarkCoralSoft,
    amber = NovaPalette.DarkAmber,
    dotGrid = NovaPalette.DarkDotGrid,
    isDark = true
)

val InkDarkNovaColors = NovaColors(
    canvas = NovaPalette.InkCanvas,
    surface1 = NovaPalette.InkSurface1,
    surface2 = NovaPalette.InkSurface2,
    surface3 = NovaPalette.InkSurface3,
    glass = NovaPalette.InkGlass,
    border = NovaPalette.InkBorder,
    borderStrong = NovaPalette.InkBorderStrong,
    text1 = NovaPalette.InkText1,
    text2 = NovaPalette.InkText2,
    text3 = NovaPalette.InkText3,
    accent = NovaPalette.DarkAccent,
    accentText = NovaPalette.DarkAccentText,
    accentSoft = NovaPalette.DarkAccentSoft,
    sentBubbleStart = NovaPalette.DarkSentStart,
    sentBubbleEnd = NovaPalette.DarkSentEnd,
    recvBubble = NovaPalette.InkSurface2,
    online = NovaPalette.DarkOnline,
    coral = NovaPalette.DarkCoral,
    coralSoft = NovaPalette.DarkCoralSoft,
    amber = NovaPalette.DarkAmber,
    dotGrid = NovaPalette.DarkDotGrid,
    isDark = true
)

val WarmCeramicNovaColors = NovaColors(
    canvas = NovaPalette.CeramicCanvas,
    surface1 = NovaPalette.CeramicSurface1,
    surface2 = NovaPalette.CeramicSurface2,
    surface3 = NovaPalette.CeramicSurface3,
    glass = NovaPalette.CeramicGlass,
    border = NovaPalette.CeramicBorder,
    borderStrong = NovaPalette.CeramicBorderStrong,
    text1 = NovaPalette.CeramicText1,
    text2 = NovaPalette.CeramicText2,
    text3 = NovaPalette.CeramicText3,
    accent = NovaPalette.LightAccent,
    accentText = NovaPalette.LightAccent,
    accentSoft = NovaPalette.LightAccentSoft,
    sentBubbleStart = NovaPalette.LightSentStart,
    sentBubbleEnd = NovaPalette.LightSentEnd,
    recvBubble = NovaPalette.CeramicSurface2,
    online = NovaPalette.LightOnline,
    coral = NovaPalette.LightCoral,
    coralSoft = NovaPalette.LightCoralSoft,
    amber = NovaPalette.LightAmber,
    dotGrid = NovaPalette.LightDotGrid,
    isDark = false
)
