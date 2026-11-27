package com.apexfit.app.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ApexPalette(
    val darkBg: Color,
    val cardBg: Color,
    val surfaceAlt: Color,
    val cardBorder: Color,
    val accentGreen: Color,
    val accentBlue: Color,
    val accentAmber: Color,
    val accentRed: Color,
    val onBg: Color,
    val mutedText: Color
)

enum class ApexThemeId(
    val prefKey: String,
    val shortName: String,
    val displayName: String,
    val subtitle: String,
    val palette: ApexPalette
) {
    TOOLTIP(
        prefKey = "TOOLTIP",
        shortName = "Tooltip",
        displayName = "Item-Tooltip & Rarity",
        subtitle = "Obsidian-Schwarz, Enchantment-Rahmen & Lore-Farben",
        palette = ApexPalette(
            darkBg = Color(0xFF0A060E),
            cardBg = Color(0xFF120A1A),
            surfaceAlt = Color(0xFF1D112B),
            cardBorder = Color(0xFF6D28D9),
            accentGreen = Color(0xFF55E665),
            accentBlue = Color(0xFF56D4F5),
            accentAmber = Color(0xFFFFAA00),
            accentRed = Color(0xFFFF5555),
            onBg = Color(0xFFF3EEFA),
            mutedText = Color(0xFFB5A8C7)
        )
    ),
    DEEP_DARK(
        prefKey = "DEEP_DARK",
        shortName = "Sculk",
        displayName = "Deep Dark & Sculk",
        subtitle = "Deepslate, Echo-Shard-Cyan & Knochen-Weiß",
        palette = ApexPalette(
            darkBg = Color(0xFF060A0D),
            cardBg = Color(0xFF0D161D),
            surfaceAlt = Color(0xFF14242F),
            cardBorder = Color(0xFF1B7A85),
            accentGreen = Color(0xFF2CE8F5),
            accentBlue = Color(0xFF5CC8FF),
            accentAmber = Color(0xFFD6CFAF),
            accentRed = Color(0xFFF43F5E),
            onBg = Color(0xFFE6E2D8),
            mutedText = Color(0xFF9CB4BC)
        )
    ),
    NETHERITE(
        prefKey = "NETHERITE",
        shortName = "Netherite",
        displayName = "Netherite Forge",
        subtitle = "Polished Blackstone, geschmiedetes Grau & Gilded Gold",
        palette = ApexPalette(
            darkBg = Color(0xFF0F0D10),
            cardBg = Color(0xFF1A171C),
            surfaceAlt = Color(0xFF27222B),
            cardBorder = Color(0xFF70583A),
            accentGreen = Color(0xFFE5A93B),
            accentBlue = Color(0xFFC2BCB4),
            accentAmber = Color(0xFFE0702B),
            accentRed = Color(0xFFDC4C3E),
            onBg = Color(0xFFF2ECE4),
            mutedText = Color(0xFFB5AAA0)
        )
    ),
    TRIAL_CHAMBERS(
        prefKey = "TRIAL_CHAMBERS",
        shortName = "Copper",
        displayName = "Trial Chambers",
        subtitle = "Mattes Tuff-Grau, oxidiertes Kupfer & Messing",
        palette = ApexPalette(
            darkBg = Color(0xFF0E1212),
            cardBg = Color(0xFF161D1C),
            surfaceAlt = Color(0xFF202B29),
            cardBorder = Color(0xFF3E8471),
            accentGreen = Color(0xFF52B79A),
            accentBlue = Color(0xFFD07A49),
            accentAmber = Color(0xFFDFBA5D),
            accentRed = Color(0xFFE05A4F),
            onBg = Color(0xFFE8ECEA),
            mutedText = Color(0xFFA2B3AE)
        )
    )
}

object ApexThemeState {
    private const val PREFS_NAME = "apex_theme_prefs"
    private const val KEY_THEME = "selected_theme"

    var activeTheme by mutableStateOf(ApexThemeId.TOOLTIP)
        private set

    val current: ApexPalette
        get() = activeTheme.palette

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME, ApexThemeId.TOOLTIP.prefKey)
        activeTheme = ApexThemeId.entries.firstOrNull { it.prefKey == saved } ?: ApexThemeId.TOOLTIP
    }

    fun select(context: Context, theme: ApexThemeId) {
        activeTheme = theme
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.prefKey)
            .apply()
    }
}

// Reaktive Theme-Farben (alle Screens übernehmen Wechsel automatisch)
val DarkBg: Color get() = ApexThemeState.current.darkBg
val CardBg: Color get() = ApexThemeState.current.cardBg
val SurfaceAlt: Color get() = ApexThemeState.current.surfaceAlt
val CardBorder: Color get() = ApexThemeState.current.cardBorder
val AccentGreen: Color get() = ApexThemeState.current.accentGreen
val AccentBlue: Color get() = ApexThemeState.current.accentBlue
val AccentAmber: Color get() = ApexThemeState.current.accentAmber
val AccentRed: Color get() = ApexThemeState.current.accentRed
val OnBgColor: Color get() = ApexThemeState.current.onBg
val MutedText: Color get() = ApexThemeState.current.mutedText

val McShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

val McTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.2.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp
    )
)

/**
 * Inventar- / Tooltip-Karte: eckige 4dp-Kanten mit feinem Rahmen im aktiven Theme.
 */
@Composable
fun McCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder.copy(alpha = 0.72f),
    containerColor: Color = CardBg,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.5.dp, borderColor),
        content = content
    )
}

/**
 * Innerer Inventar-Slot für Werte, Hinweise & Statusboxen.
 */
@Composable
fun McSlot(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceAlt,
    borderColor: Color = CardBorder.copy(alpha = 0.42f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(3.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

/**
 * Segmentierte XP-Fortschrittsleiste im schlichten Minecraft-HUD-Stil.
 */
@Composable
fun McXpBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 11.dp,
    segments: Int = 10
) {
    val clamped = progress.coerceIn(0f, 1f)
    val trackColor = DarkBg
    val borderColor = CardBorder.copy(alpha = 0.65f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height

        // Hintergrund-Track
        drawRect(color = trackColor, size = size)

        // Gefüllter Balken + dezente helle Oberkante (Pixel-Glanz)
        val fillW = w * clamped
        if (fillW > 0f) {
            drawRect(color = color, size = Size(fillW, h))
            drawRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset.Zero,
                size = Size(fillW, (h * 0.28f).coerceAtLeast(2f))
            )
        }

        // Segment-Trennlinien wie bei der XP-Leiste
        val segCount = segments.coerceAtLeast(2)
        val segWidth = w / segCount
        for (i in 1 until segCount) {
            val x = segWidth * i
            drawLine(
                color = trackColor.copy(alpha = 0.85f),
                start = Offset(x, 0f),
                end = Offset(x, h),
                strokeWidth = 2f
            )
        }

        // Scharfer Außenrahmen
        drawRect(
            color = borderColor,
            style = Stroke(width = 2.5f)
        )
    }
}
