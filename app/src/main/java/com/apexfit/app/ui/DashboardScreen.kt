package com.apexfit.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.HabitStreakEngine
import com.apexfit.app.health.HealthSummary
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
    val today = LocalDate.now()
    val todayStr = today.toString()

    val totalKcalToday = todayFoodLogs.sumOf { it.calories }
    val totalProteinToday = todayFoodLogs.sumOf { it.protein.toDouble() }.roundToInt()
    val totalWaterMl = todayWaterLogs.sumOf { it.amountMl }

    val streak = remember(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions) {
        HabitStreakEngine.calculateForgeStreak(allSets, cardioLogs, recentFoodLogs, todayWaterLogs, dayExceptions)
    }
    val last30Cells = remember(allSets, cardioLogs, recentFoodLogs, dayExceptions) {
        HabitStreakEngine.buildLast30Days(allSets, cardioLogs, recentFoodLogs, dayExceptions)
    }

    val strengthDays30 = last30Cells.count { it.hasStrength }
    val cardioDays30 = last30Cells.count { it.hasCardio }
    val activeTrainingDays30 = last30Cells.count { it.hasStrength || it.hasCardio }
    val latestWeight = weightLogs.firstOrNull()?.weightKg ?: profile.weightKg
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
                        "Markiere Tage als Krankheit oder Urlaub. Deine Schmiede-Serie bleibt dadurch geschützt und der Coach pausiert Kalorien-Anpassungen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = exType == "SICK",
                            onClick = { exType = "SICK" },
                            label = { Text("Krank") },
                            leadingIcon = { Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = exType == "VACATION",
                            onClick = { exType = "VACATION" },
                            label = { Text("Urlaub") },
                            leadingIcon = { Icon(Icons.Default.BeachAccess, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                        label = { Text("Notiz (optional, z. B. Erkältung)") },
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. SCHMIEDEFEUER-STREAK-COUNTER (Eigener Ember-Tier-Counter + Ausnahme-Schild)
        item {
            McCard(
                borderColor = if (todayException != null) AccentBlue else AccentGreen
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                color = AccentGreen.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, AccentGreen)
                            ) {
                                Icon(
                                    imageVector = if (todayException != null) Icons.Default.Shield else Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (todayException != null) AccentBlue else AccentGreen,
                                    modifier = Modifier.padding(10.dp).size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    "${streak.tierBadge} • ${streak.tierName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentGreen,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "${streak.streakDays} Tage aktiv",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = OnBgColor
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showExceptionDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ausnahme", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    val tierProgress = (streak.streakDays.toFloat() / streak.nextTierDays.coerceAtLeast(1)).coerceIn(0f, 1f)
                    McXpBar(progress = tierProgress, color = AccentGreen, height = 11.dp, segments = 10)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            when {
                                todayException != null -> {
                                    val lbl = if (todayException.type == "SICK") "Krank-Schild aktiv" else "Urlaubs-Schild aktiv"
                                    "$lbl – Serie geschützt"
                                }
                                streak.activeToday -> "Heute bereits aktiv gewesen ✓"
                                else -> "Logge Essen, Wasser oder Training für heute!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (todayException != null) AccentBlue else MutedText
                        )
                        Text(
                            "Ziel: ${streak.nextTierDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentGreen
                        )
                    }

                    if (todayException != null) {
                        McSlot(
                            containerColor = AccentBlue.copy(alpha = 0.14f),
                            borderColor = AccentBlue.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 6.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${if (todayException.type == "SICK") "Krank" else "Urlaub"} heute" +
                                        if (todayException.note.isNotBlank()) " (${todayException.note})" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentBlue
                                )
                                TextButton(onClick = { vm.removeException(todayStr) }) {
                                    Text("Aufheben", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. GEWOHNHEITEN-GRID (Schritte, Kalorien heute, Weigh-In, Trainings 30 Tage)
        item {
            Text("Deine Gewohnheiten", style = MaterialTheme.typography.titleSmall, color = MutedText)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Schritte
                    McCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Schritte", style = MaterialTheme.typography.labelMedium, color = MutedText)
                                Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                if (healthSummary.hasPermissions) "${healthSummary.todaySteps}" else "Sync nötig",
                                style = MaterialTheme.typography.titleLarge,
                                color = AccentBlue
                            )
                            McXpBar(
                                progress = (healthSummary.todaySteps / 8000f),
                                color = AccentBlue,
                                height = 8.dp,
                                segments = 8
                            )
                            Text(
                                if (healthSummary.hasPermissions) "Ziel: 8.000 • ${healthSummary.activeCaloriesKcal} kcal aktiv" else "Oben Health verbinden",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                    }

                    // Kalorien heute
                    McCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kalorien heute", style = MaterialTheme.typography.labelMedium, color = MutedText)
                                Icon(Icons.Default.Restaurant, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                "$totalKcalToday",
                                style = MaterialTheme.typography.titleLarge,
                                color = AccentGreen
                            )
                            McXpBar(
                                progress = (totalKcalToday.toFloat() / profile.targetCalories.coerceAtLeast(1)),
                                color = AccentGreen,
                                height = 8.dp,
                                segments = 8
                            )
                            Text(
                                "von ${profile.targetCalories} kcal • ${totalProteinToday}g P",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Weigh-Ins
                    McCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Weigh-In", style = MaterialTheme.typography.labelMedium, color = MutedText)
                                Icon(Icons.Default.Scale, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                "${"%.1f".format(latestWeight)} kg",
                                style = MaterialTheme.typography.titleLarge,
                                color = AccentAmber
                            )
                            Text(
                                "${weightLogs.size} Einträge gesamt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                            FilledTonalButton(
                                onClick = { showQuickWeighDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                Text("Wiegen +", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Trainings 30 Tage
                    McCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("30 Tage Aktiv", style = MaterialTheme.typography.labelMedium, color = MutedText)
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                "$activeTrainingDays30 Tage",
                                style = MaterialTheme.typography.titleLarge,
                                color = OnBgColor
                            )
                            Text(
                                "Kraft: $strengthDays30 • Cardio: $cardioDays30",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGreen
                            )
                            Text(
                                "Wasser heute: ${"%.1f".format(totalWaterMl / 1000f)} L",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                    }
                }
            }
        }

        // 3. 30-TAGE TRAININGS- & GEWOHNHEITEN-HEATMAP
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Letzte 30 Tage (Aktivität)", style = MaterialTheme.typography.titleSmall)
                        Text("${last30Cells.count { it.hasStrength || it.hasCardio || it.hasNutrition }}/30", style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                    }

                    // 3 Reihen à 10 Tage
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        last30Cells.chunked(10).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { cell ->
                                    val cellColor = when {
                                        cell.exceptionType != null -> AccentBlue.copy(alpha = 0.65f)
                                        cell.hasStrength && cell.hasCardio -> AccentGreen
                                        cell.hasStrength -> AccentGreen.copy(alpha = 0.85f)
                                        cell.hasCardio -> AccentBlue
                                        cell.hasNutrition -> AccentAmber.copy(alpha = 0.45f)
                                        else -> DarkBg
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .background(cellColor, RoundedCornerShape(4.dp))
                                            .border(
                                                width = if (cell.date == today) 1.8.dp else 1.dp,
                                                color = if (cell.date == today) OnBgColor else CardBorder.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(4.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (cell.hasStrength || cell.hasCardio || cell.exceptionType != null) Color(0xFF120E0C) else MutedText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot(AccentGreen, "Kraft")
                        LegendDot(AccentBlue, "Cardio/Schild")
                        LegendDot(AccentAmber.copy(alpha = 0.65f), "Essen")
                        LegendDot(DarkBg, "Offen")
                    }
                }
            }
        }

        // 4. Schnellzugriff & Health Connect Status
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Health Connect", style = MaterialTheme.typography.titleSmall)
                            Text(healthSummary.statusMessage, style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        if (!healthSummary.hasPermissions) {
                            Button(onClick = onConnectHealth) { Text("Verbinden") }
                        } else {
                            OutlinedButton(onClick = { vm.refreshHealthConnect() }) { Text("Sync") }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onNavigateToTab(1) }, modifier = Modifier.weight(1f)) {
                            Text("Training", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(onClick = { onNavigateToTab(2) }, modifier = Modifier.weight(1f)) {
                            Text("Cardio", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(onClick = { onNavigateToTab(3) }, modifier = Modifier.weight(1f)) {
                            Text("Essen +", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
                .border(1.dp, CardBorder.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedText)
    }
}
