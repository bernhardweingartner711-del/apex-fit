package com.apexfit.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.apexfit.app.health.HealthSummary
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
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
    val today = LocalDate.now()
    val todayStr = today.toString()
    var selectedCalendarDay by remember { mutableStateOf(today) }

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekDays = remember(monday) { (0..6).map { monday.plusDays(it.toLong()) } }
    val dayNamesDe = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

    val totalKcalToday = todayFoodLogs.sumOf { it.calories }
    val totalWaterMl = todayWaterLogs.sumOf { it.amountMl }

    val streak = remember(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions) {
        HabitStreakEngine.calculateForgeStreak(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions)
    }
    val last30Cells = remember(allSets, cardioLogs, recentFoodLogs, dayExceptions) {
        HabitStreakEngine.buildLast30Days(allSets, cardioLogs, recentFoodLogs, dayExceptions)
    }

    val activeTrainingDays30 = last30Cells.count { it.hasStrength || it.hasCardio }
    val latestWeight = healthSummary.latestWeightKg ?: weightLogs.firstOrNull()?.weightKg ?: profile.weightKg
    val todayException = dayExceptions.firstOrNull { it.date == todayStr }

    var showExceptionDialog by remember { mutableStateOf(false) }
    var showQuickWeighDialog by remember { mutableStateOf(false) }

    if (showExceptionDialog) {
        var exType by remember { mutableStateOf("SICK") }
        var exDays by remember { mutableStateOf("1") }
        var exNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showExceptionDialog = false },
            containerColor = CardBg,
            title = { Text("Ausnahme eintragen (Streak-Schutz)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Markiere Tage als Krankheit oder Urlaub – deine Serie bleibt geschützt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = exType == "SICK",
                            onClick = { exType = "SICK" },
                            label = { Text("Krank") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = exType == "VACATION",
                            onClick = { exType = "VACATION" },
                            label = { Text("Urlaub") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = exDays,
                        onValueChange = { exDays = it },
                        label = { Text("Dauer ab heute (Tage)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = exNote,
                        onValueChange = { exNote = it },
                        label = { Text("Notiz (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val d = exDays.toIntOrNull() ?: 1
                    vm.setExceptionForDays(today, d, exType, exNote)
                    showExceptionDialog = false
                }) { Text("Schutz aktivieren") }
            },
            dismissButton = { TextButton(onClick = { showExceptionDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showQuickWeighDialog) {
        var wInput by remember { mutableStateOf(latestWeight.toString()) }
        AlertDialog(
            onDismissRequest = { showQuickWeighDialog = false },
            containerColor = CardBg,
            title = { Text("Schnell-Wiegen") },
            text = {
                OutlinedTextField(
                    value = wInput,
                    onValueChange = { wInput = it },
                    label = { Text("Heutiges Gewicht (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val w = wInput.replace(",", ".").toFloatOrNull()
                    if (w != null && w > 30f) {
                        vm.logWeight(w)
                        showQuickWeighDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showQuickWeighDialog = false }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. MCI-Stil Wochenleiste (Mo..So mit aktivem Tag-Badge + Punkt darunter)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${streak.tierName} • ${streak.streakDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentGreen
                    )
                    TextButton(
                        onClick = { showExceptionDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp), tint = AccentBlue)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (todayException != null) "Ausnahme aktiv" else "Krank / Urlaub",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentBlue
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    weekDays.forEachIndexed { idx, d ->
                        val isSelected = d == selectedCalendarDay
                        val hasActivity = last30Cells.any { it.date == d && (it.hasStrength || it.hasCardio || it.hasNutrition || it.exceptionType != null) }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedCalendarDay = d }
                        ) {
                            Text(dayNamesDe[idx], style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(
                                        color = if (isSelected) OnBgColor else Color.Transparent,
                                        shape = RoundedCornerShape(9.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d.dayOfMonth.toString(),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) DarkBg else OnBgColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(
                                        color = if (hasActivity) AccentGreen else Color.Transparent,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 2. GEWOHNHEITEN 2x2 GRID (Schritte, Kalorien mit Ring-Bogen, Weigh-In 30d Dots, Trainings 30d Dots)
        item {
            Text("GEWOHNHEITEN", style = MaterialTheme.typography.labelMedium, color = MutedText)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Schritte
                    McCard(
                        modifier = Modifier.weight(1f).clickable { onNavigateToTab(2) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Text("Schritte", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                Text("Heute", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Spacer(Modifier.height(4.dp))
                            McXpBar(
                                progress = healthSummary.todaySteps / 8000f,
                                color = AccentBlue,
                                height = 6.dp
                            )
                            Text(
                                "8.000 Ziel",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText,
                                modifier = Modifier.align(Alignment.End)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (healthSummary.hasPermissions) "${healthSummary.todaySteps} Schritte" else "Sync nötig",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(">", color = MutedText)
                            }
                        }
                    }

                    // Kalorien mit MCI-Ringbogen
                    McCard(
                        modifier = Modifier.weight(1f).clickable { onNavigateToTab(3) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Text("Kalorien", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                Text("Heute", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Box(modifier = Modifier.size(86.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                                val ratio = (totalKcalToday.toFloat() / profile.targetCalories.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val sw = 8.dp.toPx()
                                    val ins = sw / 2f + 2.dp.toPx()
                                    val arcS = Size(size.width - ins * 2, size.height - ins * 2)
                                    drawArc(
                                        color = SurfaceAlt,
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        topLeft = Offset(ins, ins),
                                        size = arcS,
                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                    )
                                    if (ratio > 0f) {
                                        drawArc(
                                            color = AccentGreen,
                                            startAngle = 140f,
                                            sweepAngle = 260f * ratio,
                                            useCenter = false,
                                            topLeft = Offset(ins, ins),
                                            size = arcS,
                                            style = Stroke(width = sw, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$totalKcalToday",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OnBgColor
                                    )
                                    Text(
                                        "/ ${profile.targetCalories}",
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedText
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Wasser: ${"%.1f".format(totalWaterMl / 1000f)}L", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                                Text(">", color = MutedText)
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Weigh-In 30 Tage Punkte-Matrix
                    McCard(
                        modifier = Modifier.weight(1f).clickable { showQuickWeighDialog = true }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Text("Weigh-In", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                Text("Letzte 30 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            val weightDates = weightLogs.map { it.date }.toSet()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                last30Cells.chunked(10).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        row.forEach { c ->
                                            val hit = c.date.toString() in weightDates
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(
                                                        if (hit) AccentGreen else SurfaceAlt,
                                                        RoundedCornerShape(2.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            McXpBar(progress = (weightLogs.size.coerceAtMost(7) / 7f), color = AccentGreen, height = 4.dp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${"%.1f".format(latestWeight)} kg",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentGreen
                                )
                                Text("+ Wiegen", style = MaterialTheme.typography.labelSmall, color = MutedText)
                            }
                        }
                    }

                    // Trainings 30 Tage Punkte-Matrix
                    McCard(
                        modifier = Modifier.weight(1f).clickable { onNavigateToTab(1) }
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column {
                                Text("Trainings", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                Text("Letzte 30 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                last30Cells.chunked(10).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        row.forEach { c ->
                                            val hit = c.hasStrength || c.hasCardio
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(
                                                        if (hit) AccentBlue else SurfaceAlt,
                                                        RoundedCornerShape(2.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            McXpBar(progress = (activeTrainingDays30 / 12f), color = AccentBlue, height = 4.dp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "$activeTrainingDays30 Tage aktiv",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentBlue
                                )
                                Text(">", color = MutedText)
                            }
                        }
                    }
                }
            }
        }

        // 3. FITDAYS VIA HEALTH CONNECT
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Fitdays via Health Connect", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                            Text(healthSummary.statusMessage, style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        if (!healthSummary.hasPermissions) {
                            Button(onClick = onConnectHealth) { Text("Verbinden") }
                        } else {
                            OutlinedButton(onClick = { vm.refreshHealthConnect() }) { Text("Sync") }
                        }
                    }

                    if (healthSummary.hasPermissions) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("KÖRPERFETT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    Text(
                                        healthSummary.bodyFatPercent?.let { "${"%.1f".format(it)} %" } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AccentGreen
                                    )
                                }
                            }
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("MAGERMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    Text(
                                        healthSummary.leanBodyMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AccentBlue
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("KNOCHENMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    Text(
                                        healthSummary.boneMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AccentAmber
                                    )
                                }
                            }
                            McSlot(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("GRUNDUMSATZ", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    Text(
                                        healthSummary.basalMetabolicRateKcal?.let { "$it kcal" } ?: "–",
                                        style = MaterialTheme.typography.titleSmall,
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
