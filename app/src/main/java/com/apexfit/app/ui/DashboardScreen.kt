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
    val today = remember { LocalDate.now() }
    val monday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val weekDays = remember(monday) { (0..6).map { monday.plusDays(it.toLong()) } }
    val dayShorts = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

    val todayKcal = todayFoodLogs.sumOf { it.calories }
    val todayWaterL = todayWaterLogs.sumOf { it.amountMl } / 1000f
    val latestWeight = healthSummary.latestWeightKg ?: weightLogs.firstOrNull()?.weightKg ?: profile.weightKg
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
    val weightDates30 = remember(weightLogs) { weightLogs.map { it.date }.toSet() }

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

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(7.dp).background(AccentGreen, RoundedCornerShape(99.dp)))
                    Text(
                        "${streak.tierName} · ${streak.streakDays} Tage",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnBgColor
                    )
                }
                Surface(
                    onClick = { showExceptionDialog = true },
                    shape = RoundedCornerShape(99.dp),
                    color = SurfaceAlt
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = MutedText, modifier = Modifier.size(13.dp))
                        Text("Krank / Urlaub", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                }
            }
        }

        item {
            McCard {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weekDays.forEachIndexed { idx, d ->
                        val isToday = d == today
                        val isTrainingDay = d.dayOfWeek.value in scheduleCfg.trainingDays
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                dayShorts[idx],
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) AccentGreen else MutedText
                            )
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isToday) AccentGreen else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    d.dayOfMonth.toString(),
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isToday) DarkBg else OnBgColor,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (isTrainingDay) AccentGreen else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }

        item {
            val splitDays = allTemplates
                .filter { it.splitType == profile.activeSplit }
                .map { it.dayCode to it.dayTitle }
                .distinct()
                .sortedBy { it.first }
            val nextTraining = WorkoutScheduleManager.nextScheduledTraining(today, scheduleCfg, splitDays)
            val splitInfo = SplitPresetCatalog.findByCode(profile.activeSplit)

            McCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToTab(1) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (nextTraining?.third == true) "HEUTE GEPLANT" else "NÄCHSTES TRAINING",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (nextTraining?.third == true) AccentGreen else MutedText
                        )
                        Text(
                            nextTraining?.second?.second ?: splitInfo.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = OnBgColor
                        )
                        Text(
                            if (nextTraining != null && !nextTraining.third) {
                                "${WorkoutScheduleManager.dayFullName(nextTraining.first.dayOfWeek.value)} • ${scheduleCfg.daysSummary()}"
                            } else {
                                "${scheduleCfg.daysSummary()}${if (scheduleCfg.eveningReminderEnabled) " • Vorabend ${scheduleCfg.formattedTime()}" else ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                    FilledTonalButton(
                        onClick = { showScheduleDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Tage", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Text("ÜBERSICHT", style = MaterialTheme.typography.labelSmall, color = MutedText)
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { onNavigateToTab(1) }
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Schritte", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            McXpBar(
                                progress = stepsToday.toFloat() / stepGoal.toFloat(),
                                color = AccentGreen,
                                height = 6.dp
                            )
                            Text(
                                if (healthSummary.distanceKm > 0.05f) "${"%.1f".format(healthSummary.distanceKm)} km · Ziel 8.000" else "Ziel 8.000",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }

                        Text(
                            "$stepsToday",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = OnBgColor
                        )
                    }
                }

                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { onNavigateToTab(3) }
                ) {
                    val kcalProgress = (todayKcal.toFloat() / profile.targetCalories.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ringTrack = SurfaceAlt
                    val ringFill = if (todayKcal > profile.targetCalories * 1.05f) AccentRed else AccentGreen

                    Column(
                        Modifier.fillMaxSize().padding(15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Kalorien", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }

                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 6.5.dp.toPx()
                                    val inset = strokeW / 2f + 2.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                    drawArc(
                                        color = ringTrack,
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                    if (kcalProgress > 0f) {
                                        drawArc(
                                            color = ringFill,
                                            startAngle = 140f,
                                            sweepAngle = 260f * kcalProgress,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("$todayKcal", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = OnBgColor)
                                    Text("/ ${profile.targetCalories}", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                }
                            }
                        }

                        Text(
                            "Wasser ${"%.1f".format(todayWaterL)} L",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { showWeighDialog = true }
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Gewicht", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("+ Log", style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (rowIdx in 0..2) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    for (colIdx in 0..9) {
                                        val idx = rowIdx * 10 + colIdx
                                        val cell = last30Cells.getOrNull(idx)
                                        val hasW = cell != null && cell.date.toString() in weightDates30
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(2.5.dp))
                                                .background(if (hasW) AccentBlue else SurfaceAlt)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            "${"%.1f".format(latestWeight)} kg",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = OnBgColor
                        )
                    }
                }

                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { onNavigateToTab(1) }
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(15.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Workouts", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (rowIdx in 0..2) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    for (colIdx in 0..9) {
                                        val idx = rowIdx * 10 + colIdx
                                        val cell = last30Cells.getOrNull(idx)
                                        val active = cell != null && (cell.hasStrength || cell.hasCardio)
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(2.5.dp))
                                                .background(if (active) AccentGreen else SurfaceAlt)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            "$activeTrainingDays30 / 30d",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = OnBgColor
                        )
                    }
                }
            }
        }

        // Fitdays & Health Connect Karte (alle Körper-, Aktivitäts-, Wasser-, Herz- & Schlafdaten)
        item {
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
    }
}
