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
                        FilterChip(selected = exType == "SICK", onClick = { exType = "SICK" }, label = { Text("Krank") })
                        FilterChip(selected = exType == "VACATION", onClick = { exType = "VACATION" }, label = { Text("Urlaub") })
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

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Streak & Ausnahme Header
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${streak.tierName} • ${streak.streakDays}d",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentBlue
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { showExceptionDialog = true }
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                    Text("Krank / Urlaub", style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                }
            }
        }

        // Wochenleiste (Mo - So)
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weekDays.forEachIndexed { idx, d ->
                    val isToday = d == today
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(dayShorts[idx], style = MaterialTheme.typography.labelSmall, color = MutedText)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isToday) OnBgColor else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                d.dayOfMonth.toString(),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) DarkBg else OnBgColor,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("GEWOHNHEITEN", style = MaterialTheme.typography.labelMedium, color = MutedText)
        }

        // Zeile 1: Schritte & Kalorien — exakt gleich große Quadrate (aspectRatio(1f))
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Schritte-Quadrat
                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { onNavigateToTab(1) }
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Schritte", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("Heute", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            McXpBar(
                                progress = stepsToday.toFloat() / stepGoal.toFloat(),
                                color = AccentGreen,
                                height = 7.dp
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Text("8.000 Ziel", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MutedText)
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "$stepsToday Schritte",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = OnBgColor
                            )
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Kalorien-Quadrat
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
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Kalorien", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("Heute", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 7.dp.toPx()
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
                                    Text("$todayKcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = OnBgColor)
                                    Text("/ ${profile.targetCalories}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MutedText)
                                }
                            }
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Wasser: ${"%.1f".format(todayWaterL)}L",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentAmber
                            )
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Zeile 2: Weigh-In & Trainings — ebenfalls exakt gleich große Quadrate (aspectRatio(1f))
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Weigh-In Quadrat
                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { showWeighDialog = true }
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Weigh-In", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("Letzte 30 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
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
                                                .size(9.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (hasW) AccentBlue else SurfaceAlt)
                                        )
                                    }
                                }
                            }
                            McXpBar(progress = (weightDates30.size / 30f).coerceIn(0.08f, 1f), color = AccentBlue, height = 4.dp)
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${"%.1f".format(latestWeight)} kg",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = AccentBlue
                            )
                            Text("+ Wiegen", style = MaterialTheme.typography.labelSmall, color = MutedText)
                        }
                    }
                }

                // Trainings Quadrat
                McCard(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clickable { onNavigateToTab(1) }
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Trainings", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("Letzte 30 Tage", style = MaterialTheme.typography.bodySmall, color = MutedText)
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
                                                .size(9.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (active) AccentGreen else SurfaceAlt)
                                        )
                                    }
                                }
                            }
                            McXpBar(progress = (activeTrainingDays30 / 15f).coerceIn(0.05f, 1f), color = AccentGreen, height = 4.dp)
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "$activeTrainingDays30 Tage aktiv",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentAmber
                            )
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Fitdays / Health Connect Karte
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Fitdays via Health Connect", style = MaterialTheme.typography.titleSmall, color = AccentAmber)
                            Text(
                                if (healthSummary.hasPermissions) "Fitdays & Health Connect synchronisiert" else "Tippe auf Sync zum Verbinden",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                        OutlinedButton(onClick = {
                            if (!healthSummary.hasPermissions && healthSummary.isAvailable) onConnectHealth()
                            else vm.refreshHealthConnect()
                        }) {
                            Text("Sync", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("KÖRPERFETT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(
                                    healthSummary.bodyFatPercent?.let { "${"%.1f".format(it)} %" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AccentBlue
                                )
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("MAGERMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(
                                    healthSummary.leanBodyMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AccentAmber
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("KNOCHENMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(
                                    healthSummary.boneMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AccentBlue
                                )
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("GRUNDUMSATZ", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(
                                    healthSummary.basalMetabolicRateKcal?.let { "${it.toDouble().roundToInt()} kcal" } ?: "–",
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
