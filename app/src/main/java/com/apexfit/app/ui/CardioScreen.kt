package com.apexfit.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.CardioLogEntity
import com.apexfit.app.data.UserProfileEntity
import java.time.LocalDate
import kotlin.math.roundToInt

private data class CardioPreset(val name: String, val kcalPerMinPer80Kg: Float, val usesDistance: Boolean)

@Composable
fun CardioScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    cardioLogs: List<CardioLogEntity>
) {
    val presets = remember {
        listOf(
            CardioPreset("Incline Walk", 7.2f, true),
            CardioPreset("Laufen", 11.0f, true),
            CardioPreset("Stairmaster", 9.5f, false),
            CardioPreset("Radfahren", 8.5f, true),
            CardioPreset("Rudergerät", 9.8f, true),
            CardioPreset("HIIT", 12.0f, false),
            CardioPreset("Spaziergang", 4.5f, true),
            CardioPreset("Schwimmen", 9.2f, true)
        )
    }

    var selectedPreset by remember { mutableStateOf(presets.first()) }
    var durationStr by remember { mutableStateOf("25") }
    var distanceStr by remember { mutableStateOf("2.5") }
    var heartRateStr by remember { mutableStateOf("135") }
    var notesStr by remember { mutableStateOf("") }

    val weightFactor = (profile.weightKg / 80f).coerceIn(0.6f, 1.6f)
    val autoKcal = ((durationStr.toIntOrNull() ?: 0) * selectedPreset.kcalPerMinPer80Kg * weightFactor).roundToInt()
    var caloriesStr by remember(selectedPreset, durationStr, profile.weightKg) { mutableStateOf(autoKcal.toString()) }

    val cutoff7 = LocalDate.now().minusDays(6).toString()
    val weekLogs = cardioLogs.filter { it.date >= cutoff7 }
    val weekMinutes = weekLogs.sumOf { it.durationMinutes }
    val weekKcal = weekLogs.sumOf { it.caloriesBurned }
    val weekKm = weekLogs.sumOf { it.distanceKm.toDouble() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Wochen-Bilanz
        item {
            McCard(borderColor = AccentBlue) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Cardio – Letzte 7 Tage", style = MaterialTheme.typography.titleMedium, color = AccentBlue)
                        Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = AccentBlue)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("DAUER", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text("$weekMinutes Min", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("DISTANZ", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text("${"%.1f".format(weekKm)} km", style = MaterialTheme.typography.titleMedium, color = AccentBlue)
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("VERBRANNT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text("$weekKcal kcal", style = MaterialTheme.typography.titleMedium, color = AccentAmber)
                            }
                        }
                    }
                    McXpBar(progress = (weekMinutes / 150f), color = AccentBlue, height = 10.dp, segments = 10)
                    Text("Wochenziel-Orientierung: $weekMinutes / 150 Min. Zone-2 / Cardio", style = MaterialTheme.typography.labelSmall, color = MutedText)
                }
            }
        }

        // Neue Cardio-Aktivität loggen
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cardio-Einheit erfassen", style = MaterialTheme.typography.titleSmall)

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { p ->
                            FilterChip(
                                selected = selectedPreset.name == p.name,
                                onClick = { selectedPreset = p },
                                label = { Text(p.name) }
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationStr,
                            onValueChange = { durationStr = it },
                            label = { Text("Minuten") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        if (selectedPreset.usesDistance) {
                            OutlinedTextField(
                                value = distanceStr,
                                onValueChange = { distanceStr = it },
                                label = { Text("Distanz (km)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = caloriesStr,
                            onValueChange = { caloriesStr = it },
                            label = { Text("Verbrauch (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = heartRateStr,
                            onValueChange = { heartRateStr = it },
                            label = { Text("Ø Puls (opt.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = notesStr,
                        onValueChange = { notesStr = it },
                        label = { Text("Notiz (z. B. 12% Steigung, 4.5 km/h)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = {
                            val mins = durationStr.toIntOrNull() ?: 0
                            if (mins > 0) {
                                vm.logCardio(
                                    activityType = selectedPreset.name,
                                    durationMinutes = mins,
                                    distanceKm = if (selectedPreset.usesDistance) distanceStr.replace(",", ".").toFloatOrNull() ?: 0f else 0f,
                                    caloriesBurned = caloriesStr.toIntOrNull() ?: autoKcal,
                                    avgHeartRate = heartRateStr.toIntOrNull() ?: 0,
                                    notes = notesStr
                                )
                                notesStr = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cardio speichern & an Health Connect senden")
                    }
                }
            }
        }

        // Verlauf
        item {
            Text("Cardio-Verlauf (${cardioLogs.size})", style = MaterialTheme.typography.titleSmall)
        }
        if (cardioLogs.isEmpty()) {
            item {
                Text("Noch keine Cardio-Einheit geloggt.", style = MaterialTheme.typography.bodySmall, color = MutedText)
            }
        } else {
            items(cardioLogs, key = { it.id }) { log ->
                McCard {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${log.activityType} • ${log.durationMinutes} Min.", fontWeight = FontWeight.Bold)
                            val distPart = if (log.distanceKm > 0f) " • ${"%.2f".format(log.distanceKm)} km" else ""
                            val hrPart = if (log.avgHeartRate > 0) " • ${log.avgHeartRate} bpm" else ""
                            Text(
                                "${log.date}$distPart • ${log.caloriesBurned} kcal$hrPart",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentBlue
                            )
                            if (log.notes.isNotBlank()) {
                                Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                        }
                        IconButton(onClick = { vm.deleteCardio(log) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MutedText)
                        }
                    }
                }
            }
        }
    }
}
