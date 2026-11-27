package com.apexfit.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.ProgressiveOverloadEngine
import com.apexfit.app.domain.WarmupCalculator
import java.time.LocalDate

@Composable
fun TrainingOverloadScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    templates: List<WorkoutTemplateEntity>,
    catalog: List<ExerciseCatalogEntity>,
    allSets: List<WorkoutSetEntity>,
    restTimer: RestTimerState
) {
    val activeSplit = profile.activeSplit
    var selectedDay by remember(activeSplit) { mutableStateOf("1") }

    val splitTemplates = templates.filter { it.splitType == activeSplit }
    val days = splitTemplates.map { it.dayCode to it.dayTitle }.distinct().sortedBy { it.first }
    val currentDayTitle = days.firstOrNull { it.first == selectedDay }?.second ?: "Tag $selectedDay"
    val dayExercises = splitTemplates.filter { it.dayCode == selectedDay }

    var swapTargetTemplate by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var noteTargetTemplate by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var warmupTarget by remember { mutableStateOf<Pair<String, Pair<Float, String>>?>(null) }
    var showAddExercisePicker by remember { mutableStateOf(false) }
    var showCreateCustomExercise by remember { mutableStateOf(false) }

    // Dialog 1: Alternativen für EXAKT denselben Muskel vorschlagen & tauschen
    swapTargetTemplate?.let { tmpl ->
        val sameMuscleAlternatives = catalog.filter {
            it.muscleGroup.equals(tmpl.muscleGroup, ignoreCase = true) && it.name != tmpl.exerciseName
        }
        AlertDialog(
            onDismissRequest = { swapTargetTemplate = null },
            title = { Text("Alternativen für: ${tmpl.muscleGroup}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Aktuell: ${tmpl.exerciseName}. Wähle eine andere Übung, die exakt denselben Zielmuskel trifft:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )
                    if (sameMuscleAlternatives.isEmpty()) {
                        Text("Noch keine weiteren Übungen für ${tmpl.muscleGroup} vorhanden. Lege unten eine eigene an!")
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(sameMuscleAlternatives, key = { it.id }) { alt ->
                                Surface(
                                    color = SurfaceAlt,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        vm.swapExerciseInTemplate(tmpl, alt)
                                        swapTargetTemplate = null
                                    }
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(alt.name, fontWeight = FontWeight.Bold)
                                        Text("${alt.equipment} • Standard: ${alt.defaultUnit}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swapTargetTemplate = null }) { Text("Schließen") }
            }
        )
    }

    // Dialog 2: Setup-Notiz bearbeiten (Sitzhöhe, Griff, Pin-Position)
    noteTargetTemplate?.let { tmpl ->
        var noteText by remember(tmpl) { mutableStateOf(tmpl.setupNote) }
        AlertDialog(
            onDismissRequest = { noteTargetTemplate = null },
            title = { Text("Setup-Notiz: ${tmpl.exerciseName}") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("z. B. Sitzhöhe 4, enger V-Griff, Pin 3") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateExerciseSetupNote(tmpl, noteText)
                    noteTargetTemplate = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { noteTargetTemplate = null }) { Text("Abbrechen") } }
        )
    }

    // Dialog 3: Aufwärmsatz-Rechner
    warmupTarget?.let { (exName, weightAndUnit) ->
        val warmups = WarmupCalculator.generate(weightAndUnit.first, weightAndUnit.second)
        AlertDialog(
            onDismissRequest = { warmupTarget = null },
            title = { Text("Aufwärmsätze: $exName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Basierend auf deinem heutigen Arbeitsgewicht (${weightAndUnit.first} ${weightAndUnit.second}):",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )
                    warmups.forEach { w ->
                        Surface(color = SurfaceAlt, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(w.label, fontWeight = FontWeight.SemiBold)
                                Text("${w.weight} ${w.unit} × ${w.reps} Wdh.", color = AccentGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("Hinweis: Aufwärmsätze zählen nicht ins Arbeitsvolumen.", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                }
            },
            confirmButton = { Button(onClick = { warmupTarget = null }) { Text("OK") } }
        )
    }

    // Dialog 4: Übung aus dem Katalog zum aktuellen Trainingstag hinzufügen
    if (showAddExercisePicker) {
        var search by remember { mutableStateOf("") }
        var muscleFilter by remember { mutableStateOf("Alle") }
        val filtered = catalog.filter {
            (muscleFilter == "Alle" || it.muscleGroup == muscleFilter) &&
                (it.name.contains(search, ignoreCase = true) || it.muscleGroup.contains(search, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showAddExercisePicker = false },
            title = { Text("Übung zu $currentDayTitle hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Übung oder Muskel suchen...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = muscleFilter == "Alle", onClick = { muscleFilter = "Alle" }, label = { Text("Alle") })
                        }
                        items(SeedData.allMuscleGroups) { m ->
                            FilterChip(selected = muscleFilter == m, onClick = { muscleFilter = m }, label = { Text(m) })
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.id }) { ex ->
                            Surface(
                                color = SurfaceAlt,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    vm.addExerciseToSplitDay(activeSplit, selectedDay, currentDayTitle, ex)
                                    showAddExercisePicker = false
                                }
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(ex.name, fontWeight = FontWeight.Bold)
                                    Text("${ex.muscleGroup} • ${ex.equipment} (${ex.defaultUnit})", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddExercisePicker = false
                    showCreateCustomExercise = true
                }) { Text("+ Eigene Übung anlegen") }
            },
            dismissButton = {
                TextButton(onClick = { showAddExercisePicker = false }) { Text("Schließen") }
            }
        )
    }

    // Dialog 5: Komplett eigene Übung manuell anlegen
    if (showCreateCustomExercise) {
        var name by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf(SeedData.allMuscleGroups.first()) }
        var equip by remember { mutableStateOf("Maschine") }
        var unit by remember { mutableStateOf("kg") }
        var note by remember { mutableStateOf("") }
        var addDirectly by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateCustomExercise = false },
            title = { Text("Eigene Übung anlegen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Übungsname") }, singleLine = true)
                    Text("Zielmuskel (für Alternativen-Vorschläge):", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SeedData.allMuscleGroups) { m ->
                            FilterChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(value = equip, onValueChange = { equip = it }, label = { Text("Gerät (z. B. Kabelzug, KH)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = unit == "kg", onClick = { unit = "kg" }, label = { Text("kg") })
                        FilterChip(selected = unit == "lbs", onClick = { unit = "lbs" }, label = { Text("lbs") })
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Setup-Notiz (optional)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = addDirectly, onCheckedChange = { addDirectly = it })
                        Text("Direkt zu $currentDayTitle hinzufügen", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        vm.createCustomExercise(
                            name = name,
                            muscleGroup = muscle,
                            equipment = equip,
                            unit = unit,
                            setupNote = note,
                            alsoAddToSplitDay = if (addDirectly) Triple(activeSplit, selectedDay, currentDayTitle) else null
                        )
                        showCreateCustomExercise = false
                    }
                }) { Text("Erstellen") }
            },
            dismissButton = { TextButton(onClick = { showCreateCustomExercise = false }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Laufender Pausentimer Banner (auch am Lockscreen aktiv!)
        if (restTimer.isRunning) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            val min = restTimer.remainingSeconds / 60
                            val sec = restTimer.remainingSeconds % 60
                            Text("Pausentimer: %d:%02d".format(min, sec), fontWeight = FontWeight.ExtraBold, color = AccentGreen)
                            Text("Lockscreen-Notif aktiv • ${restTimer.exerciseName}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { vm.adjustRestTimer(-15) }) { Text("-15s") }
                            TextButton(onClick = { vm.adjustRestTimer(+15) }) { Text("+15s") }
                            IconButton(onClick = { vm.stopRestTimer() }) {
                                Icon(Icons.Default.Stop, contentDescription = "Timer stoppen")
                            }
                        }
                    }
                }
            }
        }

        // Split-Auswahl: Upper/Lower/GK, Push/Pull/Legs, Push/Pull/GK, 3x Ganzkörper
        item {
            Text("Trainingsplan / Split wählen", style = MaterialTheme.typography.labelMedium, color = Color.LightGray)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SeedData.splitDisplayNames.entries.toList()) { (code, label) ->
                    FilterChip(
                        selected = activeSplit == code,
                        onClick = { vm.setActiveSplit(code) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Tag-Auswahl innerhalb des aktiven Splits
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                days.forEach { (code, title) ->
                    val shortTitle = title.substringAfter("– ").ifBlank { title }
                    FilterChip(
                        selected = selectedDay == code,
                        onClick = { selectedDay = code },
                        label = { Text(shortTitle, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Aktionsleiste: Übung hinzufügen / Eigene Übung / Manueller Timer
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { showAddExercisePicker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Übung +", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = { showCreateCustomExercise = true }, modifier = Modifier.weight(1f)) {
                    Text("Eigene Übung", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = { vm.startRestTimer(120, currentDayTitle) }) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Übungskarten
        items(dayExercises, key = { it.id }) { ex ->
            val history = allSets.filter { it.exerciseName == ex.exerciseName }
            val advice = remember(history, ex.unit, ex.weightStep) {
                ProgressiveOverloadEngine.evaluate(ex, history)
            }

            var weightInput by remember(advice) { mutableStateOf(advice.suggestedWeight.toString()) }
            var repsInput by remember(advice) { mutableStateOf(advice.suggestedReps.toString()) }
            var rirInput by remember { mutableStateOf("1") }

            val todaySetsCount = history.count { it.date == LocalDate.now().toString() }

            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ex.exerciseName, fontWeight = FontWeight.Bold)
                            Text(
                                "${ex.muscleGroup} • ${ex.targetSets}x ${ex.repMin}–${ex.repMax} Wdh. • Heute: $todaySetsCount/${ex.targetSets}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray
                            )
                        }
                        // kg / lbs Umschalter direkt pro Übung!
                        AssistChip(
                            onClick = { vm.toggleExerciseUnit(ex) },
                            label = { Text(ex.unit.uppercase(), fontWeight = FontWeight.Bold, color = AccentBlue) }
                        )
                    }

                    // Setup-Notiz (Sitzhöhe, Griff, etc.)
                    if (ex.setupNote.isNotBlank()) {
                        Text("Setup: ${ex.setupNote}", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
                    }

                    // Quick Actions: Alternativen (gleicher Muskel), Aufwärmsätze, Setup-Notiz, Entfernen
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { swapTargetTemplate = ex },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Alternativen", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                val w = weightInput.replace(",", ".").toFloatOrNull() ?: advice.suggestedWeight
                                warmupTarget = ex.exerciseName to (w to ex.unit)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Aufwärmen", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { noteTargetTemplate = ex },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Notiz", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { vm.removeTemplateExercise(ex) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Entfernen", modifier = Modifier.size(18.dp), tint = Color.Gray)
                        }
                    }

                    // Smart Progressive Overload Empfehlung
                    Surface(
                        color = Color(advice.statusColorHex).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(
                                advice.actionTitle,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(advice.statusColorHex),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(advice.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Satz loggen (startet automatisch Lockscreen-Pausentimer)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it },
                            label = { Text(ex.unit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = repsInput,
                            onValueChange = { repsInput = it },
                            label = { Text("Wdh.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.9f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = rirInput,
                            onValueChange = { rirInput = it },
                            label = { Text("RIR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.75f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val w = weightInput.replace(",", ".").toFloatOrNull() ?: 0f
                            val r = repsInput.toIntOrNull() ?: 0
                            val rir = rirInput.toIntOrNull() ?: 1
                            if (r > 0) {
                                vm.logWorkoutSet(ex, todaySetsCount + 1, w, r, rir)
                            }
                        }) { Text("Log") }
                    }
                }
            }
        }
    }
}
