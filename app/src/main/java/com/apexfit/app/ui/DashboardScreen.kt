package com.apexfit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.CaffeineDecayCalculator
import com.apexfit.app.health.HealthSummary
import kotlin.math.roundToInt

@Composable
fun TodayDashboardScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    foodLogs: List<FoodLogEntity>,
    waterLogs: List<WaterLogEntity>,
    caffeineLogs: List<CaffeineLogEntity>,
    supplements: List<SupplementItemEntity>,
    supplementChecks: List<SupplementCheckEntity>,
    healthSummary: HealthSummary,
    onConnectHealth: () -> Unit
) {
    val totalKcal = foodLogs.sumOf { it.calories }
    val totalProtein = foodLogs.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs = foodLogs.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat = foodLogs.sumOf { it.fat.toDouble() }.toFloat()

    val totalWaterMl = waterLogs.sumOf { it.amountMl }
    val caffeineSummary = remember(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute) {
        CaffeineDecayCalculator.evaluate(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute)
    }

    var customCaffeineMg by remember { mutableStateOf("100") }
    var customCaffeineLabel by remember { mutableStateOf("Pre-Workout / Kaffee") }
    var selectedBefore12 by remember { mutableStateOf(true) }

    var showAddSuppDialog by remember { mutableStateOf(false) }

    if (showAddSuppDialog) {
        var sName by remember { mutableStateOf("") }
        var sDose by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSuppDialog = false },
            title = { Text("Supplement hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Name (z. B. Zink)") })
                    OutlinedTextField(value = sDose, onValueChange = { sDose = it }, label = { Text("Einnahme / Dosis") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sName.isNotBlank()) {
                        vm.addSupplement(sName, sDose)
                        showAddSuppDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showAddSuppDialog = false }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Kalorien & Makros
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tagesbilanz (${profile.goalPhase})", fontWeight = FontWeight.Bold)
                        Text(
                            "$totalKcal / ${profile.targetCalories} kcal",
                            color = AccentGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (totalKcal.toFloat() / profile.targetCalories.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                        color = AccentGreen
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MacroPill("Protein", "${totalProtein.roundToInt()}g / ${profile.targetProtein}g", AccentGreen)
                        MacroPill("Carbs", "${totalCarbs.roundToInt()}g / ${profile.targetCarbs}g", AccentBlue)
                        MacroPill("Fett", "${totalFat.roundToInt()}g / ${profile.targetFat}g", AccentAmber)
                    }
                }
            }
        }

        // 2. Health Connect Sync
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Health Connect Sync", fontWeight = FontWeight.Bold)
                        if (!healthSummary.hasPermissions) {
                            Button(onClick = onConnectHealth) { Text("Verbinden") }
                        } else {
                            TextButton(onClick = { vm.refreshHealthConnect() }) { Text("Sync") }
                        }
                    }
                    Text(healthSummary.statusMessage, style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                    if (healthSummary.hasPermissions) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Schritte: ${healthSummary.todaySteps}", fontWeight = FontWeight.SemiBold)
                            Text("Aktiv: ${healthSummary.activeCaloriesKcal} kcal", fontWeight = FontWeight.SemiBold)
                            healthSummary.latestWeightKg?.let {
                                Text("Gewicht: ${"%.1f".format(it)} kg", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 3. Wassertracker
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Wassertracker", fontWeight = FontWeight.Bold)
                        Text(
                            "${"%.2f".format(totalWaterMl / 1000f)} L / ${"%.2f".format(profile.waterGoalMl / 1000f)} L",
                            color = AccentBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (totalWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                        color = AccentBlue
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(250, 500, 750).forEach { ml ->
                            FilledTonalButton(onClick = { vm.addWater(ml) }, modifier = Modifier.weight(1f)) {
                                Text("+${ml} ml")
                            }
                        }
                    }
                }
            }
        }

        // 4. Koffein-Tracker (Vor 12 / Nach 12 + Schlaf-Abbaukurve)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Koffein (Vor / Nach 12:00)", fontWeight = FontWeight.Bold)
                        Text(
                            "${caffeineSummary.totalMg} / ${profile.caffeineLimitMg} mg",
                            color = if (caffeineSummary.totalMg > profile.caffeineLimitMg) AccentRed else AccentAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("VOR 12:00 UHR", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                                Text("${caffeineSummary.beforeNoonMg} mg", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(color = SurfaceAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text("NACH 12:00 UHR", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
                                Text("${caffeineSummary.afterNoonMg} mg", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Schlaf-Abbaukurve (5h Halbwertszeit)
                    val bedStr = "%02d:%02d".format(profile.bedtimeHour, profile.bedtimeMinute)
                    Surface(
                        color = Color(caffeineSummary.sleepStatusColorHex).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                "Aktiv zur Schlafenszeit ($bedStr Uhr): ca. ${caffeineSummary.remainingAtBedtimeMg} mg",
                                fontWeight = FontWeight.Bold,
                                color = Color(caffeineSummary.sleepStatusColorHex),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(caffeineSummary.sleepStatusLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedBefore12, onClick = { selectedBefore12 = true }, label = { Text("Vor 12:00") })
                        FilterChip(selected = !selectedBefore12, onClick = { selectedBefore12 = false }, label = { Text("Nach 12:00") })
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { vm.addCaffeine("Espresso", 65, selectedBefore12) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Espresso 65mg", style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = { vm.addCaffeine("Pre-Workout", 200, selectedBefore12) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Booster 200mg", style = MaterialTheme.typography.labelSmall) }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customCaffeineLabel,
                            onValueChange = { customCaffeineLabel = it },
                            label = { Text("Quelle") },
                            modifier = Modifier.weight(1.4f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customCaffeineMg,
                            onValueChange = { customCaffeineMg = it },
                            label = { Text("mg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val mg = customCaffeineMg.toIntOrNull() ?: 0
                            if (mg > 0) vm.addCaffeine(customCaffeineLabel, mg, selectedBefore12)
                        }) { Text("+") }
                    }

                    caffeineLogs.forEach { entry ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val slotTag = if (entry.hourOfDay < 12) "Vor 12" else "Nach 12"
                            val timeTag = "%02d:%02d".format(entry.hourOfDay, entry.minuteOfDay)
                            Text("• ${entry.label}: ${entry.amountMg} mg ($slotTag, $timeTag)", style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { vm.deleteCaffeine(entry) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // 5. Supplement-Checkliste (1-Klick täglich)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Supplement-Checkliste", fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showAddSuppDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Supplement hinzufügen")
                        }
                    }
                    supplements.forEach { supp ->
                        val isChecked = supplementChecks.any { it.supplementId == supp.id }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { vm.toggleSupplementCheck(supp.id, isChecked) }
                                )
                                Column {
                                    Text(supp.name, fontWeight = FontWeight.SemiBold)
                                    if (supp.dosage.isNotBlank()) {
                                        Text(supp.dosage, style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                                    }
                                }
                            }
                            IconButton(onClick = { vm.deleteSupplement(supp) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MacroPill(title: String, value: String, color: Color) {
    Column {
        Text(title, style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
        Text(value, fontWeight = FontWeight.Bold, color = color, style = MaterialTheme.typography.bodyMedium)
    }
}
