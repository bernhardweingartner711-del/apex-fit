package com.apexfit.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.PlateCalculator
import com.apexfit.app.domain.ProgressAnalytics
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
    var showWeeklyVolume by remember { mutableStateOf(false) }

    val splitTemplates = templates.filter { it.splitType == activeSplit }
    val days = splitTemplates.map { it.dayCode to it.dayTitle }.distinct().sortedBy { it.first }
    val currentDayTitle = days.firstOrNull { it.first == selectedDay }?.second ?: "Tag $selectedDay"
    val dayExercises = splitTemplates.filter { it.dayCode == selectedDay }
    val weeklyVolume = remember(splitTemplates) { ProgressAnalytics.weeklyVolumeByMuscle(splitTemplates) }

    var swapTargetTemplate by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var editTemplateTarget by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var warmupTarget by remember { mutableStateOf<Pair<String, Pair<Float, String>>?>(null) }
    var plateCalcTarget by remember { mutableStateOf<Pair<String, Pair<Float, String>>?>(null) }
    var infoAndChartTarget by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var editSetTarget by remember { mutableStateOf<WorkoutSetEntity?>(null) }
    var showAddExercisePicker by remember { mutableStateOf(false) }
    var showCreateCustomExercise by remember { mutableStateOf(false) }

    val todayStr = LocalDate.now().toString()

    // Dialog: Übungs-Bild, Ausführungsanleitung & 1RM-Kraftverlauf-Chart
    infoAndChartTarget?.let { tmpl ->
        val catItem = catalog.firstOrNull { it.name.equals(tmpl.exerciseName, ignoreCase = true) }
        val instructions = catItem?.instructions?.ifBlank {
            SeedData.defaultInstructionsFor(tmpl.exerciseName, tmpl.muscleGroup)
        } ?: SeedData.defaultInstructionsFor(tmpl.exerciseName, tmpl.muscleGroup)
        val visualType = catItem?.visualType ?: SeedData.visualTypeForMuscle(tmpl.muscleGroup)
        val history = allSets.filter { it.exerciseName == tmpl.exerciseName }
        val chartPoints = remember(history, tmpl.unit) {
            ProgressAnalytics.exercise1RMHistory(history, tmpl.unit)
        }

        AlertDialog(
            onDismissRequest = { infoAndChartTarget = null },
            containerColor = CardBg,
            title = { Text(tmpl.exerciseName, style = MaterialTheme.typography.titleMedium) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ExerciseVisualCanvas(visualType = visualType, muscleGroup = tmpl.muscleGroup)
                    }
                    item {
                        Text("Ausführung & Technik", style = MaterialTheme.typography.titleSmall, color = AccentGreen)
                        Spacer(Modifier.height(4.dp))
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                instructions.split("\n").filter { it.isNotBlank() }.forEach { line ->
                                    Text(line, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Text("1RM-Kraftverlauf (${tmpl.unit})", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                        Spacer(Modifier.height(4.dp))
                        ApexLineChart(
                            values = chartPoints.map { it.estimated1RM },
                            labels = chartPoints.map { it.date.takeLast(5) },
                            lineColor = AccentGreen,
                            unitSuffix = tmpl.unit
                        )
                    }
                }
            },
            confirmButton = { Button(onClick = { infoAndChartTarget = null }) { Text("Fertig") } }
        )
    }

    // Dialog: Hantelscheiben-Rechner (Plate Calculator)
    plateCalcTarget?.let { (exName, weightAndUnit) ->
        var barWeight by remember(weightAndUnit.second) {
            mutableFloatStateOf(if (weightAndUnit.second == "lbs") 45f else 20f)
        }
        val breakdown = remember(weightAndUnit, barWeight) {
            PlateCalculator.calculate(weightAndUnit.first, barWeight, weightAndUnit.second)
        }

        AlertDialog(
            onDismissRequest = { plateCalcTarget = null },
            containerColor = CardBg,
            title = { Text("Scheiben-Rechner") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$exName • Ziel: ${weightAndUnit.first} ${weightAndUnit.second}", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    Text("Stangengewicht:", style = MaterialTheme.typography.labelMedium)
                    val barOptions = if (weightAndUnit.second == "lbs") listOf(45f, 35f, 0f) else listOf(20f, 15f, 10f, 0f)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        barOptions.forEach { b ->
                            FilterChip(
                                selected = barWeight == b,
                                onClick = { barWeight = b },
                                label = { Text("${b.toInt()} ${weightAndUnit.second}") }
                            )
                        }
                    }
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PRO SEITE AUFLEGEN:", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                            if (breakdown.platesPerSide.isEmpty()) {
                                Text("Nur die Stange (keine Scheiben nötig).", style = MaterialTheme.typography.bodySmall)
                            } else {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(breakdown.platesPerSide) { plate ->
                                        val pColor = when {
                                            plate >= 25f -> AccentRed
                                            plate >= 20f -> AccentBlue
                                            plate >= 15f -> AccentGreen
                                            plate >= 10f -> AccentAmber
                                            else -> MutedText
                                        }
                                        Box(
                                            modifier = Modifier
                                                .background(pColor.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                                .border(1.5.dp, pColor, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 10.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${if (plate % 1f == 0f) plate.toInt() else plate}",
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = OnBgColor
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                "Erreichtes Gesamtgewicht: ${breakdown.achievableTotal} ${weightAndUnit.second}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { plateCalcTarget = null }) { Text("OK") } }
        )
    }

    // Dialog: Geloggten Satz nachträglich bearbeiten (v2.1!)
    editSetTarget?.let { s ->
        var wStr by remember(s) { mutableStateOf(s.weight.toString()) }
        var rStr by remember(s) { mutableStateOf(s.reps.toString()) }
        var rirStr by remember(s) { mutableStateOf(s.rir.toString()) }
        AlertDialog(
            onDismissRequest = { editSetTarget = null },
            containerColor = CardBg,
            title = { Text("Satz ${s.setNumber} korrigieren") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wStr, onValueChange = { wStr = it }, label = { Text(s.unit) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rStr, onValueChange = { rStr = it }, label = { Text("Wdh.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.9f))
                    OutlinedTextField(value = rirStr, onValueChange = { rirStr = it }, label = { Text("RIR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
                }
            },
            confirmButton = {
                Button(onClick = {
                    val w = wStr.replace(",", ".").toFloatOrNull() ?: s.weight
                    val r = rStr.toIntOrNull() ?: s.reps
                    val rir = rirStr.toIntOrNull() ?: s.rir
                    vm.updateWorkoutSet(s.copy(weight = w, reps = r, rir = rir))
                    editSetTarget = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editSetTarget = null }) { Text("Abbrechen") } }
        )
    }

    // Dialog: Alternativen für exakt denselben Muskel
    swapTargetTemplate?.let { tmpl ->
        val sameMuscleAlternatives = catalog.filter {
            it.muscleGroup.equals(tmpl.muscleGroup, ignoreCase = true) && it.name != tmpl.exerciseName
        }
        AlertDialog(
            onDismissRequest = { swapTargetTemplate = null },
            containerColor = CardBg,
            title = { Text("Alternativen für: ${tmpl.muscleGroup}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aktuell: ${tmpl.exerciseName}. Wähle eine andere Übung für denselben Muskel:", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    if (sameMuscleAlternatives.isEmpty()) {
                        Text("Noch keine weiteren Übungen für ${tmpl.muscleGroup} vorhanden.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(sameMuscleAlternatives, key = { it.id }) { alt ->
                                McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                    vm.swapExerciseInTemplate(tmpl, alt)
                                    swapTargetTemplate = null
                                }) {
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
            confirmButton = { TextButton(onClick = { swapTargetTemplate = null }) { Text("Schließen") } }
        )
    }

    // Dialog: Ziel-Sätze, Rep-Range & Setup-Notiz bearbeiten (v2.1!)
    editTemplateTarget?.let { tmpl ->
        var setsStr by remember(tmpl) { mutableStateOf(tmpl.targetSets.toString()) }
        var minStr by remember(tmpl) { mutableStateOf(tmpl.repMin.toString()) }
        var maxStr by remember(tmpl) { mutableStateOf(tmpl.repMax.toString()) }
        var noteText by remember(tmpl) { mutableStateOf(tmpl.setupNote) }
        AlertDialog(
            onDismissRequest = { editTemplateTarget = null },
            containerColor = CardBg,
            title = { Text("Plan & Setup: ${tmpl.exerciseName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = setsStr, onValueChange = { setsStr = it }, label = { Text("Sätze") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("Min Wdh.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxStr, onValueChange = { maxStr = it }, label = { Text("Max Wdh.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Setup-Notiz (Sitzhöhe, Griff, Pin)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateTemplateTargets(
                        tmpl,
                        setsStr.toIntOrNull() ?: tmpl.targetSets,
                        minStr.toIntOrNull() ?: tmpl.repMin,
                        maxStr.toIntOrNull() ?: tmpl.repMax
                    )
                    vm.updateExerciseSetupNote(tmpl, noteText)
                    editTemplateTarget = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editTemplateTarget = null }) { Text("Abbrechen") } }
        )
    }

    // Dialog: Aufwärmsatz-Rechner
    warmupTarget?.let { (exName, weightAndUnit) ->
        val warmups = WarmupCalculator.generate(weightAndUnit.first, weightAndUnit.second)
        AlertDialog(
            onDismissRequest = { warmupTarget = null },
            containerColor = CardBg,
            title = { Text("Aufwärmsätze: $exName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Basierend auf deinem Arbeitsgewicht (${weightAndUnit.first} ${weightAndUnit.second}):", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    warmups.forEach { w ->
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(w.label, fontWeight = FontWeight.SemiBold)
                                Text("${w.weight} ${w.unit} × ${w.reps} Wdh.", color = AccentGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { warmupTarget = null }) { Text("OK") } }
        )
    }

    // Dialog: Übung aus Katalog hinzufügen
    if (showAddExercisePicker) {
        var search by remember { mutableStateOf("") }
        var muscleFilter by remember { mutableStateOf("Alle") }
        val filtered = catalog.filter {
            (muscleFilter == "Alle" || it.muscleGroup == muscleFilter) &&
                (it.name.contains(search, ignoreCase = true) || it.muscleGroup.contains(search, ignoreCase = true))
        }
        AlertDialog(
            onDismissRequest = { showAddExercisePicker = false },
            containerColor = CardBg,
            title = { Text("Übung zu $currentDayTitle hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Übung oder Muskel suchen...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = muscleFilter == "Alle", onClick = { muscleFilter = "Alle" }, label = { Text("Alle") }) }
                        items(SeedData.allMuscleGroups) { m -> FilterChip(selected = muscleFilter == m, onClick = { muscleFilter = m }, label = { Text(m) }) }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.id }) { ex ->
                            McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                vm.addExerciseToSplitDay(activeSplit, selectedDay, currentDayTitle, ex)
                                showAddExercisePicker = false
                            }) {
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
            dismissButton = { TextButton(onClick = { showAddExercisePicker = false }) { Text("Schließen") } }
        )
    }

    // Dialog: Eigene Übung erstellen
    if (showCreateCustomExercise) {
        var name by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf(SeedData.allMuscleGroups.first()) }
        var equip by remember { mutableStateOf("Maschine") }
        var unit by remember { mutableStateOf("kg") }
        var note by remember { mutableStateOf("") }
        var instr by remember { mutableStateOf("") }
        var addDirectly by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateCustomExercise = false },
            containerColor = CardBg,
            title = { Text("Eigene Übung anlegen") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Übungsname") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Text("Zielmuskel:", style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SeedData.allMuscleGroups) { m -> FilterChip(selected = muscle == m, onClick = { muscle = m }, label = { Text(m) }) }
                        }
                    }
                    item { OutlinedTextField(value = equip, onValueChange = { equip = it }, label = { Text("Gerät") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = unit == "kg", onClick = { unit = "kg" }, label = { Text("kg") })
                            FilterChip(selected = unit == "lbs", onClick = { unit = "lbs" }, label = { Text("lbs") })
                        }
                    }
                    item { OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Setup-Notiz (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = instr, onValueChange = { instr = it }, label = { Text("Ausführungstipps (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = addDirectly, onCheckedChange = { addDirectly = it })
                            Text("Direkt zu $currentDayTitle hinzufügen", style = MaterialTheme.typography.bodySmall)
                        }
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
                            instructions = instr,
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
        if (restTimer.isRunning) {
            item {
                McCard(containerColor = AccentGreen.copy(alpha = 0.16f), borderColor = AccentGreen) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            val min = restTimer.remainingSeconds / 60
                            val sec = restTimer.remainingSeconds % 60
                            Text("Pausentimer: %d:%02d".format(min, sec), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = AccentGreen)
                            Text("Lockscreen-Notif aktiv • ${restTimer.exerciseName}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { vm.adjustRestTimer(-15) }) { Text("-15s") }
                            TextButton(onClick = { vm.adjustRestTimer(+15) }) { Text("+15s") }
                            IconButton(onClick = { vm.stopRestTimer() }) { Icon(Icons.Default.Stop, contentDescription = null) }
                        }
                    }
                }
            }
        }

        // Split-Auswahl
        item {
            Text("Trainingsplan / Split", style = MaterialTheme.typography.labelMedium, color = MutedText)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SeedData.splitDisplayNames.entries.toList()) { (code, label) ->
                    FilterChip(selected = activeSplit == code, onClick = { vm.setActiveSplit(code) }, label = { Text(label) })
                }
            }
        }

        // Wochen-Volumen-Check pro Muskelgruppe (Klappbar)
        item {
            McCard {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { showWeeklyVolume = !showWeeklyVolume },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Wochen-Volumen-Check (${splitTemplates.sumOf { it.targetSets }} Sätze/Wo.)", style = MaterialTheme.typography.labelLarge, color = AccentBlue)
                        Icon(if (showWeeklyVolume) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                    if (showWeeklyVolume) {
                        weeklyVolume.forEach { (muscle, sets) ->
                            val volColor = when {
                                sets >= 8 -> AccentGreen
                                sets >= 4 -> AccentBlue
                                else -> AccentRed
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(muscle, style = MaterialTheme.typography.bodySmall)
                                    Text("$sets Sätze/Wo.", style = MaterialTheme.typography.labelSmall, color = volColor, fontWeight = FontWeight.Bold)
                                }
                                McXpBar(progress = (sets / 14f), color = volColor, height = 7.dp, segments = 7)
                            }
                        }
                    }
                }
            }
        }

        // Tag-Auswahl
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                days.forEach { (code, title) ->
                    val shortTitle = title.substringAfter("– ").ifBlank { title }
                    FilterChip(selected = selectedDay == code, onClick = { selectedDay = code }, label = { Text(shortTitle, maxLines = 1) }, modifier = Modifier.weight(1f))
                }
            }
        }

        // Aktionsleiste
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
            val todaySets = history.filter { it.date == todayStr }.sortedBy { it.setNumber }
            val isPR = remember(history, todayStr, ex.unit) {
                ProgressAnalytics.isCurrentPR(history, todayStr, ex.unit)
            }
            val advice = remember(history, ex.unit, ex.weightStep, ex.repMin, ex.repMax) {
                ProgressiveOverloadEngine.evaluate(ex, history)
            }
            val adviceColor = when (advice.statusColorHex) {
                0xFF22C55E -> AccentGreen
                0xFF38BDF8 -> AccentBlue
                0xFFF59E0B -> AccentAmber
                else -> AccentRed
            }

            var weightInput by remember(advice) { mutableStateOf(advice.suggestedWeight.toString()) }
            var repsInput by remember(advice) { mutableStateOf(advice.suggestedReps.toString()) }
            var rirInput by remember { mutableStateOf("1") }

            McCard(borderColor = if (isPR) AccentGreen else CardBorder.copy(alpha = 0.65f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(ex.exerciseName, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "${ex.muscleGroup} • ${ex.targetSets}x ${ex.repMin}–${ex.repMax} Wdh. • Heute: ${todaySets.size}/${ex.targetSets}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                            if (isPR) {
                                Text("🏆 NEUER PR HEUTE!", style = MaterialTheme.typography.labelSmall, color = AccentGreen, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        AssistChip(
                            onClick = { vm.toggleExerciseUnit(ex) },
                            label = { Text(ex.unit.uppercase(), fontWeight = FontWeight.Bold, color = AccentBlue) }
                        )
                    }

                    if (ex.setupNote.isNotBlank()) {
                        Text("Setup: ${ex.setupNote}", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
                    }

                    // Quick Action Bar: Bild & Technik + Chart, Alternativen, Scheiben, Aufwärmen, Ziel/Notiz
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilledTonalButton(
                                onClick = { infoAndChartTarget = ex },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bild & Chart", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { swapTargetTemplate = ex },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tauschen", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    val w = weightInput.replace(",", ".").toFloatOrNull() ?: advice.suggestedWeight
                                    plateCalcTarget = ex.exerciseName to (w to ex.unit)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("Scheiben", style = MaterialTheme.typography.labelSmall) }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    val w = weightInput.replace(",", ".").toFloatOrNull() ?: advice.suggestedWeight
                                    warmupTarget = ex.exerciseName to (w to ex.unit)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("Aufwärmen", style = MaterialTheme.typography.labelSmall) }
                        }
                        item {
                            OutlinedButton(
                                onClick = { editTemplateTarget = ex },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("Ziel/Notiz", style = MaterialTheme.typography.labelSmall) }
                        }
                        item {
                            IconButton(onClick = { vm.removeTemplateExercise(ex) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MutedText)
                            }
                        }
                    }

                    // Overload Empfehlung
                    McSlot(
                        containerColor = adviceColor.copy(alpha = 0.14f),
                        borderColor = adviceColor.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(advice.actionTitle, fontWeight = FontWeight.ExtraBold, color = adviceColor, style = MaterialTheme.typography.labelMedium)
                            Text(advice.detail, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    // Satz loggen
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                            if (r > 0) vm.logWorkoutSet(ex, todaySets.size + 1, w, r, rir)
                        }) { Text("Log") }
                    }

                    // Heutige Sätze direkt sichtbar + Bearbeiten / Löschen (v2.1!)
                    if (todaySets.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            todaySets.forEach { s ->
                                McSlot(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Satz ${s.setNumber}: ${s.weight} ${s.unit} × ${s.reps} Wdh. (RIR ${s.rir})",
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Row {
                                            IconButton(onClick = { editSetTarget = s }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "Bearbeiten", modifier = Modifier.size(16.dp), tint = AccentBlue)
                                            }
                                            IconButton(onClick = { vm.deleteWorkoutSet(s) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Löschen", modifier = Modifier.size(16.dp), tint = AccentRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
