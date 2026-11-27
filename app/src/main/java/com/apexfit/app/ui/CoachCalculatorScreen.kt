package com.apexfit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.data.WeightLogEntity
import com.apexfit.app.domain.AdaptiveCheckInEngine
import com.apexfit.app.domain.NutritionCalculator

@Composable
fun CoachCalculatorScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    weightLogs: List<WeightLogEntity>
) {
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

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Adaptiver Wochen-Check-in (Auto-Kalorien)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Adaptiver Wochen-Check-in (Auto-Kalorien)", fontWeight = FontWeight.Bold, color = AccentBlue)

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

        // 2. Nährwert-, Kalorien- & Schlafenszeit-Rechner
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nährwert- & Kalorienrechner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = weightStr, onValueChange = { weightStr = it }, label = { Text("Gewicht (kg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = heightStr, onValueChange = { heightStr = it }, label = { Text("Größe (cm)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ageStr, onValueChange = { ageStr = it }, label = { Text("Alter") }, modifier = Modifier.weight(0.8f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isMale, onClick = { isMale = true }, label = { Text("Männlich") })
                        FilterChip(selected = !isMale, onClick = { isMale = false }, label = { Text("Weiblich") })
                    }

                    Text("Zielphase:", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LEAN_BULK" to "Lean Bulk", "MAINTAIN" to "Erhalt", "CUT" to "Cut").forEach { (k, label) ->
                            FilterChip(selected = phase == k, onClick = { phase = k }, label = { Text(label) })
                        }
                    }

                    Text("Aktivitätsfaktor: ${"%.2f".format(activity)}")
                    Slider(value = activity, onValueChange = { activity = it }, valueRange = 1.2f..1.9f)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = waterStr, onValueChange = { waterStr = it }, label = { Text("Wasser (ml)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = caffeineStr, onValueChange = { caffeineStr = it }, label = { Text("Koffein (mg)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bedtimeHourStr, onValueChange = { bedtimeHourStr = it }, label = { Text("Schlaf (h)") }, modifier = Modifier.weight(0.8f))
                    }

                    Surface(color = SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("BMR: ${calc.bmr} kcal • Gesamtumsatz (TDEE): ${calc.tdee} kcal", style = MaterialTheme.typography.bodySmall)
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
                    ) { Text("Berechnete Ziele übernehmen") }
                }
            }
        }
    }
}
