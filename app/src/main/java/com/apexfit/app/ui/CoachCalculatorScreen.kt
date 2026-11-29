package com.apexfit.app.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.DayExceptionEntity
import com.apexfit.app.data.FoodLogEntity
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.data.WeightLogEntity
import com.apexfit.app.data.WorkoutSetEntity
import com.apexfit.app.domain.AdaptiveCheckInEngine
import com.apexfit.app.domain.NavyBodyFatCalculator
import com.apexfit.app.domain.NutritionCalculator
import com.apexfit.app.domain.ProgressAnalytics
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private data class CoachGoalOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultTargetKfaMale: Float,
    val defaultTargetKfaFemale: Float
)

private data class CoachRecommendation(
    val phaseCode: String,
    val phaseLabel: String,
    val colorKey: String,
    val headline: String,
    val reason: String,
    val targetWeightKg: Float,
    val estimatedWeeks: Int,
    val actionTip: String,
    val performanceOffsetKcal: Int = 0
)

private fun evaluateGoalCoach(
    goalId: String,
    currentWeightKg: Float,
    currentKfa: Float,
    targetKfa: Float,
    isMale: Boolean,
    strengthTrendPercent: Float?
): CoachRecommendation {
    val leanMassKg = currentWeightKg * (1f - (currentKfa / 100f))
    val safeTargetKfa = targetKfa.coerceIn(if (isMale) 8f else 16f, 35f)
    val targetWeightForKfa = (leanMassKg / (1f - (safeTargetKfa / 100f))).coerceIn(40f, 160f)
    val kfaDiff = currentKfa - safeTargetKfa
    val bulkUpperLimit = if (isMale) 17f else 26f

    if (goalId == "PERFORMANCE") {
        val trend = strengthTrendPercent ?: 0f
        val (offset, headline, reason) = when {
            currentKfa > bulkUpperLimit + 2f -> Triple(
                -300,
                "Dynamisch: Moderates Defizit (-300 kcal)",
                "Dein KFA (${"%.0f".format(currentKfa)}%) ist hoch für Leistungssport. Ein sanftes Defizit senkt Körperfett, während deine Trainingsleistung geschützt bleibt."
            )
            trend >= 2.0f -> Triple(
                +150,
                "Dynamisch: Performance-Fuel (+150 kcal)",
                "Deine 1RM-Werte steigen stark (${"%+.1f".format(trend)}%). Der Coach erhöht deine Carbs leicht, um den Fortschritt weiter zu füttern."
            )
            trend <= -2.0f -> Triple(
                +100,
                "Dynamisch: Regenerations-Boost (+100 kcal)",
                "Deine Kraftwerte zeigen leichte Ermüdung (${"%+.1f".format(trend)}%). Kurz mehr Energie + Schlaf bringt die Progression zurück."
            )
            else -> Triple(
                0,
                "Dynamisch: Leistungsorientierter Erhalt",
                "KFA (${"%.0f".format(currentKfa)}%) & Trainingsleistung laufen im Gleichgewicht. Kalorien passen sich automatisch an deine nächsten Workouts & Weigh-ins an."
            )
        }
        return CoachRecommendation(
            phaseCode = "ADAPTIVE",
            phaseLabel = "LEISTUNGS-ADAPTIV",
            colorKey = "GREEN",
            headline = headline,
            reason = reason,
            targetWeightKg = if (offset < 0) targetWeightForKfa else currentWeightKg,
            estimatedWeeks = 8,
            actionTip = "Passt sich laufend an deine 1RM-Entwicklung & deinen 7-Tage-Gewichtstrend an.",
            performanceOffsetKcal = offset
        )
    }

    return when {
        goalId == "RECOMP" -> CoachRecommendation(
            phaseCode = "MAINTAIN",
            phaseLabel = "HALTEN / RECOMP",
            colorKey = "BLUE",
            headline = "Empfehlung: Kalorien halten & stärker werden",
            reason = "Du hältst dein Gewicht stabil (~${"%.1f".format(currentWeightKg)} kg), hältst Protein hoch und verbesserst über Progression deine Form Richtung ${"%.0f".format(safeTargetKfa)}% KFA.",
            targetWeightKg = currentWeightKg,
            estimatedWeeks = 8,
            actionTip = "Fokus: Erhaltungskalorien, 2,0 g Protein/kg, 0,8 g Fett/kg, Rest Carbs."
        )
        kfaDiff > 1.2f || (goalId != "BULK" && currentKfa > bulkUpperLimit) -> {
            val kgToLose = (currentWeightKg - targetWeightForKfa).coerceAtLeast(1.0f)
            val weeks = (kgToLose / 0.45f).roundToInt().coerceAtLeast(2)
            CoachRecommendation(
                phaseCode = "CUT",
                phaseLabel = "CUT (FETTABBAU)",
                colorKey = "AMBER",
                headline = "Empfehlung: Cutten bis ca. ${"%.0f".format(safeTargetKfa)}% KFA",
                reason = "Dein aktueller KFA (${"%.0f".format(currentKfa)}%) liegt über deinem Ziel (${"%.0f".format(safeTargetKfa)}%). Ein kontrollierter Cut (-450 kcal/Tag) bringt dich in ca. $weeks Wochen auf ~${"%.1f".format(targetWeightForKfa)} kg.",
                targetWeightKg = targetWeightForKfa,
                estimatedWeeks = weeks,
                actionTip = "Fokus: 2,0 g Protein/kg, 0,8 g Fett/kg, Rest Kohlenhydrate."
            )
        }
        goalId == "BULK" && currentKfa > bulkUpperLimit -> {
            val miniCutTargetKfa = if (isMale) 14f else 23f
            val miniCutWeight = (leanMassKg / (1f - (miniCutTargetKfa / 100f)))
            val weeks = ((currentWeightKg - miniCutWeight).coerceAtLeast(1.5f) / 0.5f).roundToInt().coerceAtLeast(3)
            CoachRecommendation(
                phaseCode = "CUT",
                phaseLabel = "MINI-CUT VOR DEM BULK",
                colorKey = "AMBER",
                headline = "Erst Mini-Cut auf ~${"%.0f".format(miniCutTargetKfa)}% KFA, dann bulken",
                reason = "Aktuell bist du mit ${"%.0f".format(currentKfa)}% KFA über dem optimalen Startbereich (≤ ${"%.0f".format(bulkUpperLimit)}%). Ein kurzer Mini-Cut schafft Puffer für einen sauberen Lean Bulk.",
                targetWeightKg = miniCutWeight,
                estimatedWeeks = weeks,
                actionTip = "Danach bei ~${"%.0f".format(miniCutTargetKfa)}% KFA direkt in den Lean Bulk wechseln."
            )
        }
        goalId == "BULK" || kfaDiff < -1.0f -> CoachRecommendation(
            phaseCode = "LEAN_BULK",
            phaseLabel = "LEAN BULK (AUFBAU)",
            colorKey = "GREEN",
            headline = "Empfehlung: Sauberer Lean Bulk (+250 kcal)",
            reason = "Mit ${"%.0f".format(currentKfa)}% KFA hast du genügend Spielraum für gezielten Muskelaufbau. Zieltempo: +0,2 bis +0,3 kg pro Woche.",
            targetWeightKg = currentWeightKg + 3.0f,
            estimatedWeeks = 12,
            actionTip = "Fokus: +250 kcal Überschuss, 2,0 g Protein/kg, 0,8 g Fett/kg, Rest Carbs."
        )
        else -> CoachRecommendation(
            phaseCode = "MAINTAIN",
            phaseLabel = "ERHALT (FORM HALTEN)",
            colorKey = "BLUE",
            headline = "Empfehlung: Form & Gewicht halten",
            reason = "Dein aktueller KFA (${"%.0f".format(currentKfa)}%) liegt bereits genau in deinem Zielbereich (${"%.0f".format(safeTargetKfa)}%).",
            targetWeightKg = currentWeightKg,
            estimatedWeeks = 6,
            actionTip = "Fokus: Erhaltungskalorien, Gewicht im 7-Tage-Schnitt stabil halten."
        )
    }
}

private fun kfaVisualGuide(kfa: Float, isMale: Boolean): String {
    return if (isMale) {
        when {
            kfa < 11f -> "Sehr definiert: Sixpack & Adern deutlich sichtbar"
            kfa < 14f -> "Athletisch: Obere Bauchmuskeln & klare Muskelkonturen"
            kfa < 17f -> "Fit & solide: Flacher Bauch, leichte Konturen bei Licht"
            kfa < 21f -> "Durchschnittlich: Muskulatur sichtbar, Bauch eher weich"
            else -> "Höhere Fettreserven: Deutliches Potenzial für einen Cut"
        }
    } else {
        when {
            kfa < 19f -> "Sehr definiert: Bauchmuskeln & klare Linien sichtbar"
            kfa < 23f -> "Athletisch & straff: Sportliche Konturen"
            kfa < 27f -> "Fit & ausgewogen: Gesunder Wohlfühlbereich"
            else -> "Höhere Fettreserven: Gutes Potenzial für einen Cut"
        }
    }
}

@Composable
fun CoachCalculatorScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    weightLogs: List<WeightLogEntity>,
    allSets: List<WorkoutSetEntity>,
    dayExceptions: List<DayExceptionEntity>,
    recentFoodLogs: List<FoodLogEntity> = emptyList()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apex_coach_prefs", Context.MODE_PRIVATE) }
    val photoKfaEstimate by vm.bodyFatPhotoEstimate.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    val goalOptions = remember {
        listOf(
            CoachGoalOption("PERFORMANCE", "Leistungs-Adaptiv", "Passt sich live an Kraft & Gewicht an", 13f, 21f),
            CoachGoalOption("SHRED", "Sixpack / Definiert", "Maximal sichtbare Definition", 11f, 19f),
            CoachGoalOption("ATHLETIC", "Athletisch & schlank", "Sportliche Form fürs ganze Jahr", 13f, 21f),
            CoachGoalOption("BULK", "Muskelaufbau", "Kraft & Masse sauber aufbauen", 15f, 23f),
            CoachGoalOption("RECOMP", "Halten & Recomp", "Gewicht stabil, Form verbessern", 14f, 22f)
        )
    }

    var selectedGoalId by remember { mutableStateOf(prefs.getString("goal_id", "PERFORMANCE") ?: "PERFORMANCE") }
    var currentKfa by remember { mutableFloatStateOf(prefs.getFloat("current_kfa", if (profile.isMale) 16f else 24f)) }
    var targetKfa by remember { mutableFloatStateOf(prefs.getFloat("target_kfa", if (profile.isMale) 13f else 21f)) }
    var startWeightKg by remember { mutableFloatStateOf(prefs.getFloat("start_weight_kg", profile.weightKg)) }

    var showNavyDialog by remember { mutableStateOf(false) }

    var weightStr by remember(profile) { mutableStateOf(profile.weightKg.toString()) }
    var heightStr by remember(profile) { mutableStateOf(profile.heightCm.toString()) }
    var ageStr by remember(profile) { mutableStateOf(profile.age.toString()) }
    var isMale by remember(profile) { mutableStateOf(profile.isMale) }
    var activity by remember(profile) { mutableFloatStateOf(profile.activityMultiplier) }
    var phase by remember(profile) { mutableStateOf(profile.goalPhase) }
    var waterStr by remember(profile) { mutableStateOf(profile.waterGoalMl.toString()) }
    var caffeineStr by remember(profile) { mutableStateOf(profile.caffeineLimitMg.toString()) }
    var bedtimeHourStr by remember(profile) { mutableStateOf(profile.bedtimeHour.toString()) }

    var quickWeightInput by remember { mutableStateOf(profile.weightKg.toString()) }

    val activeWeightKg = weightLogs.firstOrNull()?.weightKg ?: (weightStr.replace(",", ".").toFloatOrNull() ?: profile.weightKg)
    val activeHeightCm = heightStr.toIntOrNull() ?: profile.heightCm
    val strengthTrend = remember(allSets) { ProgressAnalytics.overallStrengthTrendPercent(allSets) }
    val hasTodayException = dayExceptions.any { it.date == LocalDate.now().toString() }

    val kfaPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            vm.estimateBodyFatFromPhoto(bmp, isMale, activeWeightKg, activeHeightCm)
        }
    }

    val coachAdvice = remember(selectedGoalId, activeWeightKg, currentKfa, targetKfa, isMale, strengthTrend) {
        evaluateGoalCoach(selectedGoalId, activeWeightKg, currentKfa, targetKfa, isMale, strengthTrend)
    }
    val coachColor = when (coachAdvice.colorKey) {
        "GREEN" -> AccentGreen
        "BLUE" -> AccentBlue
        else -> AccentAmber
    }

    val calc = remember(weightStr, heightStr, ageStr, isMale, activity, phase, coachAdvice.performanceOffsetKcal) {
        NutritionCalculator.calculate(
            weightKg = weightStr.replace(",", ".").toFloatOrNull() ?: 80f,
            heightCm = heightStr.toIntOrNull() ?: 180,
            age = ageStr.toIntOrNull() ?: 19,
            isMale = isMale,
            activityMultiplier = activity,
            goalPhase = phase,
            performanceOffsetKcal = coachAdvice.performanceOffsetKcal
        )
    }

    val checkIn = remember(weightLogs, profile, strengthTrend, hasTodayException) {
        AdaptiveCheckInEngine.evaluate(weightLogs, profile, strengthTrend, hasTodayException)
    }

    val goalProgress = remember(startWeightKg, activeWeightKg, coachAdvice.targetWeightKg) {
        val totalDistance = abs(coachAdvice.targetWeightKg - startWeightKg)
        if (totalDistance < 0.3f) 1f else {
            val done = if (coachAdvice.targetWeightKg < startWeightKg) startWeightKg - activeWeightKg else activeWeightKg - startWeightKg
            (done / totalDistance).coerceIn(0f, 1f)
        }
    }

    val last7Dates = remember { (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) } }
    val shortDayLabels = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    val dayNumLabels = last7Dates.map { it.dayOfMonth.toString() }
    val kcal7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.calories }.toFloat() }
    val prot7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.protein.toDouble() }.toFloat() }
    val carbs7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.carbs.toDouble() }.toFloat() }
    val fat7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.fat.toDouble() }.toFloat() }

    photoKfaEstimate?.let { est ->
        AlertDialog(
            onDismissRequest = { vm.clearBodyFatPhotoEstimate() },
            containerColor = CardBg,
            title = { Text("KI-Körperfett-Schätzung") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Geschätzter KFA: ${"%.1f".format(est.estimatedKfaPercent)} %",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = AccentGreen,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(est.confidenceNote, style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            },
            confirmButton = {
                Button(onClick = {
                    currentKfa = est.estimatedKfaPercent.roundToInt().toFloat()
                    prefs.edit().putFloat("current_kfa", currentKfa).apply()
                    vm.clearBodyFatPhotoEstimate()
                }) { Text("Übernehmen") }
            },
            dismissButton = { TextButton(onClick = { vm.clearBodyFatPhotoEstimate() }) { Text("Verwerfen") } }
        )
    }

    if (showNavyDialog) {
        var waistStr by remember { mutableStateOf("84") }
        var neckStr by remember { mutableStateOf("38") }
        var hipStr by remember { mutableStateOf("95") }
        val hVal = heightStr.toFloatOrNull() ?: profile.heightCm.toFloat()
        val computedKfa = NavyBodyFatCalculator.calculate(
            isMale = isMale,
            heightCm = hVal,
            waistCm = waistStr.replace(",", ".").toFloatOrNull() ?: 0f,
            neckCm = neckStr.replace(",", ".").toFloatOrNull() ?: 0f,
            hipCm = hipStr.replace(",", ".").toFloatOrNull() ?: 95f
        )

        AlertDialog(
            onDismissRequest = { showNavyDialog = false },
            containerColor = CardBg,
            title = { Text("KFA-Rechner (Maßband / Navy)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = waistStr, onValueChange = { waistStr = it }, label = { Text("Bauchumfang (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = neckStr, onValueChange = { neckStr = it }, label = { Text("Halsumfang (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    if (!isMale) {
                        OutlinedTextField(value = hipStr, onValueChange = { hipStr = it }, label = { Text("Hüftumfang (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (computedKfa != null) "Berechneter KFA: ${"%.1f".format(computedKfa)} %" else "Bitte gültige Werte eingeben",
                            modifier = Modifier.padding(12.dp),
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = computedKfa != null,
                    onClick = {
                        computedKfa?.let {
                            currentKfa = it.roundToInt().toFloat()
                            prefs.edit().putFloat("current_kfa", currentKfa).apply()
                        }
                        showNavyDialog = false
                    }
                ) { Text("In Coach übernehmen") }
            },
            dismissButton = { TextButton(onClick = { showNavyDialog = false }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val sortedWeights = remember(weightLogs) { weightLogs.sortedBy { it.date }.takeLast(7) }
            val avgKcal = kcal7d.average().roundToInt()
            val avgProt = prot7d.average().roundToInt()
            val avgCarbs = carbs7d.average().roundToInt()
            val avgFat = fat7d.average().roundToInt()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("STATISTIKEN · LETZTE 7 TAGE", style = MaterialTheme.typography.labelMedium, color = MutedText)

                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Körpergewicht", style = MaterialTheme.typography.titleMedium)
                                Text("Letzte 7 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Text("${"%.1f".format(activeWeightKg)} kg >", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentGreen)
                        }
                        ApexLineChart(
                            values = sortedWeights.map { it.weightKg },
                            labels = sortedWeights.map { it.date.takeLast(5) },
                            lineColor = AccentGreen,
                            unitSuffix = "kg"
                        )
                    }
                }

                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Kalorien", style = MaterialTheme.typography.titleMedium)
                                Text("Letzte 7 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Text("Ø $avgKcal / ${profile.targetCalories} kcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentBlue, style = MaterialTheme.typography.labelMedium)
                        }
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, kcal7d, AccentBlue)
                    }
                }

                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Proteine", style = MaterialTheme.typography.titleMedium)
                                Text("Letzte 7 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Text("Ø ${avgProt}g / ${profile.targetProtein}g", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentAmber, style = MaterialTheme.typography.labelMedium)
                        }
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, prot7d, AccentAmber)
                    }
                }

                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Kohlenhydrate", style = MaterialTheme.typography.titleMedium)
                                Text("Letzte 7 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Text("Ø ${avgCarbs}g / ${profile.targetCarbs}g", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentGreen, style = MaterialTheme.typography.labelMedium)
                        }
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, carbs7d, AccentGreen)
                    }
                }

                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Fette", style = MaterialTheme.typography.titleMedium)
                                Text("Letzte 7 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Text("Ø ${avgFat}g / ${profile.targetFat}g", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentBlue, style = MaterialTheme.typography.labelMedium)
                        }
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, fat7d, AccentBlue)
                    }
                }
            }
        }

        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Ziel- & Leistungs-Coach", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { kfaPhotoLauncher.launch(null) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("KI-Foto-KFA", style = MaterialTheme.typography.labelSmall) }
                            OutlinedButton(
                                onClick = { showNavyDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("Maßband", style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        goalOptions.forEach { opt ->
                            val isSelected = selectedGoalId == opt.id
                            Surface(
                                onClick = {
                                    selectedGoalId = opt.id
                                    targetKfa = if (isMale) opt.defaultTargetKfaMale else opt.defaultTargetKfaFemale
                                    prefs.edit().putString("goal_id", opt.id).putFloat("target_kfa", targetKfa).apply()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) AccentGreen.copy(alpha = 0.16f) else SurfaceAlt,
                                border = BorderStroke(1.dp, if (isSelected) AccentGreen else CardBorder.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(opt.title, fontWeight = FontWeight.Bold, color = if (isSelected) AccentGreen else OnBgColor, style = MaterialTheme.typography.labelLarge)
                                        Text(opt.subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                    }
                                    if (isSelected) Text("AKTIV", style = MaterialTheme.typography.labelSmall, color = AccentGreen, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Aktueller KFA", fontWeight = FontWeight.SemiBold)
                            Text("${"%.0f".format(currentKfa)} %", fontWeight = FontWeight.Bold, color = AccentBlue)
                        }
                        Slider(
                            value = currentKfa,
                            onValueChange = {
                                currentKfa = it.roundToInt().toFloat()
                                prefs.edit().putFloat("current_kfa", currentKfa).apply()
                            },
                            valueRange = if (isMale) 8f..32f else 16f..40f
                        )
                        Text(kfaVisualGuide(currentKfa, isMale), style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dein Ziel-KFA", fontWeight = FontWeight.SemiBold)
                            Text("${"%.0f".format(targetKfa)} %", fontWeight = FontWeight.Bold, color = AccentGreen)
                        }
                        Slider(
                            value = targetKfa,
                            onValueChange = {
                                targetKfa = it.roundToInt().toFloat()
                                prefs.edit().putFloat("target_kfa", targetKfa).apply()
                            },
                            valueRange = if (isMale) 8f..22f else 16f..30f
                        )
                    }

                    McSlot(
                        containerColor = coachColor.copy(alpha = 0.14f),
                        borderColor = coachColor.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(coachAdvice.phaseLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = coachColor)
                            Text(coachAdvice.headline, fontWeight = FontWeight.Bold)
                            Text(coachAdvice.reason, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(color = CardBorder.copy(alpha = 0.35f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Aktuell: ${"%.1f".format(activeWeightKg)} kg", style = MaterialTheme.typography.labelSmall)
                                Text("Ziel: ~${"%.1f".format(coachAdvice.targetWeightKg)} kg", style = MaterialTheme.typography.labelSmall, color = AccentGreen, fontWeight = FontWeight.Bold)
                                Text("ca. ${coachAdvice.estimatedWeeks} Wo.", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                            }
                            McXpBar(progress = goalProgress, color = coachColor, height = 8.dp)
                            Text(coachAdvice.actionTip, style = MaterialTheme.typography.labelSmall, color = MutedText)
                        }
                    }

                    Button(
                        onClick = {
                            phase = coachAdvice.phaseCode
                            startWeightKg = activeWeightKg
                            prefs.edit()
                                .putString("goal_id", selectedGoalId)
                                .putFloat("current_kfa", currentKfa)
                                .putFloat("target_kfa", targetKfa)
                                .putFloat("start_weight_kg", activeWeightKg)
                                .apply()

                            val coachCalc = NutritionCalculator.calculate(
                                weightKg = activeWeightKg,
                                heightCm = heightStr.toIntOrNull() ?: profile.heightCm,
                                age = ageStr.toIntOrNull() ?: profile.age,
                                isMale = isMale,
                                activityMultiplier = activity,
                                goalPhase = coachAdvice.phaseCode,
                                performanceOffsetKcal = coachAdvice.performanceOffsetKcal
                            )
                            vm.updateProfileGoals(
                                profile.copy(
                                    weightKg = activeWeightKg,
                                    heightCm = heightStr.toIntOrNull() ?: profile.heightCm,
                                    age = ageStr.toIntOrNull() ?: profile.age,
                                    isMale = isMale,
                                    activityMultiplier = activity,
                                    goalPhase = coachAdvice.phaseCode,
                                    targetCalories = coachCalc.targetCalories,
                                    targetProtein = coachCalc.proteinGrams,
                                    targetCarbs = coachCalc.carbsGrams,
                                    targetFat = coachCalc.fatGrams
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Coach-Plan (${coachAdvice.phaseLabel}) aktivieren") }
                }
            }
        }

        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Wochen-Check-in", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = quickWeightInput,
                            onValueChange = { quickWeightInput = it },
                            label = { Text("Heutiges Gewicht (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val w = quickWeightInput.replace(",", ".").toFloatOrNull()
                            if (w != null && w > 30f) vm.logWeight(w)
                        }) { Text("Wiegen") }
                    }
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(checkIn.headline, fontWeight = FontWeight.Bold, color = AccentGreen)
                            Text(checkIn.explanation, style = MaterialTheme.typography.bodySmall)
                            checkIn.currentAvgWeight?.let {
                                Text("Aktueller 7-Tage-Schnitt: ${"%.2f".format(it)} kg", style = MaterialTheme.typography.labelSmall, color = MutedText)
                            }
                        }
                    }
                    if (checkIn.suggestedCalorieChange != 0) {
                        Button(onClick = { vm.applyCalorieDelta(checkIn.suggestedCalorieChange) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Empfehlung (${"%+d".format(checkIn.suggestedCalorieChange)} kcal) übernehmen")
                        }
                    }
                }
            }
        }

        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Körperdaten & Makro-Rechner", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = weightStr, onValueChange = { weightStr = it }, label = { Text("Gewicht (kg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = heightStr, onValueChange = { heightStr = it }, label = { Text("Größe (cm)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ageStr, onValueChange = { ageStr = it }, label = { Text("Alter") }, modifier = Modifier.weight(0.8f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isMale, onClick = { isMale = true }, label = { Text("Männlich") })
                        FilterChip(selected = !isMale, onClick = { isMale = false }, label = { Text("Weiblich") })
                    }

                    Text("Phase:", fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ADAPTIVE" to "Adaptiv", "LEAN_BULK" to "Bulk", "MAINTAIN" to "Erhalt", "CUT" to "Cut").forEach { (k, label) ->
                            FilterChip(selected = phase == k, onClick = { phase = k }, label = { Text(label, maxLines = 1) }, modifier = Modifier.weight(1f))
                        }
                    }

                    Text("Wie aktiv ist dein Alltag?", fontWeight = FontWeight.SemiBold)
                    val activityLevels = listOf(
                        Triple(1.20f, "Kaum Bewegung", "Fast nur sitzend, kein Sport, < 4.000 Schritte"),
                        Triple(1.38f, "Leicht aktiv", "Meist sitzend, 1–2× Sport oder ~5.000 Schritte"),
                        Triple(1.50f, "Normal + Gym", "Schule/Büro + 3× Krafttraining & ~7.000 Schritte"),
                        Triple(1.65f, "Sehr aktiv", "Viel auf den Beinen (10.000+ Schritte) + 3–5× Sport"),
                        Triple(1.85f, "Extrem aktiv", "Körperlich schwere Arbeit + intensives Training")
                    )
                    val selectedFactor = activityLevels.minByOrNull { abs(it.first - activity) }?.first

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activityLevels.forEach { (factor, title, desc) ->
                            val isSelected = factor == selectedFactor
                            Surface(
                                onClick = { activity = factor },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) AccentGreen.copy(alpha = 0.16f) else SurfaceAlt,
                                border = BorderStroke(1.dp, if (isSelected) AccentGreen else CardBorder.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = isSelected, onClick = { activity = factor })
                                    Column(Modifier.weight(1f)) {
                                        Text(title, fontWeight = FontWeight.Bold, color = if (isSelected) AccentGreen else OnBgColor)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = waterStr, onValueChange = { waterStr = it }, label = { Text("Wasser (ml)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = caffeineStr, onValueChange = { caffeineStr = it }, label = { Text("Koffein (mg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bedtimeHourStr, onValueChange = { bedtimeHourStr = it }, label = { Text("Schlaf (h)") }, modifier = Modifier.weight(0.8f))
                    }

                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Grundumsatz: ${calc.bmr} kcal • Gesamtumsatz: ${calc.tdee} kcal", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Errechnetes Tagesziel: ${calc.targetCalories} kcal | ${calc.proteinGrams}g P | ${calc.carbsGrams}g C | ${calc.fatGrams}g F",
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Button(
                        onClick = {
                            vm.updateProfileGoals(
                                profile.copy(
                                    weightKg = weightStr.replace(",", ".").toFloatOrNull() ?: profile.weightKg,
                                    heightCm = heightStr.toIntOrNull() ?: profile.heightCm,
                                    age = ageStr.toIntOrNull() ?: profile.age,
                                    isMale = isMale,
                                    activityMultiplier = activity,
                                    goalPhase = phase,
                                    targetCalories = calc.targetCalories,
                                    targetProtein = calc.proteinGrams,
                                    targetCarbs = calc.carbsGrams,
                                    targetFat = calc.fatGrams,
                                    waterGoalMl = waterStr.toIntOrNull() ?: profile.waterGoalMl,
                                    caffeineLimitMg = caffeineStr.toIntOrNull() ?: profile.caffeineLimitMg,
                                    bedtimeHour = (bedtimeHourStr.toIntOrNull() ?: profile.bedtimeHour).coerceIn(18, 23)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Berechnete Makros & Einstellungen übernehmen") }
                }
            }
        }
    }
}
