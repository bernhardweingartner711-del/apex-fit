package com.apexfit.app.ui

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    VOLT(
        "VOLT", "Volt", "Volt · Carbon & Limette", "Graphit, frisches Limettengrün und Gletscherblau",
        ApexPalette(Color(0xFF0A0C0D), Color(0xFF15181A), Color(0xFF202528), Color(0xFF2C3335),
            Color(0xFFC4FA66), Color(0xFF86CFFF), Color(0xFFFFB876), Color(0xFFFF8886),
            Color(0xFFF4F6F4), Color(0xFFABB3B5))
    ),
    NOIR_GOLD_LILAC(
        prefKey = "NOIR_GOLD_LILAC",
        shortName = "Obsidian",
        displayName = "Obsidian · Champagner",
        subtitle = "Tiefschwarz mit warmem Champagner-Gold & ruhigem Schiefer",
        palette = ApexPalette(
            darkBg = Color(0xFF09090B),
            cardBg = Color(0xFF121216),
            surfaceAlt = Color(0xFF1A1A20),
            cardBorder = Color(0xFF27272F),
            accentGreen = Color(0xFFD8B863),
            accentBlue = Color(0xFF8E9BB5),
            accentAmber = Color(0xFFC4A459),
            accentRed = Color(0xFFD96B6B),
            onBg = Color(0xFFF4F4F6),
            mutedText = Color(0xFF8B8B97)
        )
    ),
    LILAC_MIST(
        prefKey = "LILAC_MIST",
        shortName = "Iris",
        displayName = "Obsidian · Iris & Silber",
        subtitle = "Dunkles Graphit mit gedämpftem Iris-Violett & kühlem Silber",
        palette = ApexPalette(
            darkBg = Color(0xFF09090B),
            cardBg = Color(0xFF121117),
            surfaceAlt = Color(0xFF1B1923),
            cardBorder = Color(0xFF2A2736),
            accentGreen = Color(0xFFA794E0),
            accentBlue = Color(0xFF94A3B8),
            accentAmber = Color(0xFFC8B476),
            accentRed = Color(0xFFD96B6B),
            onBg = Color(0xFFF4F4F7),
            mutedText = Color(0xFF8E8B9E)
        )
    ),
    WARM_AMBER_NOIR(
        prefKey = "WARM_AMBER_NOIR",
        shortName = "Sage",
        displayName = "Obsidian · Sage & Sand",
        subtitle = "Ruhiges Salbeigrün mit warmem Sandton auf Tiefschwarz",
        palette = ApexPalette(
            darkBg = Color(0xFF09090B),
            cardBg = Color(0xFF111312),
            surfaceAlt = Color(0xFF191C1B),
            cardBorder = Color(0xFF252A28),
            accentGreen = Color(0xFF7EC49E),
            accentBlue = Color(0xFF8FA3B0),
            accentAmber = Color(0xFFD4B76A),
            accentRed = Color(0xFFD96B6B),
            onBg = Color(0xFFF3F5F4),
            mutedText = Color(0xFF89938E)
        )
    ),
    VELVET_DUSK(
        prefKey = "VELVET_DUSK",
        shortName = "Nordic",
        displayName = "Obsidian · Eisblau",
        subtitle = "Minimalistisches Schieferblau & Platin auf OLED-Schwarz",
        palette = ApexPalette(
            darkBg = Color(0xFF09090B),
            cardBg = Color(0xFF111216),
            surfaceAlt = Color(0xFF181B22),
            cardBorder = Color(0xFF252934),
            accentGreen = Color(0xFF7AA7D9),
            accentBlue = Color(0xFF94A3B8),
            accentAmber = Color(0xFFD6B96E),
            accentRed = Color(0xFFD96B6B),
            onBg = Color(0xFFF3F5F8),
            mutedText = Color(0xFF88909E)
        )
    )
}

object ApexThemeState {
    private const val PREFS_NAME = "apex_theme_prefs_v41"
    private const val KEY_THEME = "selected_theme"

    var activeTheme by mutableStateOf(ApexThemeId.VOLT)
        private set

    val current: ApexPalette
        get() = activeTheme.palette

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME, ApexThemeId.VOLT.prefKey)
        activeTheme = ApexThemeId.entries.firstOrNull { it.prefKey == saved } ?: ApexThemeId.VOLT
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
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val McTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun McCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.06f),
    containerColor: Color = CardBg,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor)
    ) {
        Column(content = content)
    }
}

@Composable
fun McSlot(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceAlt,
    borderColor: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    val border = if (borderColor == Color.Transparent) null else BorderStroke(0.5.dp, borderColor)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = border,
        content = content
    )
}

@Composable
fun ApexSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardBg)
            .border(0.5.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val isSelected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) AccentGreen else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 11.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) DarkBg else MutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ApexPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) AccentGreen.copy(alpha = 0.16f) else SurfaceAlt,
        border = BorderStroke(
            0.5.dp,
            if (selected) AccentGreen.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.06f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) AccentGreen else MutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun McXpBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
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
                drawLine(color = DarkBg.copy(alpha = 0.6f), start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 1.5f)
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
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$eatenKcal", fontWeight = FontWeight.SemiBold, color = OnBgColor, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text("Gegessen", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }

                Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 9.dp.toPx()
                        val inset = strokeW / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        drawArc(
                            color = trackColor,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        if (progress > 0f) {
                            drawArc(
                                color = ringColor,
                                startAngle = 140f,
                                sweepAngle = 260f * progress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (remaining >= 0) "$remaining" else "+${-remaining}",
                            fontWeight = FontWeight.Bold,
                            color = OnBgColor,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            if (remaining >= 0) "kcal übrig" else "kcal drüber",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remaining >= 0) MutedText else AccentRed
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("$targetKcal", fontWeight = FontWeight.SemiBold, color = OnBgColor, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text("Tagesziel", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MciMacroColumn("Proteine", proteinG.roundToInt(), targetProteinG, AccentGreen, Modifier.weight(1f))
                MciMacroColumn("Carbs", carbsG.roundToInt(), targetCarbsG, AccentBlue, Modifier.weight(1f))
                MciMacroColumn("Fette", fatG.roundToInt(), targetFatG, AccentAmber, Modifier.weight(1f))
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
    Column(modifier = modifier, horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedText, maxLines = 1)
        McXpBar(progress = current.toFloat() / target.coerceAtLeast(1), color = color, height = 5.dp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$current", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge, color = OnBgColor)
            Text(" / ${target}g", style = MaterialTheme.typography.bodySmall, color = MutedText)
        }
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
    val trackBg = SurfaceAlt.copy(alpha = 0.45f)
    val gridLine = Color.White.copy(alpha = 0.05f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(86.dp)) {
            val w = size.width
            val h = size.height
            val cols = values.size.coerceAtLeast(1)
            val colSlotW = w / cols
            val barW = (colSlotW * 0.36f).coerceAtMost(20.dp.toPx())
            val topPad = 6.dp.toPx()
            val usableH = h - topPad

            drawLine(color = gridLine, start = Offset(0f, h * 0.5f), end = Offset(w, h * 0.5f), strokeWidth = 1f)
            values.forEachIndexed { idx, v ->
                val centerX = colSlotW * idx + colSlotW / 2f
                val leftX = centerX - barW / 2f
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(leftX, topPad),
                    size = Size(barW, usableH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                if (v > 0f) {
                    val barH = usableH * (v / maxVal).coerceIn(0.08f, 1f)
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(leftX, h - barH),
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
                    Text(dayNumbers.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, color = MutedText.copy(alpha = 0.7f))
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
                "Mindestens 2 Einträge an verschiedenen Tagen nötig, um den Verlauf darzustellen.",
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MutedText
            )
        }
        return
    }

    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 1f
    val span = (maxVal - minVal).coerceAtLeast(1f)
    val gridColor = Color.White.copy(alpha = 0.05f)
    val bgColor = SurfaceAlt.copy(alpha = 0.5f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Min ${"%.1f".format(minVal)} $unitSuffix", style = MaterialTheme.typography.bodySmall, color = MutedText)
            Text("${"%.1f".format(values.last())} $unitSuffix", style = MaterialTheme.typography.labelLarge, color = lineColor)
            Text("Max ${"%.1f".format(maxVal)} $unitSuffix", style = MaterialTheme.typography.bodySmall, color = MutedText)
        }
        Canvas(modifier = modifier.fillMaxWidth().height(116.dp)) {
            val padH = 14.dp.toPx()
            val padV = 14.dp.toPx()
            val plotW = size.width - padH * 2
            val plotH = size.height - padV * 2

            drawRoundRect(color = bgColor, size = size, cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()))
            for (g in 0..2) {
                val y = padV + plotH * (g / 2f)
                drawLine(color = gridColor, start = Offset(padH, y), end = Offset(size.width - padH, y), strokeWidth = 1f)
            }
            val stepX = plotW / (values.size - 1).coerceAtLeast(1)
            val points = values.mapIndexed { idx, v ->
                val x = padH + idx * stepX
                val y = padV + plotH * (1f - ((v - minVal) / span))
                Offset(x, y)
            }
            val path = Path()
            val areaPath = Path()
            points.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    path.moveTo(pt.x, pt.y)
                    areaPath.moveTo(pt.x, size.height - padV)
                    areaPath.lineTo(pt.x, pt.y)
                } else {
                    path.lineTo(pt.x, pt.y)
                    areaPath.lineTo(pt.x, pt.y)
                }
            }
            areaPath.lineTo(points.last().x, size.height - padV)
            areaPath.close()

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = padV,
                    endY = size.height - padV
                )
            )
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            points.forEachIndexed { idx, pt ->
                val isLast = idx == points.lastIndex
                drawCircle(color = lineColor, radius = if (isLast) 4.5.dp.toPx() else 3.dp.toPx(), center = pt)
                drawCircle(color = CardBg, radius = if (isLast) 2.dp.toPx() else 1.4.dp.toPx(), center = pt)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.firstOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MutedText)
            Text(labels.lastOrNull() ?: "", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }
    }
}

/**
 * Strikte 1:1-Visualisierung:
 * Zeigt NUR dann ein Foto, wenn es einen echten, verifizierten 1:1-Treffer gibt.
 * Existiert kein passendes Foto (pair == null), wird in compact-Ansicht GAR NICHTS gerendert!
 */
@Composable
fun ExerciseVisualCanvas(
    visualType: String,
    muscleGroup: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    exerciseName: String = "",
    onHasExactPhoto: ((Boolean, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val overrideRev by ExerciseMediaRepository.overrideRevision.collectAsState()
    var photoPair by remember(exerciseName, muscleGroup, overrideRev) { mutableStateOf<ExercisePhotoPair?>(null) }
    var isLoading by remember(exerciseName, muscleGroup, overrideRev) { mutableStateOf(true) }
    var showEndFrame by remember(exerciseName, muscleGroup, overrideRev) { mutableStateOf(false) }

    LaunchedEffect(exerciseName, muscleGroup, overrideRev) {
        isLoading = true
        val loaded = ExerciseMediaRepository.loadExercisePhotos(
            context = context,
            exerciseName = exerciseName,
            muscleGroup = muscleGroup,
            visualType = visualType
        )
        photoPair = loaded
        onHasExactPhoto?.invoke(loaded != null, loaded?.matchedEnglishName.orEmpty())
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

    val pair = photoPair
    if (compact && pair == null) return

    if (pair == null && !isLoading) {
        McSlot(modifier = modifier.fillMaxWidth()) {
            Text(
                text = "Kein verifiziertes Übungsbild hinterlegt – über „Foto manuell zuordnen“ optional wählbar.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    val boxHeight = if (compact) 82.dp else 210.dp
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(boxHeight)
            .clip(shape)
            .background(if (pair != null) Color(0xFFF2F2F5) else SurfaceAlt),
        contentAlignment = Alignment.Center
    ) {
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
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 3.dp else 6.dp)
                )
            }

            if (!compact) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Text(
                        text = muscleGroup,
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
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

                if (pair.endBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.72f),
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
            }
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = AccentGreen
            )
        }
    }
}
