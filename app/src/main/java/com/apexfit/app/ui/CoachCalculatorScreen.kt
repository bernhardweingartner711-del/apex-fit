package com.apexfit.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.data.WeightLogEntity
import com.apexfit.app.domain.AdaptiveCheckInEngine
import com.apexfit.app.domain.NutritionCalculator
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
    val color: Color,
    val headline: String,
    val reason: String,
    val targetWeightKg: Float,
    val estimatedWeeks: Int,
    val actionTip: String
)

private fun evaluateGoalCoach(
    goalId: String,
    currentWeightKg: Float,
    currentKfa: Float,
    targetKfa: Float,
    isMale: Boolean
): CoachRecommendation {
    val leanMassKg = currentWeightKg * (1f - (currentKfa / 100f))
    val safeTargetKfa = targetKfa.coerceIn(if (isMale) 8f else 16f, 35f)
    val targetWeightForKfa = (leanMassKg / (1f - (safeTargetKfa / 100f))).coerceIn(40f, 160f)
    val kfaDiff = currentKfa - safeTargetKfa
    val bulkUpperLimit = if (isMale) 17f else 26f

    return when {
        goalId == "RECOMP" -> {
            CoachRecommendation(
                phaseCode = "MAINTAIN",
                phaseLabel = "HALTEN / RECOMP",
                color = AccentBlue,
                headline = "Empfehlung: Kalorien halten & stärker werden",
                reason = "Bei deinem Fokus auf Körperkomposition hältst du dein Gewicht stabil (~${"%.1f".format(currentWeightKg)} kg), hältst Protein hoch und baust über Kraftprogression Muskeln auf, während der KFA langsam Richtung ${"%.0f".format(safeTargetKfa)}% sinkt.",
                targetWeightKg = currentWeightKg,
                estimatedWeeks = 8,
                actionTip = "Fokus: Erhaltungskalorien, ≥ 2,1 g Protein/kg und klare Steigerung im Training."
            )
        }
        kfaDiff > 1.2f || (goalId != "BULK" && currentKfa > bulkUpperLimit) -> {
            val kgToLose = (currentWeightKg - targetWeightForKfa).coerceAtLeast(1.0f)
            val weeks = (kgToLose / 0.45f).roundToInt().coerceAtLeast(2)
            CoachRecommendation(
                phaseCode = "CUT",
                phaseLabel = "CUT (FETTABBAU)",
                color = AccentAmber,
                headline = "Empfehlung: Cutten bis ca. ${"%.0f".format(safeTargetKfa)}% KFA",
                reason = "Dein aktueller KFA (${"%.0f".format(currentKfa)}%) liegt über deinem Ziel (${"%.0f".format(safeTargetKfa)}%). Ein kontrollierter Cut (-450 kcal/Tag) bringt dich in ca. $weeks Wochen auf rund ${"%.1f".format(targetWeightForKfa)} kg – danach hast du die ideale Ausgangslage für sauberen Aufbau.",
                targetWeightKg = targetWeightForKfa,
                estimatedWeeks = weeks,
                actionTip = "Fokus: 2,4 g Protein/kg für Muskelerhalt, Trainingsgewichte schwer halten."
            )
        }
        goalId == "BULK" && currentKfa > bulkUpperLimit -> {
            val miniCutTargetKfa = if (isMale) 14f else 23f
            val miniCutWeight = (leanMassKg / (1f - (miniCutTargetKfa / 100f)))
            val weeks = ((currentWeightKg - miniCutWeight).coerceAtLeast(1.5f) / 0.5f).roundToInt().coerceAtLeast(3)
            CoachRecommendation(
                phaseCode = "CUT",
                phaseLabel = "MINI-CUT VOR DEM BULK",
                color = AccentAmber,
                headline = "Erst Mini-Cut auf ~${"%.0f".format(miniCutTargetKfa)}% KFA, dann bulken",
                reason = "Für Muskelaufbau bist du aktuell mit ${"%.0f".format(currentKfa)}% KFA schon über dem optimalen Startbereich (≤ ${"%.0f".format(bulkUpperLimit)}%). Ein kurzer Mini-Cut von ca. $weeks Wochen schafft Puffer für einen langen, sauberen Lean Bulk.",
                targetWeightKg = miniCutWeight,
                estimatedWeeks = weeks,
                actionTip = "Danach bei ~${"%.0f".format(miniCutTargetKfa)}% KFA direkt in den Lean Bulk (+250 kcal) wechseln."
            )
        }
        goalId == "BULK" || kfaDiff < -1.0f -> {
            val bulkTargetWeight = currentWeightKg + 3.0f
            val weeks = 12
            CoachRecommendation(
                phaseCode = "LEAN_BULK",
                phaseLabel = "LEAN BULK (AUFBAU)",
                color = AccentGreen,
                headline = "Empfehlung: Sauberer Lean Bulk (+250 kcal)",
                reason = "Mit ${"%.0f".format(currentKfa)}% KFA hast du genügend Spielraum für gezielten Muskelaufbau ohne unnötig viel Fett anzusetzen. Zieltempo: +0,2 bis +0,3 kg pro Woche.",
                targetWeightKg = bulkTargetWeight,
                estimatedWeeks = weeks,
                actionTip = "Fokus: +250 kcal Überschuss, 2,1 g Protein/kg, bei ~${"%.0f".format(bulkUpperLimit)}% KFA wieder checken."
            )
        }
        else -> {
            CoachRecommendation(
                phaseCode = "MAINTAIN",
                phaseLabel = "ERHALT (FORM HALTEN)",
                color = AccentBlue,
                headline = "Empfehlung: Form & Gewicht halten",
                reason = "Dein aktueller KFA (${"%.0f".format(currentKfa)}%) liegt bereits genau in deinem Zielbereich (${"%.0f".format(safeTargetKfa)}%). Halte deine Kalorien auf Erhalt und pushe deine Leistung im Gym.",
                targetWeightKg = currentWeightKg,
                estimatedWeeks = 6,
                actionTip = "Fokus: Erhaltungskalorien, Gewicht im 7-Tage-Schnitt stabil halten."
            )
        }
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
    weightLogs: List<WeightLogEntity>
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apex_coach_prefs", Context.MODE_PRIVATE) }

    val goalOptions = remember {
        listOf(
            CoachGoalOption("SHRED", "Sixpack / Definiert", "Maximal sichtbare Definition", 11f, 19f),
            CoachGoalOption("ATHLETIC", "Athletisch & schlank", "Sportliche Form fürs ganze Jahr", 13f, 21f),
            CoachGoalOption("BULK", "Muskelaufbau", "Kraft & Masse sauber aufbauen", 15f, 23f),
            CoachGoalOption("RECOMP", "Halten & Recomp", "Gewicht stabil, Form verbessern", 14f, 22f)
        )
    }

    var selectedGoalId by remember { mutableStateOf(prefs.getString("goal_id", "ATHLETIC") ?: "ATHLETIC") }
    var currentKfa by remember { mutableFloatStateOf(prefs.getFloat("current_kfa", if (profile.isMale) 16f else 24f)) }
    var targetKfa by remember { mutableFloatStateOf(prefs.getFloat("target_kfa", if (profile.isMale) 13f else 21f)) }
    var startWeightKg by remember { mutableFloatStateOf(prefs.getFloat("start_weight_kg", profile.weightKg)) }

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

    val coachAdvice = remember(selectedGoalId, activeWeightKg, currentKfa, targetKfa, isMale) {
        evaluateGoalCoach(selectedGoalId, activeWeightKg, currentKfa, targetKfa, isMale)
    }

    val calc = remember(weightStr, heightStr, ageStr, isMale, activity, phase) {
        NutritionCalculator.calculate(
            weightKg = weightStr.replace(",", ".").toFloatOrNull() ?: 80f,
            heightCm = heightStr.toIntOrNull() ?: 180,
            age = ageStr.toIntOrNull() ?: 19,
            isMale = isMale,
            activityMultiplier = activity,
            goalPhase = phase
        )
    }

    val checkIn = remember(weightLogs, profile) {
        AdaptiveCheckInEngine.evaluate(weightLogs, profile)
    }

    val goalProgress = remember(startWeightKg, activeWeightKg, coachAdvice.targetWeightKg) {
        val totalDistance = abs(coachAdvice.targetWeightKg - startWeightKg)
        if (totalDistance < 0.3f) {
            1f
        } else {
            val done = if (coachAdvice.targetWeightKg < startWeightKg) {
                startWeightKg - activeWeightKg
            } else {
                activeWeightKg - startWeightKg
            }
            (done / totalDistance).coerceIn(0f, 1f)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Ziel- & KFA-Coach (sagt dir ob Cut, Bulk oder Halten)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Ziel- & KFA-Coach", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AccentGreen)
                    Text(
                        "Wähle dein Ziel und deinen geschätzten KFA – der Coach sagt dir, ob du cutten, bulken oder halten sollst.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )

                    // Ziel-Auswahl (2x2 Grid als Karten)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        goalOptions.chunked(2).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { opt ->
                                    val isSelected = selectedGoalId == opt.id
                                    Surface(
                                        onClick = {
                                            selectedGoalId = opt.id
                                            targetKfa = if (isMale) opt.defaultTargetKfaMale else opt.defaultTargetKfaFemale
                                            prefs.edit()
                                                .putString("goal_id", opt.id)
                                                .putFloat("target_kfa", targetKfa)
                                                .apply()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) AccentGreen.copy(alpha = 0.22f) else SurfaceAlt,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.padding(10.dp)) {
                                            Text(
                                                opt.title,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) AccentGreen else Color.White,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                opt.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.LightGray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Aktueller KFA Slider + Orientierungshilfe
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Aktueller KFA (geschätzt)", fontWeight = FontWeight.SemiBold)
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
                        Text(
                            kfaVisualGuide(currentKfa, isMale),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }

                    // Ziel-KFA Slider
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

                    // Coach-Entscheidung & Ziel-Roadmap
                    Surface(
                        color = coachAdvice.color.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                coachAdvice.phaseLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = coachAdvice.color
                            )
                            Text(coachAdvice.headline, fontWeight = FontWeight.Bold)
                            Text(coachAdvice.reason, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Aktuell: ${"%.1f".format(activeWeightKg)} kg", style = MaterialTheme.typography.labelSmall)
                                Text("Ziel: ~${"%.1f".format(coachAdvice.targetWeightKg)} kg", style = MaterialTheme.typography.labelSmall, color = AccentGreen, fontWeight = FontWeight.Bold)
                                Text("ca. ${coachAdvice.estimatedWeeks} Wo.", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                            }
                            LinearProgressIndicator(
                                progress = { goalProgress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                                color = coachAdvice.color
                            )
                            Text(coachAdvice.actionTip, style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                        }
                    }

                    // 1-Klick Übernahme der Coach-Empfehlung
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
                                goalPhase = coachAdvice.phaseCode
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
                    ) {
                        Text("Coach-Plan (${coachAdvice.phaseLabel}) aktivieren")
                    }
                }
            }
        }

        // 2. Adaptiver Wochen-Check-in (Auto-Kalorien)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Wochen-Check-in (Auto-Kalorien)", fontWeight = FontWeight.Bold, color = AccentBlue)

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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

                    Surface(color = SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(checkIn.headline, fontWeight = FontWeight.Bold, color = AccentGreen)
                            Text(checkIn.explanation, style = MaterialTheme.typography.bodySmall)
                            checkIn.currentAvgWeight?.let {
                                Text("Aktueller 7-Tage-Schnitt: ${"%.2f".format(it)} kg", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                            }
                        }
                    }

                    if (checkIn.suggestedCalorieChange != 0) {
                        Button(
                            onClick = { vm.applyCalorieDelta(checkIn.suggestedCalorieChange) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Empfehlung (${"%+d".format(checkIn.suggestedCalorieChange)} kcal) jetzt übernehmen")
                        }
                    }
                }
            }
        }

        // 3. Körperdaten, Alltags-Aktivität & Kalorienrechner
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Körperdaten & Kalorienrechner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = weightStr, onValueChange = { weightStr = it }, label = { Text("Gewicht (kg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = heightStr, onValueChange = { heightStr = it }, label = { Text("Größe (cm)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ageStr, onValueChange = { ageStr = it }, label = { Text("Alter") }, modifier = Modifier.weight(0.8f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isMale, onClick = { isMale = true }, label = { Text("Männlich") })
                        FilterChip(selected = !isMale, onClick = { isMale = false }, label = { Text("Weiblich") })
                    }

                    Text("Aktive Phase (manuell änderbar):", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LEAN_BULK" to "Lean Bulk", "MAINTAIN" to "Erhalt", "CUT" to "Cut").forEach { (k, label) ->
                            FilterChip(selected = phase == k, onClick = { phase = k }, label = { Text(label) })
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
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) AccentGreen.copy(alpha = 0.22f) else SurfaceAlt,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { activity = factor }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            title,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) AccentGreen else Color.White
                                        )
                                        Text(
                                            desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.LightGray
                                        )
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

                    Surface(color = SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Grundumsatz: ${calc.bmr} kcal • Gesamtumsatz: ${calc.tdee} kcal", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Ziel: ${calc.targetCalories} kcal | ${calc.proteinGrams}g P | ${calc.carbsGrams}g C | ${calc.fatGrams}g F",
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen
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
                    ) { Text("Einstellungen übernehmen") }
                }
            }
        }
    }
}
