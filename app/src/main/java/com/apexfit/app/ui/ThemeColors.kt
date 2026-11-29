package com.apexfit.app.ui

import android.content.Context
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.Brush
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
    NOIR_GOLD_LILAC(
        prefKey = "NOIR_GOLD_LILAC",
        shortName = "Noir",
        displayName = "Noir · Gelb & Lila",
        subtitle = "Tiefschwarz, ruhige Kanten, dezentes Gelb & sanftes Lila",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF0E0E12),
            surfaceAlt = Color(0xFF17171D),
            cardBorder = Color(0xFF2B2838),
            accentGreen = Color(0xFFE6C34A),
            accentBlue = Color(0xFFA78BFA),
            accentAmber = Color(0xFFF0D26A),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF5F5F8),
            mutedText = Color(0xFF9C98A8)
        )
    ),
    LILAC_MIST(
        prefKey = "LILAC_MIST",
        shortName = "Lila",
        displayName = "Noir · Lila Fokus",
        subtitle = "Schwarz mit ruhigem Violett & zartem Gelb",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF100D16),
            surfaceAlt = Color(0xFF191524),
            cardBorder = Color(0xFF3A2E54),
            accentGreen = Color(0xFFB596FF),
            accentBlue = Color(0xFFE6C34A),
            accentAmber = Color(0xFF9C7CE8),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF6F5FA),
            mutedText = Color(0xFFA197B6)
        )
    ),
    WARM_AMBER_NOIR(
        prefKey = "WARM_AMBER_NOIR",
        shortName = "Gelb",
        displayName = "Noir · Gelb Fokus",
        subtitle = "Schwarz mit gedämpftem Gelb & Flieder",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF100F0D),
            surfaceAlt = Color(0xFF1A1815),
            cardBorder = Color(0xFF3E3622),
            accentGreen = Color(0xFFE6C34A),
            accentBlue = Color(0xFFB39DDB),
            accentAmber = Color(0xFFF2D574),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFFAF8F2),
            mutedText = Color(0xFFA6A092)
        )
    ),
    VELVET_DUSK(
        prefKey = "VELVET_DUSK",
        shortName = "Velvet",
        displayName = "Noir · Lavendel",
        subtitle = "Schwarz mit weichem Lavendel & Gelb",
        palette = ApexPalette(
            darkBg = Color(0xFF000000),
            cardBg = Color(0xFF0D0D13),
            surfaceAlt = Color(0xFF161620),
            cardBorder = Color(0xFF2E2B44),
            accentGreen = Color(0xFFDFC468),
            accentBlue = Color(0xFF9D8DF1),
            accentAmber = Color(0xFFC7B8EA),
            accentRed = Color(0xFFE06C75),
            onBg = Color(0xFFF4F4F8),
            mutedText = Color(0xFF9995AE)
        )
    )
}

object ApexThemeState {
    private const val PREFS_NAME = "apex_theme_prefs_v39"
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
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp, lineHeight = 15.sp)
)

@Composable
fun McCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder.copy(alpha = 0.45f),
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
    borderColor: Color = CardBorder.copy(alpha = 0.35f),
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

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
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
                drawLine(color = trackColor.copy(alpha = 0.5f), start = Offset(x, 1f), end = Offset(x, h - 1f), strokeWidth = 1.5f)
            }
        }
    }
}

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
                    Text("$eatenKcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = OnBgColor, style = MaterialTheme.typography.titleMedium)
                    Text("Gegessen", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }

                Box(modifier = Modifier.size(114.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        drawArc(color = trackColor, startAngle = 140f, sweepAngle = 260f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                        if (progress > 0f) {
                            drawArc(color = ringColor, startAngle = 140f, sweepAngle = 260f * progress, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (remaining >= 0) "$remaining" else "+${-remaining}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = ringColor,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(if (remaining >= 0) "Übrig" else "Drüber", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$targetKcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = OnBgColor, style = MaterialTheme.typography.titleMedium)
                    Text("Ziel", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MciMacroColumn("Proteine", proteinG.roundToInt(), targetProteinG, AccentAmber, Modifier.weight(1f))
                MciMacroColumn("Kohlenhydrate", carbsG.roundToInt(), targetCarbsG, AccentGreen, Modifier.weight(1f))
                MciMacroColumn("Fette", fatG.roundToInt(), targetFatG, AccentBlue, Modifier.weight(1f))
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
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$current / ${target} g", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = OnBgColor)
        McXpBar(progress = current.toFloat() / target.coerceAtLeast(1), color = color, height = 6.dp)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedText, maxLines = 1)
    }
}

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
        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
            val w = size.width
            val h = size.height
            val cols = values.size.coerceAtLeast(1)
            val colSlotW = w / cols
            val barW = (colSlotW * 0.42f).coerceAtMost(26.dp.toPx())
            val topPad = 8.dp.toPx()
            val usableH = h - topPad

            drawLine(color = gridLine, start = Offset(0f, h * 0.5f), end = Offset(w, h * 0.5f), strokeWidth = 1.5f)
            values.forEachIndexed { idx, v ->
                val centerX = colSlotW * idx + colSlotW / 2f
                val leftX = centerX - barW / 2f
                drawRoundRect(color = trackBg.copy(alpha = 0.5f), topLeft = Offset(leftX, topPad), size = Size(barW, usableH), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                if (v > 0f) {
                    val barH = usableH * (v / maxVal).coerceIn(0.08f, 1f)
                    drawRoundRect(color = barColor, topLeft = Offset(leftX, h - barH), size = Size(barW, barH), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dayShortLabels.forEachIndexed { idx, dName ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(dName, style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Text(dayNumbers.getOrElse(idx) { "" }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MutedText)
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
        Canvas(modifier = modifier.fillMaxWidth().height(115.dp)) {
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
                val y = padV + plotH * (1f - ((v - minVal) / span))
                Offset(x, y)
            }
            points.forEachIndexed { idx, pt -> if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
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
 * Sanfte 3D-animierte menschliche Trainingsfigur mit schattierten Gliedmaßen & klarer Bewegung
 * für jede einzelne Übung (inkl. beim Tauschen und im Übungskatalog).
 */
@Composable
fun ExerciseVisualCanvas(
    visualType: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ex_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "motion_phase"
    )

    val bg = SurfaceAlt
    val figLight = Color(0xFF9E98B0)
    val figDark = Color(0xFF4A465C)
    val accent = AccentGreen
    val secondary = AccentBlue
    val rackCol = Color(0xFF5D5870)
    val boxHeight = if (compact) 84.dp else 156.dp

    fun draw3DCapsule(a: Offset, b: Offset, radiusPx: Float, primaryCol: Color) {
        val brush = Brush.linearGradient(
            colors = listOf(primaryCol.copy(alpha = 0.95f), figDark.copy(alpha = 0.85f)),
            start = a,
            end = b
        )
        drawLine(brush = brush, start = a, end = b, strokeWidth = radiusPx * 2f, cap = StrokeCap.Round)
        drawCircle(color = figLight.copy(alpha = 0.7f), radius = radiusPx * 0.72f, center = a)
        drawCircle(color = figLight.copy(alpha = 0.7f), radius = radiusPx * 0.72f, center = b)
    }

    Box(modifier = modifier.fillMaxWidth().height(boxHeight)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.54f
            val floorY = h * 0.88f
            val s = (h / 156f).coerceIn(0.56f, 1.25f)

            // 3D-Bühnenfläche mit leichtem Tiefenschatten
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.72f))),
                size = size,
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )
            drawLine(color = rackCol.copy(alpha = 0.55f), start = Offset(w * 0.10f, floorY), end = Offset(w * 0.90f, floorY), strokeWidth = 2.5f * s, cap = StrokeCap.Round)

            val p = animPhase

            when (visualType) {
                "INCLINE_PRESS", "FLAT_PRESS", "FLY", "PRESS" -> {
                    val tilt = if (visualType == "FLAT_PRESS" || visualType == "FLY") 0f else 14f * s
                    val benchStart = Offset(cx - 44f * s, floorY - 14f * s)
                    val benchEnd = Offset(cx + 34f * s, floorY - (24f * s + tilt))
                    draw3DCapsule(benchStart, benchEnd, 4.5f * s, rackCol)

                    val head = Offset(cx + 30f * s, benchEnd.y - 11f * s)
                    val shoulder = Offset(cx + 16f * s, benchEnd.y - 2f * s)
                    val hip = Offset(cx - 22f * s, benchStart.y - 6f * s)
                    val knee = Offset(cx - 38f * s, floorY - 16f * s)
                    val foot = Offset(cx - 38f * s, floorY)

                    draw3DCapsule(hip, knee, 4.2f * s, figDark)
                    draw3DCapsule(knee, foot, 3.6f * s, figLight)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val lift = p * 22f * s
                    val elbow = Offset(cx + 18f * s, shoulder.y - 12f * s - lift * 0.45f)
                    val hand = Offset(cx + 12f * s, shoulder.y - 24f * s - lift)
                    draw3DCapsule(shoulder, elbow, 3.6f * s, figLight)
                    draw3DCapsule(elbow, hand, 3.2f * s, figLight)
                    drawCircle(color = accent, radius = 6.5f * s, center = shoulder)

                    if (visualType == "FLY") {
                        val spread = (1f - p) * 18f * s
                        drawCircle(color = secondary, radius = 5f * s, center = Offset(hand.x - spread, hand.y))
                        drawCircle(color = secondary, radius = 5f * s, center = Offset(hand.x + spread, hand.y))
                    } else {
                        drawLine(color = secondary, start = Offset(hand.x - 22f * s, hand.y), end = Offset(hand.x + 22f * s, hand.y), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
                    }
                }

                "PULL_VERT" -> {
                    val barY = h * 0.14f
                    drawLine(color = rackCol, start = Offset(cx - 44f * s, barY), end = Offset(cx + 44f * s, barY), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
                    val head = Offset(cx, barY + 26f * s)
                    val shoulder = Offset(cx, barY + 38f * s)
                    val hip = Offset(cx, barY + 72f * s)
                    val foot = Offset(cx, floorY)

                    draw3DCapsule(hip, foot, 4.2f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.4f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val pullY = p * 20f * s
                    val handL = Offset(cx - 24f * s, barY + 4f * s + pullY)
                    val handR = Offset(cx + 24f * s, barY + 4f * s + pullY)
                    draw3DCapsule(shoulder, handL, 3.4f * s, figLight)
                    draw3DCapsule(shoulder, handR, 3.4f * s, figLight)
                    drawCircle(color = accent, radius = 6.5f * s, center = Offset(cx - 10f * s, barY + 54f * s))
                    drawCircle(color = accent, radius = 6.5f * s, center = Offset(cx + 10f * s, barY + 54f * s))
                }

                "ROW", "SHRUG" -> {
                    val hip = Offset(cx + 10f * s, floorY - 28f * s)
                    val shoulder = Offset(cx + 14f * s, floorY - 62f * s - (if (visualType == "SHRUG") p * 8f * s else 0f))
                    val head = Offset(cx + 16f * s, shoulder.y - 14f * s)
                    val knee = Offset(cx - 20f * s, floorY - 28f * s)
                    val foot = Offset(cx - 32f * s, floorY)

                    draw3DCapsule(hip, knee, 4.4f * s, figDark)
                    draw3DCapsule(knee, foot, 3.8f * s, figLight)
                    draw3DCapsule(hip, shoulder, 6.5f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val pullBack = if (visualType == "ROW") p * 16f * s else 0f
                    val hand = Offset(cx - 16f * s + pullBack, shoulder.y + 12f * s)
                    draw3DCapsule(shoulder, hand, 3.5f * s, figLight)
                    drawLine(color = secondary, start = hand, end = Offset(cx - 48f * s, shoulder.y + 12f * s), strokeWidth = 3.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 7.5f * s, center = Offset(cx + 16f * s, shoulder.y + 6f * s))
                }

                "SQUAT", "LUNGE", "LEG_EXT" -> {
                    val drop = p * 18f * s
                    val hip = Offset(cx - 8f * s, floorY - 48f * s + drop)
                    val shoulder = Offset(cx + 2f * s, floorY - 78f * s + drop)
                    val head = Offset(cx + 4f * s, shoulder.y - 13f * s)
                    val knee = Offset(cx + 16f * s, floorY - 34f * s + drop * 0.5f)
                    val foot = Offset(cx + 12f * s, floorY)

                    draw3DCapsule(hip, knee, 4.8f * s, figDark)
                    draw3DCapsule(knee, foot, 4.0f * s, figLight)
                    draw3DCapsule(hip, shoulder, 6.4f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)
                    drawLine(color = secondary, start = Offset(shoulder.x - 24f * s, shoulder.y), end = Offset(shoulder.x + 22f * s, shoulder.y), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
                    drawCircle(color = accent, radius = 7.5f * s, center = Offset(cx + 4f * s, knee.y - 4f * s))
                }

                "HINGE", "LEG_CURL", "GLUTE_BRIDGE" -> {
                    val hingeAngle = p * 22f * s
                    val hip = Offset(cx - 12f * s, floorY - 52f * s)
                    val shoulder = Offset(cx + 18f * s, floorY - 72f * s + hingeAngle * 0.6f)
                    val head = Offset(shoulder.x + 10f * s, shoulder.y + 8f * s)
                    val knee = Offset(cx - 8f * s, floorY - 28f * s)
                    val foot = Offset(cx - 6f * s, floorY)

                    draw3DCapsule(hip, knee, 4.6f * s, figDark)
                    draw3DCapsule(knee, foot, 3.8f * s, figLight)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)
                    drawCircle(color = accent, radius = 7.5f * s, center = hip)
                    drawLine(color = secondary, start = Offset(shoulder.x - 16f * s, shoulder.y + 22f * s), end = Offset(shoulder.x + 16f * s, shoulder.y + 22f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                }

                "LATERAL", "REAR_DELT" -> {
                    val shoulder = Offset(cx, floorY - 76f * s)
                    val head = Offset(cx, shoulder.y - 14f * s)
                    val hip = Offset(cx, floorY - 42f * s)
                    draw3DCapsule(hip, Offset(cx - 12f * s, floorY), 4.2f * s, figDark)
                    draw3DCapsule(hip, Offset(cx + 12f * s, floorY), 4.2f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val armRise = p * 22f * s
                    draw3DCapsule(shoulder, Offset(cx - 42f * s, floorY - 52f * s - armRise), 3.4f * s, figLight)
                    draw3DCapsule(shoulder, Offset(cx + 42f * s, floorY - 52f * s - armRise), 3.4f * s, figLight)
                    drawCircle(color = accent, radius = 6.5f * s, center = Offset(cx - 8f * s, shoulder.y + 2f * s))
                    drawCircle(color = accent, radius = 6.5f * s, center = Offset(cx + 8f * s, shoulder.y + 2f * s))
                }

                "CURL", "HAMMER_CURL", "PREACHER_CURL", "FOREARM" -> {
                    val shoulder = Offset(cx - 10f * s, floorY - 76f * s)
                    val head = Offset(cx - 10f * s, shoulder.y - 14f * s)
                    val hip = Offset(cx - 10f * s, floorY - 42f * s)
                    draw3DCapsule(hip, Offset(cx - 10f * s, floorY), 4.4f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val elbow = Offset(cx - 4f * s, floorY - 54f * s)
                    val hand = Offset(cx + 16f * s, floorY - 54f * s - p * 18f * s)
                    draw3DCapsule(shoulder, elbow, 3.5f * s, figLight)
                    draw3DCapsule(elbow, hand, 3.2f * s, figLight)
                    drawCircle(color = accent, radius = 6.8f * s, center = if (visualType == "FOREARM") hand else Offset(elbow.x, elbow.y + 4f * s))
                    drawCircle(color = secondary, radius = 5f * s, center = hand)
                }

                "TRICEPS", "OVERHEAD_TRI", "DIP" -> {
                    val shoulder = Offset(cx - 10f * s, floorY - 76f * s)
                    val head = Offset(cx - 10f * s, shoulder.y - 14f * s)
                    val hip = Offset(cx - 10f * s, floorY - 42f * s)
                    draw3DCapsule(hip, Offset(cx - 10f * s, floorY), 4.4f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)

                    val elbow = Offset(cx + 4f * s, floorY - 62f * s)
                    val hand = Offset(cx + 14f * s, floorY - 38f * s + p * 16f * s)
                    draw3DCapsule(shoulder, elbow, 3.5f * s, figLight)
                    draw3DCapsule(elbow, hand, 3.2f * s, figLight)
                    drawCircle(color = accent, radius = 6.8f * s, center = Offset(elbow.x - 4f * s, elbow.y - 4f * s))
                }

                "CALF" -> {
                    drawRoundRect(color = rackCol, topLeft = Offset(cx - 18f * s, floorY - 10f * s), size = Size(36f * s, 10f * s), cornerRadius = CornerRadius(4f, 4f))
                    val lift = p * 8f * s
                    val shoulder = Offset(cx, floorY - 80f * s - lift)
                    val head = Offset(cx, shoulder.y - 14f * s)
                    val hip = Offset(cx, floorY - 46f * s - lift)
                    draw3DCapsule(hip, Offset(cx, floorY - 10f * s - lift), 4.4f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)
                    drawCircle(color = accent, radius = 6.5f * s, center = Offset(cx + 4f * s, floorY - 26f * s - lift))
                }

                else -> {
                    val hip = Offset(cx, floorY - 46f * s)
                    val shoulder = Offset(cx, floorY - 76f * s)
                    val head = Offset(cx, shoulder.y - 14f * s)
                    draw3DCapsule(hip, Offset(cx - 22f * s, floorY), 4.4f * s, figDark)
                    draw3DCapsule(hip, Offset(cx + 22f * s, floorY), 4.4f * s, figDark)
                    draw3DCapsule(hip, shoulder, 6.2f * s, figLight)
                    drawCircle(color = figLight, radius = 7.5f * s, center = head)
                    drawCircle(color = accent, radius = 7f * s, center = hip)
                }
            }
        }
        Text(
            text = muscleGroup,
            style = MaterialTheme.typography.labelSmall,
            color = AccentBlue,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
