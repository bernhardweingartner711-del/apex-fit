package com.apexfit.app.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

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
    WARM_EMBER(
        prefKey = "WARM_EMBER",
        shortName = "Ember",
        displayName = "Warm Ember Forge",
        subtitle = "Warmes Obsidian-Braun, Bernstein-Gold & Terrakotta",
        palette = ApexPalette(
            darkBg = Color(0xFF14100E),
            cardBg = Color(0xFF1E1815),
            surfaceAlt = Color(0xFF2B221D),
            cardBorder = Color(0xFF8C6239),
            accentGreen = Color(0xFFF5A623),  // Warmes Gold-Bernstein als Hauptakzent
            accentBlue = Color(0xFFE07A5F),   // Warmes Terrakotta-Kupfer
            accentAmber = Color(0xFF7CC47F),  // Warmes Salbei-Grün
            accentRed = Color(0xFFE55947),    // Warmes Glut-Rot
            onBg = Color(0xFFFBF6EE),
            mutedText = Color(0xFFCBBBA9)
        )
    ),
    TRIAL_COPPER(
        prefKey = "TRIAL_COPPER",
        shortName = "Copper",
        displayName = "Trial Copper & Clay",
        subtitle = "Sandstein-Dunkel, poliertes Kupfer & warmes Oxid-Grün",
        palette = ApexPalette(
            darkBg = Color(0xFF161311),
            cardBg = Color(0xFF211C19),
            surfaceAlt = Color(0xFF2E2622),
            cardBorder = Color(0xFFB56B3D),
            accentGreen = Color(0xFFE38B4F),
            accentBlue = Color(0xFF66B59C),
            accentAmber = Color(0xFFE8C068),
            accentRed = Color(0xFFE05A4F),
            onBg = Color(0xFFF7F1E8),
            mutedText = Color(0xFFC7B8A8)
        )
    ),
    NETHERITE_GOLD(
        prefKey = "NETHERITE_GOLD",
        shortName = "Netherite",
        displayName = "Netherite & Gold",
        subtitle = "Polished Blackstone, Bronze-Grau & Gilded Gold",
        palette = ApexPalette(
            darkBg = Color(0xFF131012),
            cardBg = Color(0xFF1E191C),
            surfaceAlt = Color(0xFF2B2328),
            cardBorder = Color(0xFF8A6B3E),
            accentGreen = Color(0xFFECA738),
            accentBlue = Color(0xFFD6A888),
            accentAmber = Color(0xFFE86A33),
            accentRed = Color(0xFFDF4D3F),
            onBg = Color(0xFFF5EFE8),
            mutedText = Color(0xFFC1B4AA)
        )
    ),
    AMETHYST_LORE(
        prefKey = "AMETHYST_LORE",
        shortName = "Lore",
        displayName = "Amethyst Lore (Warm)",
        subtitle = "Warmes Pflaumen-Obsidian, Amethyst-Rahmen & Honig-Gold",
        palette = ApexPalette(
            darkBg = Color(0xFF130D16),
            cardBg = Color(0xFF1E1524),
            surfaceAlt = Color(0xFF2B1F34),
            cardBorder = Color(0xFF8B5CF6),
            accentGreen = Color(0xFFFFB84D),
            accentBlue = Color(0xFFF48FB1),
            accentAmber = Color(0xFF86E29B),
            accentRed = Color(0xFFF26464),
            onBg = Color(0xFFF9F2FC),
            mutedText = Color(0xFFC8B8D4)
        )
    )
}

object ApexThemeState {
    private const val PREFS_NAME = "apex_theme_prefs_v3"
    private const val KEY_THEME = "selected_theme"

    var activeTheme by mutableStateOf(ApexThemeId.WARM_EMBER)
        private set

    val current: ApexPalette
        get() = activeTheme.palette

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME, ApexThemeId.WARM_EMBER.prefKey)
        activeTheme = ApexThemeId.entries.firstOrNull { it.prefKey == saved } ?: ApexThemeId.WARM_EMBER
    }

    fun select(context: Context, theme: ApexThemeId) {
        activeTheme = theme
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.prefKey)
            .apply()
    }
}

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
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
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

@Composable
fun McCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder.copy(alpha = 0.65f),
    containerColor: Color = CardBg,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.3.dp, borderColor),
        content = content
    )
}

@Composable
fun McSlot(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceAlt,
    borderColor: Color = CardBorder.copy(alpha = 0.42f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun McXpBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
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
        val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)

        val fillW = w * clamped
        if (fillW > 0f) {
            drawRoundRect(color = color, size = Size(fillW, h), cornerRadius = radius)
            drawRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(2f, 2f),
                size = Size((fillW - 4f).coerceAtLeast(0f), (h * 0.26f).coerceAtLeast(2f))
            )
        }

        val segCount = segments.coerceAtLeast(2)
        val segWidth = w / segCount
        for (i in 1 until segCount) {
            val x = segWidth * i
            drawLine(
                color = trackColor.copy(alpha = 0.78f),
                start = Offset(x, 1f),
                end = Offset(x, h - 1f),
                strokeWidth = 2f
            )
        }

        drawRoundRect(
            color = borderColor,
            cornerRadius = radius,
            style = Stroke(width = 2.2f)
        )
    }
}

/**
 * MCI-Style Ziel-Slider: Zeigt Fortschritt mit leuchtendem Marker, Restwert & Prozent an.
 */
@Composable
fun MacroGoalSliderRow(
    label: String,
    current: Float,
    target: Float,
    unit: String,
    accentColor: Color
) {
    val safeTarget = target.coerceAtLeast(1f)
    val ratio = (current / safeTarget).coerceIn(0f, 1f)
    val remaining = (target - current).roundToInt()
    val over = current > target * 1.03f
    val barColor = if (over) AccentRed else accentColor

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = OnBgColor)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${current.roundToInt()} / ${target.roundToInt()} $unit",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = barColor,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    if (remaining >= 0) "noch $remaining$unit" else "+${-remaining}$unit",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (remaining >= 0) MutedText else AccentRed
                )
            }
        }

        val trackBg = DarkBg
        val borderCol = CardBorder.copy(alpha = 0.55f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
            val w = size.width
            val h = size.height
            val trackH = 8.dp.toPx()
            val topY = (h - trackH) / 2f
            val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            drawRoundRect(color = trackBg, topLeft = Offset(0f, topY), size = Size(w, trackH), cornerRadius = r)
            val fillW = (w * ratio).coerceAtLeast(if (current > 0f) 6f else 0f)
            if (fillW > 0f) {
                drawRoundRect(color = barColor, topLeft = Offset(0f, topY), size = Size(fillW, trackH), cornerRadius = r)
            }
            drawRoundRect(color = borderCol, topLeft = Offset(0f, topY), size = Size(w, trackH), cornerRadius = r, style = Stroke(1.5f))

            // Marker-Thumb wie ein geschliffener Slider-Knopf
            val thumbX = (w * ratio).coerceIn(7.dp.toPx(), w - 7.dp.toPx())
            drawCircle(color = barColor, radius = 6.5.dp.toPx(), center = Offset(thumbX, h / 2f))
            drawCircle(color = trackBg, radius = 2.5.dp.toPx(), center = Offset(thumbX, h / 2f))
        }
    }
}

/**
 * Schlankes Canvas-Liniendiagramm für 1RM-Kraftverlauf & Gewichtskurve mit Trendlinie.
 */
@Composable
fun ApexLineChart(
    values: List<Float>,
    labels: List<String>,
    lineColor: Color,
    unitSuffix: String,
    modifier: Modifier = Modifier
) {
    if (values.size < 2) {
        McSlot(modifier = modifier.fillMaxWidth()) {
            Text(
                "Noch mindestens 2 Einträge an verschiedenen Tagen nötig, um den Verlauf zu zeichnen.",
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
        }
        return
    }

    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 1f
    val span = (maxVal - minVal).coerceAtLeast(1f)
    val gridColor = CardBorder.copy(alpha = 0.25f)
    val bgColor = DarkBg

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Min: ${"%.1f".format(minVal)} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = MutedText)
            Text("Aktuell: ${"%.1f".format(values.last())} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = lineColor, fontWeight = FontWeight.Bold)
            Text("Max: ${"%.1f".format(maxVal)} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val padH = 14.dp.toPx()
            val padV = 12.dp.toPx()
            val plotW = size.width - padH * 2
            val plotH = size.height - padV * 2

            drawRoundRect(color = bgColor, size = size, cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()))
            for (g in 0..2) {
                val y = padV + plotH * (g / 2f)
                drawLine(color = gridColor, start = Offset(padH, y), end = Offset(size.width - padH, y), strokeWidth = 1.5f)
            }

            val stepX = plotW / (values.size - 1).coerceAtLeast(1)
            val path = Path()
            val points = values.mapIndexed { idx, v ->
                val x = padH + idx * stepX
                val normY = (v - minVal) / span
                val y = padV + plotH * (1f - normY)
                Offset(x, y)
            }

            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }

            drawPath(path = path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                drawCircle(color = bgColor, radius = 1.8.dp.toPx(), center = pt)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.firstOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MutedText)
            Text(labels.lastOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
    }
}

/**
 * Stilisierte Übungs-Grafik (Bewegungsschema + hervorgehobene Zielmuskulatur) für jede Übung.
 */
@Composable
fun ExerciseVisualCanvas(
    visualType: String,
    muscleGroup: String,
    modifier: Modifier = Modifier
) {
    val bg = DarkBg
    val bodyCol = MutedText.copy(alpha = 0.72f)
    val accent = AccentGreen
    val secondary = AccentBlue
    val benchCol = CardBorder.copy(alpha = 0.65f)

    Box(modifier = modifier.fillMaxWidth().height(145.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            drawRoundRect(color = bg, size = size, cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()))
            drawRoundRect(color = benchCol, size = size, cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()), style = Stroke(2f))

            // Dezenter Boden
            drawLine(color = benchCol, start = Offset(w * 0.12f, h * 0.86f), end = Offset(w * 0.88f, h * 0.86f), strokeWidth = 3f)

            when (visualType) {
                "PRESS" -> {
                    // Schräg-/Flachbank + Drückbewegung nach oben
                    drawLine(color = benchCol, start = Offset(cx - 55f, h * 0.72f), end = Offset(cx + 45f, h * 0.56f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx + 35f, h * 0.44f))
                    drawLine(color = bodyCol, start = Offset(cx + 22f, h * 0.50f), end = Offset(cx - 32f, h * 0.65f), strokeWidth = 9f, cap = StrokeCap.Round)
                    // Zielmuskel-Highlight (Brust/Schulter)
                    drawCircle(color = accent, radius = 15f, center = Offset(cx + 8f, h * 0.53f))
                    // Arme + Hantel nach oben
                    drawLine(color = secondary, start = Offset(cx + 8f, h * 0.52f), end = Offset(cx + 8f, h * 0.22f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(color = accent, start = Offset(cx - 26f, h * 0.22f), end = Offset(cx + 42f, h * 0.22f), strokeWidth = 7f, cap = StrokeCap.Round)
                    // Richtungspfeil hoch
                    drawLine(color = accent, start = Offset(cx + 68f, h * 0.45f), end = Offset(cx + 68f, h * 0.20f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
                "PULL_VERT" -> {
                    // Stange oben + Zugbewegung nach unten
                    drawLine(color = accent, start = Offset(cx - 58f, h * 0.16f), end = Offset(cx + 58f, h * 0.16f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx, h * 0.34f))
                    drawLine(color = bodyCol, start = Offset(cx, h * 0.44f), end = Offset(cx, h * 0.72f), strokeWidth = 11f, cap = StrokeCap.Round)
                    // Lat-Highlight links & rechts
                    drawCircle(color = accent, radius = 14f, center = Offset(cx - 14f, h * 0.52f))
                    drawCircle(color = accent, radius = 14f, center = Offset(cx + 14f, h * 0.52f))
                    // Arme zur Stange
                    drawLine(color = secondary, start = Offset(cx - 14f, h * 0.46f), end = Offset(cx - 34f, h * 0.18f), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx + 14f, h * 0.46f), end = Offset(cx + 34f, h * 0.18f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                "ROW" -> {
                    // Sitzendes Rudern / horizontaler Zug
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx + 22f, h * 0.32f))
                    drawLine(color = bodyCol, start = Offset(cx + 22f, h * 0.44f), end = Offset(cx + 22f, h * 0.72f), strokeWidth = 11f, cap = StrokeCap.Round)
                    drawLine(color = bodyCol, start = Offset(cx + 22f, h * 0.72f), end = Offset(cx - 36f, h * 0.72f), strokeWidth = 9f, cap = StrokeCap.Round)
                    // Oberer Rücken Highlight
                    drawCircle(color = accent, radius = 15f, center = Offset(cx + 26f, h * 0.50f))
                    // Zugkabel nach vorne
                    drawLine(color = secondary, start = Offset(cx + 16f, h * 0.50f), end = Offset(cx - 60f, h * 0.50f), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 8f, center = Offset(cx - 62f, h * 0.50f))
                }
                "SQUAT" -> {
                    // Kniebeuge / Split Squat / Beinpresse
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx - 6f, h * 0.24f))
                    drawLine(color = bodyCol, start = Offset(cx - 6f, h * 0.36f), end = Offset(cx - 18f, h * 0.58f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 18f, h * 0.58f), end = Offset(cx + 18f, h * 0.65f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(color = bodyCol, start = Offset(cx + 18f, h * 0.65f), end = Offset(cx + 10f, h * 0.84f), strokeWidth = 9f, cap = StrokeCap.Round)
                    // Quads Highlight
                    drawCircle(color = accent, radius = 16f, center = Offset(cx + 4f, h * 0.62f))
                    drawLine(color = accent, start = Offset(cx - 34f, h * 0.34f), end = Offset(cx + 22f, h * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                "HINGE" -> {
                    // RDL / Hip Hinge (gerader Rücken, Hüfte zurück)
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx + 32f, h * 0.36f))
                    drawLine(color = bodyCol, start = Offset(cx + 22f, h * 0.42f), end = Offset(cx - 24f, h * 0.52f), strokeWidth = 10f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 24f, h * 0.52f), end = Offset(cx - 14f, h * 0.84f), strokeWidth = 10f, cap = StrokeCap.Round)
                    // Hamstrings / Glutes Highlight
                    drawCircle(color = accent, radius = 16f, center = Offset(cx - 22f, h * 0.63f))
                    // Hantel senkrecht vor den Schienbeinen
                    drawLine(color = secondary, start = Offset(cx + 8f, h * 0.46f), end = Offset(cx + 8f, h * 0.72f), strokeWidth = 6f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11f, center = Offset(cx + 8f, h * 0.74f))
                }
                "LATERAL" -> {
                    // Seitheben seitlich
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx, h * 0.25f))
                    drawLine(color = bodyCol, start = Offset(cx, h * 0.37f), end = Offset(cx, h * 0.78f), strokeWidth = 11f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 64f, h * 0.42f), end = Offset(cx + 64f, h * 0.42f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 13f, center = Offset(cx - 16f, h * 0.42f))
                    drawCircle(color = accent, radius = 13f, center = Offset(cx + 16f, h * 0.42f))
                    drawCircle(color = accent, radius = 8f, center = Offset(cx - 64f, h * 0.42f))
                    drawCircle(color = accent, radius = 8f, center = Offset(cx + 64f, h * 0.42f))
                }
                "CURL" -> {
                    // Bizeps-Curl Bogen
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx - 18f, h * 0.26f))
                    drawLine(color = bodyCol, start = Offset(cx - 18f, h * 0.38f), end = Offset(cx - 18f, h * 0.78f), strokeWidth = 11f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 14f, h * 0.44f), end = Offset(cx + 2f, h * 0.62f), strokeWidth = 8f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx + 2f, h * 0.62f), end = Offset(cx + 28f, h * 0.42f), strokeWidth = 8f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 14f, center = Offset(cx - 2f, h * 0.52f))
                    drawCircle(color = accent, radius = 9f, center = Offset(cx + 30f, h * 0.40f))
                }
                "TRICEPS" -> {
                    // Trizeps-Streckung
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx - 16f, h * 0.26f))
                    drawLine(color = bodyCol, start = Offset(cx - 16f, h * 0.38f), end = Offset(cx - 16f, h * 0.78f), strokeWidth = 11f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 12f, h * 0.42f), end = Offset(cx + 12f, h * 0.52f), strokeWidth = 8f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx + 12f, h * 0.52f), end = Offset(cx + 18f, h * 0.76f), strokeWidth = 8f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 14f, center = Offset(cx + 2f, h * 0.48f))
                }
                "CALF" -> {
                    // Wadenheben auf Erhöhung
                    drawRect(color = benchCol, topLeft = Offset(cx - 28f, h * 0.76f), size = Size(56f, 12f))
                    drawLine(color = bodyCol, start = Offset(cx, h * 0.24f), end = Offset(cx, h * 0.74f), strokeWidth = 12f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 15f, center = Offset(cx + 6f, h * 0.60f))
                }
                else -> {
                    // Hüfte / Adduktion / Abduktion
                    drawCircle(color = bodyCol, radius = 12f, center = Offset(cx, h * 0.26f))
                    drawLine(color = bodyCol, start = Offset(cx, h * 0.38f), end = Offset(cx, h * 0.58f), strokeWidth = 11f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx, h * 0.58f), end = Offset(cx - 32f, h * 0.82f), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx, h * 0.58f), end = Offset(cx + 32f, h * 0.82f), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 16f, center = Offset(cx, h * 0.62f))
                }
            }
        }
        Text(
            text = "Zielmuskel: $muscleGroup",
            style = MaterialTheme.typography.labelSmall,
            color = AccentGreen,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )
    }
}
