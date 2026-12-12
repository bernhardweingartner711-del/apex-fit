package com.apexfit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.HabitStreakEngine
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleManager
import com.apexfit.app.health.HealthSummary
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun TodayDashboardScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    todayFoodLogs: List<FoodLogEntity>,
    recentFoodLogs: List<FoodLogEntity>,
    todayWaterLogs: List<WaterLogEntity>,
    allSets: List<WorkoutSetEntity>,
    cardioLogs: List<CardioLogEntity>,
    weightLogs: List<WeightLogEntity>,
    dayExceptions: List<DayExceptionEntity>,
    healthSummary: HealthSummary,
    onConnectHealth: () -> Unit,
    onNavigateToTab: (Int) -> Unit
) {
    val today by vm.today.collectAsState()
    val todayWaterL = todayWaterLogs.sumOf { it.amountMl } / 1000f
    val latestWeight = weightLogs.firstOrNull()?.weightKg ?: healthSummary.latestWeightKg ?: profile.weightKg
    val stepGoal = 8000
    val stepsToday = healthSummary.todaySteps

    val streak = remember(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions) {
        HabitStreakEngine.calculateForgeStreak(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions)
    }
    val last30Cells = remember(allSets, cardioLogs, recentFoodLogs, dayExceptions) {
        HabitStreakEngine.buildLast30Days(allSets, cardioLogs, recentFoodLogs, dayExceptions)
    }
    val activeTrainingDays30 = remember(last30Cells) {
        last30Cells.count { it.hasStrength || it.hasCardio }
    }


    var showWeighDialog by remember { mutableStateOf(false) }
    var showExceptionDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    val scheduleCfg by WorkoutScheduleManager.scheduleState.collectAsState()
    val allTemplates by vm.workoutTemplates.collectAsState()

    if (showWeighDialog) {
        var wStr by remember { mutableStateOf("%.1f".format(latestWeight).replace(",", ".")) }
        AlertDialog(
            onDismissRequest = { showWeighDialog = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Gewicht eintragen") },
            text = {
                OutlinedTextField(
                    value = wStr,
                    onValueChange = { wStr = it },
                    label = { Text("Gewicht (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val w = wStr.replace(",", ".").toFloatOrNull()
                    if (w != null && w > 30f) {
                        vm.logWeight(w)
                        showWeighDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showWeighDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showExceptionDialog) {
        var exType by remember { mutableStateOf("SICK") }
        var daysStr by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExceptionDialog = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Krank / Urlaub eintragen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApexPillChip(label = "Krank", selected = exType == "SICK", onClick = { exType = "SICK" })
                        ApexPillChip(label = "Urlaub", selected = exType == "VACATION", onClick = { exType = "VACATION" })
                    }
                    OutlinedTextField(
                        value = daysStr,
                        onValueChange = { daysStr = it },
                        label = { Text("Anzahl Tage") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Notiz (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.setExceptionForDays(today, daysStr.toIntOrNull() ?: 1, exType, note)
                    showExceptionDialog = false
                }) { Text("Eintragen") }
            },
            dismissButton = { TextButton(onClick = { showExceptionDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showScheduleDialog) {
        TrainingScheduleDialog(
            activeSplitCode = profile.activeSplit,
            splitTemplates = allTemplates,
            onDismiss = { showScheduleDialog = false }
        )
    }

    val session by vm.training.active.collectAsState()
    val scheduled = allTemplates.filter { it.splitType == profile.activeSplit }
    val days = scheduled.map { it.dayCode to it.dayTitle }.distinct().sortedBy { it.first }
    val finished = allSets.filter { it.sessionId != session?.id }
    val done = finished.filter { it.date == today.toString() && it.splitType == profile.activeSplit }.map { it.dayCode }.toSet()
    val date = (0L..7L).map { today.plusDays(it) }.firstOrNull { d ->
        val day = WorkoutScheduleManager.assignedDayForWeekday(d.dayOfWeek.value,scheduleCfg,days)
        day != null && dayExceptions.none { it.date == d.toString() } && (d != today || day.first !in done)
    }
    val next = date?.let { WorkoutScheduleManager.assignedDayForWeekday(it.dayOfWeek.value,scheduleCfg,days) }
    val planned = scheduled.filter { it.dayCode == next?.first }
    val running = session
    val current = running?.let { s -> allSets.count { it.sessionId == s.id } } ?: 0
    val trend = weightLogs.distinctBy { it.date }.filter { it.date in today.minusDays(6).toString()..today.toString() }
    val avg = trend.map { it.weightKg }.average()
    val trained = (finished.map { it.date } + cardioLogs.map { it.date }).toSet()
    LazyColumn(contentPadding=PaddingValues(start=16.dp,end=16.dp,top=10.dp,bottom=28.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SectionTitle("Heute",shortDate(today)) }
                TextButton(onClick={ showScheduleDialog=true }) { Text("Wochenplan") }
            }
        }
        item { DayStrip(today,scheduleCfg.trainingDays,trained) { showScheduleDialog=true } }
        item {
            SessionBanner(
                when {
                    running != null -> "Training läuft"
                    date == today -> "Heute geplant"
                    done.isNotEmpty() -> "Erledigt · Nächste Einheit"
                    else -> "Nächste Einheit"
                },
                running?.title ?: next?.second ?: "Trainingsplan",
                when {
                    running != null -> "$current von ${running.rows().sumOf { it.targetSets }} Sätzen erledigt"
                    date != null -> (if (date==today) "" else shortDate(date).substringBefore(",") + "  ·  ") +
                        "${planned.size} Übungen  ·  ${planned.sumOf { it.targetSets }} Sätze"
                    else -> "Wähle deinen nächsten Trainingstag"
                },
                if(running != null) "Fortsetzen" else if(planned.isEmpty()) "Plan öffnen" else "Training starten"
            ) {
                if(running == null && planned.isNotEmpty()) vm.training.begin(planned)
                onNavigateToTab(1)
            }
        }
        item {
            Text("Ernährung",style=MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(9.dp))
            MacroPanel(profile,todayFoodLogs) { vm.resetNutritionDateToToday(); onNavigateToTab(3) }
        }
        item {
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                SmallStat(Modifier.weight(1f),"Schritte", if (healthSummary.hasPermissions) "%,d".format(stepsToday) else "–",
                    if (healthSummary.hasPermissions) "Ziel 8.000" else "Verbinden",stepsToday.toFloat()/stepGoal) {
                    if (healthSummary.hasPermissions || !healthSummary.isAvailable) vm.refreshHealthConnect(true) else onConnectHealth()
                }
                SmallStat(Modifier.weight(1f),"Wasser","%.2f l".format(todayWaterL),"+ 250 ml",todayWaterL*1000/profile.waterGoalMl.coerceAtLeast(1)) {
                    vm.addWater(250, today.toString())
                }
            }
        }
        item {
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                SmallStat(Modifier.weight(1f),"Gewicht","%.1f kg".format(latestWeight),
                    if (trend.isEmpty()) "Eintragen" else "7 Tage · Ø %.1f kg".format(avg),null) { showWeighDialog=true }
                SmallStat(Modifier.weight(1f),"Training","$activeTrainingDays30 Tage","Letzte 30 Tage",null) { onNavigateToTab(4) }
            }
        }
        item {
            val left = profile.targetProtein - todayFoodLogs.sumOf { it.protein.toDouble() }.roundToInt()
            McCard {
                Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Kicker("Tagesfokus",AccentGreen)
                    Text(when {
                        dayExceptions.any { it.date == today.toString() } -> "Heute hast du eine Pause eingetragen."
                        running != null -> "Dein Training ist gespeichert. Du kannst direkt weitermachen."
                        done.isNotEmpty() -> "Heute schon ${finished.count { it.date == today.toString() }} Sätze geschafft. Schau dir deinen Fortschritt an."
                        left > 0 && todayFoodLogs.isNotEmpty() -> "Noch $left g Protein bis zu deinem Tagesziel."
                        else -> "Diese Woche stehen ${scheduleCfg.trainingDays.size} Trainingstage im Kalender."
                    })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Text("${streak.streakDays} Tage aktiv",Modifier.weight(1f),color=MutedText)
                TextButton(onClick={showExceptionDialog=true}) { Text("Krank / Urlaub") }
            }
        }
    }
}

@Composable
fun BodyMeasurements(vm:ApexViewModel,healthSummary:HealthSummary,onConnectHealth:()->Unit) {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Fitdays & Health Connect", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text(
                                healthSummary.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (healthSummary.hasPermissions) {
                                TextButton(
                                    onClick = { vm.healthManager.openHealthConnectSettings() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text("Rechte", style = MaterialTheme.typography.labelLarge, color = MutedText)
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (!healthSummary.hasPermissions && healthSummary.isAvailable) onConnectHealth()
                                    else vm.refreshHealthConnect(showFeedbackBanner = true)
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (healthSummary.hasPermissions) "Sync" else "Verbinden", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Waage (Fitdays)", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                Text(
                                    healthSummary.latestWeightKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Körperfett", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                Text(
                                    healthSummary.bodyFatPercent?.let { "${"%.1f".format(it)} %" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Magermasse", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                Text(
                                    healthSummary.leanBodyMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Knochen / BMI", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                val boneStr = healthSummary.boneMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–"
                                val bmiStr = healthSummary.bmi?.let { " · ${"%.1f".format(it)}" }.orEmpty()
                                Text(
                                    "$boneStr$bmiStr",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Grundumsatz", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                Text(
                                    healthSummary.basalMetabolicRateKcal?.let { "${it.toDouble().roundToInt()} kcal" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Körperwasser / Aktiv", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                val waterBodyStr = healthSummary.bodyWaterMassKg?.let { "${"%.1f".format(it)} kg" }
                                Text(
                                    waterBodyStr ?: "${healthSummary.activeCaloriesKcal} kcal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnBgColor
                                )
                            }
                        }
                    }

                    if (healthSummary.lastSleepHours != null || healthSummary.latestHeartRateBpm != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Schlaf", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                    Text(
                                        healthSummary.lastSleepHours?.let { "${"%.1f".format(it)} Std." } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnBgColor
                                    )
                                }
                            }
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Letzter Puls", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                    Text(
                                        healthSummary.latestHeartRateBpm?.let { "$it bpm" } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnBgColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
}
