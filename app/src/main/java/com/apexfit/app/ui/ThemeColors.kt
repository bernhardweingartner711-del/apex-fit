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
    val accentGreen: Color,   // Hauptakzent: dezentes Gelb-Lime
    val accentBlue: Color,    // Sekundärakzent: dezentes Lila
    val accentAmber: Color,   // Warmes Gold-Amber
    val accentRed: Color,     // Korallenrot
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
    NOIR_GOLD_LILAC(
        prefKey = "NOIR_GOLD_LILAC",
        shortName = "Noir",
        displayName = "MCI Noir · Gelb & Lila",
        subtitle = "Reines Schwarz, Ring-Gauges, dezentes Gelb & sanftes Lila",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF101013),
            surfaceAlt = Color(0xFF19191E),
            cardBorder = Color(0xFF2D2A3A),
            accentGreen = Color(0xFFE8C547),
            accentBlue = Color(0xFFA78BFA),
            accentAmber = Color(0xFFF3D46B),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF7F7FA),
            mutedText = Color(0xFF9E9AA8)
        )
    ),
    LILAC_MIST(
        prefKey = "LILAC_MIST",
        shortName = "Lila",
        displayName = "Pitch Black · Lila Fokus",
        subtitle = "Tiefschwarz mit sanftem Violett & zartem Gelb",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF110E18),
            surfaceAlt = Color(0xFF1B1626),
            cardBorder = Color(0xFF3E3159),
            accentGreen = Color(0xFFB596FF),
            accentBlue = Color(0xFFE8C547),
            accentAmber = Color(0xFF9C7CE8),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF8F6FC),
            mutedText = Color(0xFFA398B8)
        )
    ),
    WARM_AMBER_NOIR(
        prefKey = "WARM_AMBER_NOIR",
        shortName = "Gelb",
        displayName = "Pitch Black · Gelb Fokus",
        subtitle = "Reines Schwarz mit warmem Gelb & dezentem Flieder",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF11100E),
            surfaceAlt = Color(0xFF1C1A16),
            cardBorder = Color(0xFF423A24),
            accentGreen = Color(0xFFE8C547),
            accentBlue = Color(0xFFB39DDB),
            accentAmber = Color(0xFFF5D878),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFFAF8F2),
            mutedText = Color(0xFFA8A294)
        )
    ),
    VELVET_DUSK(
        prefKey = "VELVET_DUSK",
        shortName = "Velvet",
        displayName = "Velvet Black · Gelb & Lavendel",
        subtitle = "Samtschwarz mit weichem Lavendel & gedämpftem Gelb",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF0E0E14),
            surfaceAlt = Color(0xFF171721),
            cardBorder = Color(0xFF312E47),
            accentGreen = Color(0xFFDFC468),
            accentBlue = Color(0xFF9D8DF1),
            accentAmber = Color(0xFFC7B8EA),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF5F5F9),
            mutedText = Color(0xFF9B97B0)
        )
    )
}

object ApexThemeState {
    private const val PREFS_NAME = "apex_theme_prefs_v35"
    private const val KEY_THEME = "selected_theme"

    var activeTheme by mutableStateOf(ApexThemeId.NOIR_GOLD_LILAC)
        private set

    val current: ApexPalette
        get() = activeTheme.palette

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME, ApexThemeId.NOIR_GOLD_LILAC.prefKey)
        activeTheme = ApexThemeId.entries.firstOrNull { it.prefKey == saved } ?: ApexThemeId.NOIR_GOLD_LILAC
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
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

val McTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

@Composable
fun McCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder.copy(alpha = 0.55f),
    containerColor: Color = CardBg,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
fun McSlot(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceAlt,
    borderColor: Color = CardBorder.copy(alpha = 0.4f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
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
    height: Dp = 8.dp,
    segments: Int = 1
) {
    val clamped = progress.coerceIn(0f, 1f)
    val trackColor = SurfaceAlt

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)

        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)

        val fillW = w * clamped
        if (fillW > 0f) {
            drawRoundRect(color = color, size = Size(fillW, h), cornerRadius = radius)
        }

        if (segments > 1) {
            val segWidth = w / segments
            for (i in 1 until segments) {
                val x = segWidth * i
                drawLine(
                    color = trackColor.copy(alpha = 0.5f),
                    start = Offset(x, 1f),
                    end = Offset(x, h - 1f),
                    strokeWidth = 1.5f
                )
            }
        }
    }
}

/**
 * MCI-Stil: Offener Kreis-Bogen oben (Gegessen / Übrig / Ziel) + 3 horizontale Makro-Balken darunter.
 */
@Composable
fun MciNutritionOverviewCard(
    eatenKcal: Int,
    targetKcal: Int,
    proteinG: Float,
    targetProteinG: Int,
    carbsG: Float,
    targetCarbsG: Int,
    fatG: Float,
    targetFatG: Int,
    modifier: Modifier = Modifier
) {
    val safeTarget = targetKcal.coerceAtLeast(1)
    val remaining = targetKcal - eatenKcal
    val progress = (eatenKcal.toFloat() / safeTarget).coerceIn(0f, 1f)
    val ringColor = if (eatenKcal > targetKcal * 1.03f) AccentRed else AccentGreen
    val trackColor = SurfaceAlt

    McCard(modifier = modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$eatenKcal",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = OnBgColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("Gegessen", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }

                Box(modifier = Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val startAngle = 140f
                        val sweepMax = 260f

                        drawArc(
                            color = trackColor,
                            startAngle = startAngle,
                            sweepAngle = sweepMax,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        if (progress > 0f) {
                            drawArc(
                                color = ringColor,
                                startAngle = startAngle,
                                sweepAngle = sweepMax * progress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (remaining >= 0) "$remaining" else "+${-remaining}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = ringColor,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            if (remaining >= 0) "Übrig" else "Drüber",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$targetKcal",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = OnBgColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text("Ziel", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            }

            // 3 Makro-Spalten wie bei MCI (Proteine, Kohlenhydrate, Fette)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MciMacroColumn(
                    label = "Proteine",
                    current = proteinG.roundToInt(),
                    target = targetProteinG,
                    color = AccentAmber,
                    modifier = Modifier.weight(1f)
                )
                MciMacroColumn(
                    label = "Kohlenhydrate",
                    current = carbsG.roundToInt(),
                    target = targetCarbsG,
                    color = AccentGreen,
                    modifier = Modifier.weight(1f)
                )
                MciMacroColumn(
                    label = "Fette",
                    current = fatG.roundToInt(),
                    target = targetFatG,
                    color = AccentBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MciMacroColumn(
    label: String,
    current: Int,
    target: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$current / ${target} g",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            color = OnBgColor
        )
        McXpBar(
            progress = current.toFloat() / target.coerceAtLeast(1),
            color = color,
            height = 6.dp,
            segments = 1
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedText)
    }
}

/**
 * MCI-Stil 7-Tage Balkendiagramm (Mo..So mit Datum darunter).
 */
@Composable
fun MciSevenDayBarChart(
    dayShortLabels: List<String>,
    dayNumbers: List<String>,
    values: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    val trackBg = SurfaceAlt
    val gridLine = CardBorder.copy(alpha = 0.35f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val w = size.width
            val h = size.height
            val cols = values.size.coerceAtLeast(1)
            val colSlotW = w / cols
            val barW = (colSlotW * 0.42f).coerceAtMost(26.dp.toPx())
            val topPad = 8.dp.toPx()
            val usableH = h - topPad

            // Gestrichelte Mittellinie wie in den MCI-Statistiken
            drawLine(
                color = gridLine,
                start = Offset(0f, h * 0.5f),
                end = Offset(w, h * 0.5f),
                strokeWidth = 1.5f
            )

            values.forEachIndexed { idx, v ->
                val centerX = colSlotW * idx + colSlotW / 2f
                val leftX = centerX - barW / 2f
                // Hintergrund-Säule
                drawRoundRect(
                    color = trackBg.copy(alpha = 0.5f),
                    topLeft = Offset(leftX, topPad),
                    size = Size(barW, usableH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (v > 0f) {
                    val ratio = (v / maxVal).coerceIn(0.08f, 1f)
                    val barH = usableH * ratio
                    val topY = h - barH
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(leftX, topY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dayShortLabels.forEachIndexed { idx, dName ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(dName, style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Text(
                        dayNumbers.getOrElse(idx) { "" },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )
                }
            }
        }
    }
}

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
    val bgColor = SurfaceAlt

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Min: ${"%.1f".format(minVal)} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = MutedText)
            Text("Aktuell: ${"%.1f".format(values.last())} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = lineColor, fontWeight = FontWeight.Bold)
            Text("Max: ${"%.1f".format(maxVal)} $unitSuffix", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(115.dp)
        ) {
            val padH = 14.dp.toPx()
            val padV = 12.dp.toPx()
            val plotW = size.width - padH * 2
            val plotH = size.height - padV * 2

            drawRoundRect(color = bgColor, size = size, cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()))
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

            drawPath(path = path, color = lineColor, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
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
 * Saubere MCI-artige Figur- & Geräte-Illustration für jede Übung.
 */
@Composable
fun ExerciseVisualCanvas(
    visualType: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val bg = SurfaceAlt
    val figureCol = Color(0xFFD4D0DC)
    val accent = AccentGreen
    val secondary = AccentBlue
    val equipCol = Color(0xFF6B677B)
    val boxHeight = if (compact) 76.dp else 145.dp

    Box(modifier = modifier.fillMaxWidth().height(boxHeight)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f

            drawRoundRect(color = bg, size = size, cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()))
            drawLine(color = equipCol.copy(alpha = 0.65f), start = Offset(w * 0.12f, h * 0.86f), end = Offset(w * 0.88f, h * 0.86f), strokeWidth = 2.5f, cap = StrokeCap.Round)

            val s = (h / 145f).coerceIn(0.55f, 1.25f)

            when (visualType) {
                "PRESS" -> {
                    // Bank + Figur + hervorgehobene Brust/Schulter + Hantel
                    drawLine(color = equipCol, start = Offset(cx - 46f * s, h * 0.72f), end = Offset(cx + 38f * s, h * 0.56f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx + 30f * s, h * 0.44f))
                    drawLine(color = figureCol, start = Offset(cx + 18f * s, h * 0.50f), end = Offset(cx - 26f * s, h * 0.66f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11f * s, center = Offset(cx + 6f * s, h * 0.52f))
                    drawLine(color = figureCol, start = Offset(cx + 6f * s, h * 0.52f), end = Offset(cx + 6f * s, h * 0.24f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 22f * s, h * 0.24f), end = Offset(cx + 34f * s, h * 0.24f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
                }
                "PULL_VERT" -> {
                    drawLine(color = secondary, start = Offset(cx - 48f * s, h * 0.16f), end = Offset(cx + 48f * s, h * 0.16f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx, h * 0.34f))
                    drawLine(color = figureCol, start = Offset(cx, h * 0.44f), end = Offset(cx, h * 0.74f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 10.5f * s, center = Offset(cx - 11f * s, h * 0.52f))
                    drawCircle(color = accent, radius = 10.5f * s, center = Offset(cx + 11f * s, h * 0.52f))
                    drawLine(color = figureCol, start = Offset(cx - 11f * s, h * 0.46f), end = Offset(cx - 28f * s, h * 0.18f), strokeWidth = 5f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx + 11f * s, h * 0.46f), end = Offset(cx + 28f * s, h * 0.18f), strokeWidth = 5f * s, cap = StrokeCap.Round)
                }
                "ROW" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx + 18f * s, h * 0.32f))
                    drawLine(color = figureCol, start = Offset(cx + 18f * s, h * 0.44f), end = Offset(cx + 18f * s, h * 0.74f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx + 18f * s, h * 0.74f), end = Offset(cx - 30f * s, h * 0.74f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11.5f * s, center = Offset(cx + 22f * s, h * 0.50f))
                    drawLine(color = secondary, start = Offset(cx + 14f * s, h * 0.50f), end = Offset(cx - 48f * s, h * 0.50f), strokeWidth = 5f * s, cap = StrokeCap.Round)
                }
                "SQUAT" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx - 6f * s, h * 0.24f))
                    drawLine(color = figureCol, start = Offset(cx - 6f * s, h * 0.36f), end = Offset(cx - 16f * s, h * 0.58f), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx - 16f * s, h * 0.58f), end = Offset(cx + 16f * s, h * 0.65f), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx + 16f * s, h * 0.65f), end = Offset(cx + 10f * s, h * 0.84f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 12f * s, center = Offset(cx + 4f * s, h * 0.62f))
                    drawLine(color = secondary, start = Offset(cx - 28f * s, h * 0.34f), end = Offset(cx + 18f * s, h * 0.34f), strokeWidth = 5f * s, cap = StrokeCap.Round)
                }
                "HINGE" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx + 26f * s, h * 0.36f))
                    drawLine(color = figureCol, start = Offset(cx + 18f * s, h * 0.42f), end = Offset(cx - 20f * s, h * 0.52f), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx - 20f * s, h * 0.52f), end = Offset(cx - 12f * s, h * 0.84f), strokeWidth = 8f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 12f * s, center = Offset(cx - 16f * s, h * 0.63f))
                    drawLine(color = secondary, start = Offset(cx + 8f * s, h * 0.46f), end = Offset(cx + 8f * s, h * 0.72f), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = secondary, radius = 8f * s, center = Offset(cx + 8f * s, h * 0.74f))
                }
                "LATERAL" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx, h * 0.25f))
                    drawLine(color = figureCol, start = Offset(cx, h * 0.37f), end = Offset(cx, h * 0.80f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx - 50f * s, h * 0.42f), end = Offset(cx + 50f * s, h * 0.42f), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 10f * s, center = Offset(cx - 13f * s, h * 0.42f))
                    drawCircle(color = accent, radius = 10f * s, center = Offset(cx + 13f * s, h * 0.42f))
                }
                "CURL" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx - 16f * s, h * 0.26f))
                    drawLine(color = figureCol, start = Offset(cx - 16f * s, h * 0.38f), end = Offset(cx - 16f * s, h * 0.80f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx - 12f * s, h * 0.44f), end = Offset(cx + 2f * s, h * 0.62f), strokeWidth = 6f * s, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx + 2f * s, h * 0.62f), end = Offset(cx + 22f * s, h * 0.42f), strokeWidth = 6f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11f * s, center = Offset(cx - 2f * s, h * 0.52f))
                }
                "TRICEPS" -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx - 14f * s, h * 0.26f))
                    drawLine(color = figureCol, start = Offset(cx - 14f * s, h * 0.38f), end = Offset(cx - 14f * s, h * 0.80f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx - 10f * s, h * 0.42f), end = Offset(cx + 10f * s, h * 0.52f), strokeWidth = 6f * s, cap = StrokeCap.Round)
                    drawLine(color = secondary, start = Offset(cx + 10f * s, h * 0.52f), end = Offset(cx + 16f * s, h * 0.76f), strokeWidth = 6f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11f * s, center = Offset(cx + 2f * s, h * 0.48f))
                }
                "CALF" -> {
                    drawRect(color = equipCol, topLeft = Offset(cx - 22f * s, h * 0.76f), size = Size(44f * s, 9f * s))
                    drawLine(color = figureCol, start = Offset(cx, h * 0.24f), end = Offset(cx, h * 0.74f), strokeWidth = 9f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 11f * s, center = Offset(cx + 5f * s, h * 0.60f))
                }
                else -> {
                    drawCircle(color = figureCol, radius = 9.5f * s, center = Offset(cx, h * 0.26f))
                    drawLine(color = figureCol, start = Offset(cx, h * 0.38f), end = Offset(cx, h * 0.58f), strokeWidth = 8.5f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx, h * 0.58f), end = Offset(cx - 26f * s, h * 0.84f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawLine(color = figureCol, start = Offset(cx, h * 0.58f), end = Offset(cx + 26f * s, h * 0.84f), strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 12f * s, center = Offset(cx, h * 0.62f))
                }
            }
        }
        Text(
            text = muscleGroup,
            style = MaterialTheme.typography.labelSmall,
            color = AccentBlue,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
