package com.apexfit.app.ui

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexfit.app.network.ExerciseMediaRepository
import com.apexfit.app.network.ExercisePhotoPair
import kotlinx.coroutines.delay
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
    private const val PREFS_NAME = "apex_theme_prefs_v41"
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
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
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
        shape = RoundedCornerShape(22.dp),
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
        shape = RoundedCornerShape(16.dp),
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
 * Echte Übungsfotos aus free-exercise-db mit flüssiger Start- <-> Endpositions-Animation.
 * Kein Strichmännchen-Canvas mehr!
 */
@Composable
fun ExerciseVisualCanvas(
    visualType: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    exerciseName: String = ""
) {
    val context = LocalContext.current
    val overrideRev by ExerciseMediaRepository.overrideRevision.collectAsState()
    var photoPair by remember(exerciseName, muscleGroup, visualType, overrideRev) { mutableStateOf<ExercisePhotoPair?>(null) }
    var isLoading by remember(exerciseName, muscleGroup, visualType, overrideRev) { mutableStateOf(true) }
    var showEndFrame by remember(exerciseName, muscleGroup, visualType, overrideRev) { mutableStateOf(false) }

    LaunchedEffect(exerciseName, muscleGroup, visualType, overrideRev) {
        isLoading = true
        photoPair = ExerciseMediaRepository.loadExercisePhotos(
            context = context,
            exerciseName = exerciseName,
            muscleGroup = muscleGroup,
            visualType = visualType
        )
        isLoading = false
    }

    LaunchedEffect(photoPair) {
        val pair = photoPair ?: return@LaunchedEffect
        if (pair.endBitmap != null) {
            while (true) {
                delay(1450L)
                showEndFrame = !showEndFrame
            }
        }
    }

    val boxHeight = if (compact) 86.dp else 196.dp
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(boxHeight)
            .clip(shape)
            .background(SurfaceAlt),
        contentAlignment = Alignment.Center
    ) {
        val pair = photoPair
        if (pair != null) {
            Crossfade(
                targetState = showEndFrame && pair.endBitmap != null,
                animationSpec = tween(durationMillis = 420),
                label = "exercise_photo_crossfade"
            ) { isEnd ->
                val bmp = if (isEnd && pair.endBitmap != null) pair.endBitmap else pair.startBitmap
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = exerciseName.ifBlank { muscleGroup },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            ) {
                Text(
                    text = muscleGroup,
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentGreen,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            if (!compact) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                ) {
                    Text(
                        text = pair.matchedEnglishName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (!compact && pair.endBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Text(
                        text = if (showEndFrame) "Ende" else "Start",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        } else if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(if (compact) 20.dp else 28.dp),
                strokeWidth = 2.dp,
                color = AccentGreen
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(muscleGroup, style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                Text("Kein Netz – Bild lädt online", style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
        }
    }
}
