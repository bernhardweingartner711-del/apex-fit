package com.apexfit.app.ui

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.apexfit.app.domain.WorkoutRules
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.AiTrainingCoachEngine
import com.apexfit.app.domain.AiTrainingCoachPlan
import com.apexfit.app.domain.ProgressAnalytics
import com.apexfit.app.domain.ProgressiveOverloadEngine
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleManager
import com.apexfit.app.domain.WarmupCalculator
import com.apexfit.app.timer.RestTimerNotifier
import java.time.LocalDate
import kotlin.math.roundToInt

private data class CardioQuickPreset(val name: String, val kcalPerMinPer80Kg: Float, val usesDistance: Boolean)

private val englishToGermanExerciseTerms = listOf(
    "leg extension" to listOf("beinstrecker"),
    "leg curl" to listOf("beinbeugen", "beinbeuger"),
    "leg press" to listOf("beinpresse"),
    "squat" to listOf("kniebeuge", "squat"),
    "deadlift" to listOf("kreuzheben", "rdl"),
    "rdl" to listOf("rumänisches kreuzheben", "rdl"),
    "lunge" to listOf("ausfallschritt", "split squat"),
    "calf raise" to listOf("wadenheben"),
    "calves" to listOf("waden"),
    "adductor" to listOf("adduktion", "adduktor"),
    "abductor" to listOf("abduktion", "abduktor"),
    "glute" to listOf("glute", "hip thrust", "hyperextension"),
    "bench press" to listOf("bankdrücken", "flachbankdrücken", "schrägbankdrücken"),
    "incline press" to listOf("schrägbankdrücken", "incline"),
    "chest press" to listOf("brustpresse"),
    "chest fly" to listOf("fly", "butterfly"),
    "pushup" to listOf("liegestütze"),
    "push up" to listOf("liegestütze"),
    "lat pulldown" to listOf("latzug", "lat pulldown"),
    "pulldown" to listOf("latzug", "pulldown"),
    "pullup" to listOf("klimmzüge"),
    "pull up" to listOf("klimmzüge"),
    "chin up" to listOf("klimmzüge", "chin-up"),
    "pullover" to listOf("überzüge", "pullover"),
    "row" to listOf("rudern", "row"),
    "shrug" to listOf("shrug", "kelso"),
    "lateral raise" to listOf("seitheben", "lateral raise"),
    "rear delt" to listOf("hintere schulter", "reverse butterfly", "face pull", "rear delt"),
    "shoulder press" to listOf("schulterdrücken", "schulterpresse", "overhead press"),
    "overhead press" to listOf("schulterdrücken", "overhead press"),
    "front raise" to listOf("frontheben"),
    "bicep curl" to listOf("curl", "bizeps"),
    "biceps" to listOf("bizeps", "curl"),
    "hammer curl" to listOf("hammer curl"),
    "preacher curl" to listOf("preacher", "scott"),
    "tricep" to listOf("trizeps", "dip", "french press", "pushdown"),
    "triceps" to listOf("trizeps", "dip", "french press", "pushdown"),
    "pushdown" to listOf("trizepsdrücken", "pushdown"),
    "skullcrusher" to listOf("french press", "skullcrusher"),
    "forearm" to listOf("unterarm", "griffkraft"),
    "wrist curl" to listOf("unterarm-curl", "handgelenk"),
    "back" to listOf("rücken", "latzug", "rudern", "klimmzüge"),
    "chest" to listOf("brust", "bankdrücken", "butterfly"),
    "shoulder" to listOf("schulter", "seitheben"),
    "legs" to listOf("bein", "kniebeuge", "quads", "hamstrings")
)

internal fun matchesExerciseSearch(ex: ExerciseCatalogEntity, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    val target = "${ex.name} ${ex.muscleGroup} ${ex.equipment}".lowercase()
    if (target.contains(q)) return true

    for ((en, deList) in englishToGermanExerciseTerms) {
        if (q.contains(en) || en.contains(q)) {
            if (deList.any { target.contains(it) }) return true
        }
    }
    return false
}

@Composable
fun TrainingOverloadScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    templates: List<WorkoutTemplateEntity>,
    catalog: List<ExerciseCatalogEntity>,
    allSets: List<WorkoutSetEntity>,
    cardioLogs: List<CardioLogEntity>,
    restTimer: RestTimerState
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apex_focus_onboarding", Context.MODE_PRIVATE) }
    val alreadyAskedFocus = remember { prefs.getBoolean("asked_muscle_focus", false) }

    val session by vm.training.active.collectAsState()
    val canUndo by vm.hasUndo.collectAsState()
    val currentDate by vm.today.collectAsState()
    var arrangeRows by remember { mutableStateOf<List<WorkoutTemplateEntity>?>(null) }
    var customDay by remember { mutableStateOf<Pair<String,String>?>(null) }
    var deleting by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    arrangeRows?.let { rows -> ArrangeDialog(rows,{arrangeRows=null}) { vm.training.arrange(it); arrangeRows=null } }
    deleting?.let { target ->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Übung entfernen?")},
            text={Text("${target.exerciseName} wird aus diesem Tag entfernt. Der Verlauf bleibt erhalten.")},
            confirmButton={TextButton(onClick={vm.removeTemplateExercise(target);deleting=null}) {Text("Entfernen")}},
            dismissButton={TextButton(onClick={deleting=null}) {Text("Abbrechen")}})
    }

    var showFocusOnboarding by remember { mutableStateOf(!alreadyAskedFocus) }
    val selectableFocusMuscles = remember {
        listOf("Rücken", "Schultern", "Trizeps", "Bizeps", "Brust", "Unterarm & Griffkraft", "Beine")
    }
    val chosenFocusSet = remember { mutableStateListOf<String>() }

    val activeSplit = profile.activeSplit

    var showAiCoachDialog by remember { mutableStateOf(false) }
    var focusDraft by remember { mutableStateOf("Mehr Rücken, Schultern & Trizeps") }
    var showCardioDialog by remember { mutableStateOf(false) }
    var showSplitPicker by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var quickPhotoPickTemplate by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    val scheduleCfg by WorkoutScheduleManager.scheduleState.collectAsState()

    val splitTemplates = templates.filter { it.splitType == activeSplit }
    val days = splitTemplates.map { it.dayCode to it.dayTitle }.distinct().sortedBy { it.first }
    val preferred = WorkoutScheduleManager.assignedDayForWeekday(currentDate.dayOfWeek.value,scheduleCfg,days)?.first ?: days.firstOrNull()?.first
    val expandedDays = remember(activeSplit, days, preferred) {
        mutableStateMapOf<String, Boolean>().apply {
            days.forEach { (code, _) -> put(code, code == preferred) }
        }
    }


    var swapTargetTemplate by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var editTemplateTarget by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var warmupTarget by remember { mutableStateOf<Pair<String, Pair<Float, String>>?>(null) }
    var infoAndChartTarget by remember { mutableStateOf<WorkoutTemplateEntity?>(null) }
    var editSetTarget by remember { mutableStateOf<WorkoutSetEntity?>(null) }
    var addExerciseDayTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showCreateCustomExercise by remember { mutableStateOf(false) }

    val todayStr = currentDate.toString()
    val cutoff7 = LocalDate.now().minusDays(6).toString()
    val weekCardio = cardioLogs.filter { it.date >= cutoff7 }
    val weekCardioMin = weekCardio.sumOf { it.durationMinutes }
    val weekCardioKcal = weekCardio.sumOf { it.caloriesBurned }

    if (showFocusOnboarding && session == null) {
        AlertDialog(
            onDismissRequest = {
                prefs.edit().putBoolean("asked_muscle_focus", true).apply()
                showFocusOnboarding = false
            },
            containerColor = CardBg,
            title = { Text("Muskel-Fokus festlegen", color = AccentGreen) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Welche Muskeln möchtest du stärker trainieren? Du siehst alle Änderungen vor dem Speichern.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selectableFocusMuscles) { m ->
                            val isSel = m in chosenFocusSet
                            FilterChip(
                                selected = isSel,
                                onClick = { if (isSel) chosenFocusSet.remove(m) else chosenFocusSet.add(m) },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    prefs.edit().putBoolean("asked_muscle_focus", true).apply()
                    showFocusOnboarding = false
                    if (chosenFocusSet.isNotEmpty()) {
                        focusDraft = "Mehr " + chosenFocusSet.joinToString(", ")
                        showAiCoachDialog = true
                    }
                }) { Text("Volumen anpassen") }
            },
            dismissButton = {
                TextButton(onClick = {
                    prefs.edit().putBoolean("asked_muscle_focus", true).apply()
                    showFocusOnboarding = false
                }) { Text("Später") }
            }
        )
    }

    if (showSplitPicker) {
        SplitPickerDialog(
            currentSplitCode = activeSplit,
            onSelectSplit = { code ->
                vm.setActiveSplit(code)
                showSplitPicker = false
            },
            onDismiss = { showSplitPicker = false }
        )
    }

    if (showScheduleDialog) {
        TrainingScheduleDialog(
            activeSplitCode = activeSplit,
            splitTemplates = templates,
            onDismiss = { showScheduleDialog = false }
        )
    }

    quickPhotoPickTemplate?.let { target ->
        ExercisePhotoPicker(target.exerciseName, target.muscleGroup) { quickPhotoPickTemplate = null }
    }

    if (showCardioDialog) {
        val presets = listOf(
            CardioQuickPreset("Incline Walk", 7.2f, true),
            CardioQuickPreset("Laufen", 11.0f, true),
            CardioQuickPreset("Stairmaster", 9.5f, false),
            CardioQuickPreset("Radfahren", 8.5f, true),
            CardioQuickPreset("Rudergerät", 9.8f, true),
            CardioQuickPreset("HIIT", 12.0f, false)
        )
        var selPreset by remember { mutableStateOf(presets.first()) }
        var minStr by remember { mutableStateOf("25") }
        var distStr by remember { mutableStateOf("2.5") }
        val weightFactor = (profile.weightKg / 80f).coerceIn(0.6f, 1.6f)
        val estKcal = ((minStr.toIntOrNull() ?: 0) * selPreset.kcalPerMinPer80Kg * weightFactor).roundToInt()

        AlertDialog(
            onDismissRequest = { showCardioDialog = false },
            containerColor = CardBg,
            title = { Text("Cardio loggen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { p ->
                            ApexPillChip(label = p.name, selected = selPreset.name == p.name, onClick = { selPreset = p })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("Minuten") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        if (selPreset.usesDistance) {
                            OutlinedTextField(value = distStr, onValueChange = { distStr = it }, label = { Text("km") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }
                    Text("Geschätzter Verbrauch: $estKcal kcal", style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val m = minStr.toIntOrNull() ?: 0
                    if (m > 0) {
                        vm.logCardio(selPreset.name, m, if (selPreset.usesDistance) distStr.replace(",", ".").toFloatOrNull() ?: 0f else 0f, estKcal, 0, "")
                        showCardioDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showCardioDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showAiCoachDialog) {
        var focusPrompt by remember { mutableStateOf(focusDraft) }
        val plan: AiTrainingCoachPlan = remember(splitTemplates, focusPrompt) {
            AiTrainingCoachEngine.analyzeSplit(splitTemplates, focusPrompt)
        }
        AlertDialog(
            onDismissRequest = { showAiCoachDialog = false },
            containerColor = CardBg,
            title = { Text("Fokus anpassen", color = AccentGreen) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = focusPrompt,
                        onValueChange = { focusPrompt = it },
                        label = { Text("Fokus-Muskelgruppen") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(plan.summaryHeadline, fontWeight = FontWeight.Bold, color = AccentBlue, style = MaterialTheme.typography.labelLarge)
                            Text(plan.analysisText, style = MaterialTheme.typography.bodySmall)
                            plan.proposedChanges.forEach { chg ->
                                Text(chg, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.applyAiTrainingCoachPlan(focusPrompt)
                    showAiCoachDialog = false
                }) { Text("Anwenden") }
            },
            dismissButton = { TextButton(onClick = { showAiCoachDialog = false }) { Text("Schließen") } }
        )
    }

    infoAndChartTarget?.let { tmpl ->
        val entry = catalog.firstOrNull { it.name.equals(tmpl.exerciseName, ignoreCase = true) }
        val history = allSets.filter { it.exerciseName == tmpl.exerciseName }
        val chartPoints = remember(history, tmpl.unit) { ProgressAnalytics.exercise1RMHistory(history, tmpl.unit) }
        val setup = tmpl.setupNote.ifBlank { entry?.setupNote.orEmpty() }
        val instructions = entry?.instructions.orEmpty().takeUnless {
            it == SeedData.defaultInstructionsFor(tmpl.exerciseName, tmpl.muscleGroup)
        }.orEmpty()
        if (quickPhotoPickTemplate == null) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { infoAndChartTarget = null },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(shape = RoundedCornerShape(22.dp), color = CardBg, modifier = Modifier
                    .padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().heightIn(max = 720.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tmpl.exerciseName, style = MaterialTheme.typography.titleLarge)
                                Text(tmpl.muscleGroup, style = MaterialTheme.typography.bodyMedium, color = MutedText)
                            }
                            IconButton(onClick = { infoAndChartTarget = null }) { Icon(Icons.Default.Close, "Schließen") }
                        }
                        Spacer(Modifier.height(16.dp))
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExerciseGuide(tmpl.exerciseName) { quickPhotoPickTemplate = tmpl }
                            if (setup.isNotBlank()) Text(setup, style = MaterialTheme.typography.bodyMedium)
                            if (instructions.isNotBlank()) Text(instructions, style = MaterialTheme.typography.bodyMedium)
                            if (chartPoints.isNotEmpty()) {
                                HorizontalDivider(color = CardBorder)
                                Text("Kraftverlauf · 1RM in ${tmpl.unit}", style = MaterialTheme.typography.titleSmall)
                                ApexLineChart(values = chartPoints.map { it.estimated1RM },
                                    labels = chartPoints.map { it.date.takeLast(5) }, lineColor = AccentGreen, unitSuffix = tmpl.unit)
                            }
                        }
                    }
                }
            }
        }
    }

    editSetTarget?.let { s ->
        var wStr by remember(s) { mutableStateOf(s.weight.toString()) }
        var rStr by remember(s) { mutableStateOf(s.reps.toString()) }
        var rirStr by remember(s) { mutableStateOf(s.rir.toString()) }
        AlertDialog(
            onDismissRequest = { editSetTarget = null },
            containerColor = CardBg,
            title = { Text("Satz ${s.setNumber} bearbeiten") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wStr, onValueChange = { wStr = it }, label = { Text(s.unit) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rStr, onValueChange = { rStr = it }, label = { Text("Wdh.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.9f))
                    OutlinedTextField(value = rirStr, onValueChange = { rirStr = it }, label = { Text("RIR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newW = wStr.replace(",", ".").toFloatOrNull() ?: return@Button
                    val newR = rStr.toIntOrNull() ?: return@Button
                    val newRir = rirStr.toIntOrNull() ?: return@Button
                    if (newW !in 0f..3000f || newR !in 1..999 || newRir !in 0..10) return@Button
                    vm.updateWorkoutSet(s.copy(weight = newW, reps = newR, rir = newRir))
                    editSetTarget = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editSetTarget = null }) { Text("Abbrechen") } }
        )
    }

    // Übung tauschen: Unterstützt deutsche UND englische Suche (z. B. "leg extension" -> Beinstrecker) über alle Muskeln
    swapTargetTemplate?.let { tmpl ->
        var chosenMuscle by remember(tmpl) { mutableStateOf(tmpl.muscleGroup) }
        var searchInSwap by remember { mutableStateOf("") }
        val candidates = if (searchInSwap.isNotBlank()) {
            catalog.filter { matchesExerciseSearch(it, searchInSwap) }
        } else {
            catalog.filter { it.muscleGroup.equals(chosenMuscle, ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = { swapTargetTemplate = null },
            containerColor = CardBg,
            title = { Text("Übung tauschen (${candidates.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Aktuell: ${tmpl.exerciseName} (${tmpl.muscleGroup}). Muskel wählen oder auf Deutsch/Englisch suchen:", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SeedData.allMuscleGroups) { m ->
                            FilterChip(selected = chosenMuscle == m && searchInSwap.isBlank(), onClick = {
                                chosenMuscle = m
                                searchInSwap = ""
                            }, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = searchInSwap,
                        onValueChange = { searchInSwap = it },
                        label = { Text("Suche (z. B. Leg Extension, Beinstrecker)...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 310.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.id }) { alt ->
                            McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                vm.swapExerciseInTemplate(tmpl, alt)
                                swapTargetTemplate = null
                            }) {
                                Row(Modifier.padding(8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ExerciseThumbnail(alt.name, Modifier.width(78.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(alt.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${alt.muscleGroup} • ${alt.equipment}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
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

    editTemplateTarget?.let { tmpl ->
        var setsStr by remember(tmpl) { mutableStateOf(tmpl.targetSets.toString()) }
        var minStr by remember(tmpl) { mutableStateOf(tmpl.repMin.toString()) }
        var maxStr by remember(tmpl) { mutableStateOf(tmpl.repMax.toString()) }
        var noteText by remember(tmpl) { mutableStateOf(tmpl.setupNote) }
        var rest by remember(tmpl) { mutableStateOf(tmpl.restSeconds.toString()) }
        AlertDialog(
            onDismissRequest = { editTemplateTarget = null },
            containerColor = CardBg,
            title = { Text("Sätze & Ziel: ${tmpl.exerciseName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = setsStr, onValueChange = { setsStr = it }, label = { Text("Sätze") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxStr, onValueChange = { maxStr = it }, label = { Text("Max") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Notiz") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(rest,{rest=it},label={Text("Pause in Sekunden · 0 bis 600")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                }
            },
            confirmButton = {
                Button(onClick = {
                    val lo=(minStr.toIntOrNull() ?: tmpl.repMin).coerceIn(1,30)
                    vm.training.arrange(listOf(tmpl.copy(targetSets=(setsStr.toIntOrNull() ?: tmpl.targetSets).coerceIn(1,8),
                        repMin=lo,repMax=(maxStr.toIntOrNull() ?: tmpl.repMax).coerceIn(lo,35),
                        setupNote=noteText.trim(),restSeconds=(rest.toIntOrNull() ?: tmpl.restSeconds).coerceIn(0,600))))
                    editTemplateTarget = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editTemplateTarget = null }) { Text("Abbrechen") } }
        )
    }

    warmupTarget?.let { (exName, weightAndUnit) ->
        val warmups = WarmupCalculator.generate(weightAndUnit.first, weightAndUnit.second)
        AlertDialog(
            onDismissRequest = { warmupTarget = null },
            containerColor = CardBg,
            title = { Text("Aufwärmen: $exName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    warmups.forEach { w ->
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(w.label, fontWeight = FontWeight.SemiBold)
                                Text("${w.weight} ${w.unit} × ${w.reps}", color = AccentGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { warmupTarget = null }) { Text("OK") } }
        )
    }

    // Übung hinzufügen: Ebenfalls mit Deutsch/Englisch-Suche über alle Muskeln
    addExerciseDayTarget?.let { (dayCode, dayTitle) ->
        var search by remember { mutableStateOf("") }
        var muscleFilter by remember { mutableStateOf(SeedData.allMuscleGroups.first()) }
        val filtered = if (search.isNotBlank()) {
            catalog.filter { matchesExerciseSearch(it, search) }
        } else {
            catalog.filter { it.muscleGroup.equals(muscleFilter, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { addExerciseDayTarget = null },
            containerColor = CardBg,
            title = { Text("Übung zu $dayTitle (${filtered.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Suche (z. B. Leg Extension, Beinstrecker)...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SeedData.allMuscleGroups) { m ->
                            FilterChip(selected = muscleFilter == m && search.isBlank(), onClick = {
                                muscleFilter = m
                                search = ""
                            }, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.id }) { ex ->
                            McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                vm.addExerciseToSplitDay(activeSplit, dayCode, dayTitle, ex)
                                addExerciseDayTarget = null
                            }) {
                                Row(Modifier.padding(8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ExerciseThumbnail(ex.name, Modifier.width(78.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(ex.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${ex.muscleGroup} • ${ex.equipment}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    customDay = dayCode to dayTitle
                    addExerciseDayTarget = null
                    showCreateCustomExercise = true
                }) { Text("+ Eigene") }
            },
            dismissButton = { TextButton(onClick = { addExerciseDayTarget = null }) { Text("Schließen") } }
        )
    }

    if (showCreateCustomExercise) {
        var name by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf(SeedData.allMuscleGroups.first()) }
        var equip by remember { mutableStateOf("Maschine") }
        var unit by remember { mutableStateOf("kg") }
        val targetDay = customDay ?: days.firstOrNull() ?: ("1" to "Tag 1")

        AlertDialog(
            onDismissRequest = { showCreateCustomExercise = false },
            containerColor = CardBg,
            title = { Text("Eigene Übung") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Übungsname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SeedData.allMuscleGroups) { m -> ApexPillChip(label = m, selected = muscle == m, onClick = { muscle = m }) }
                    }
                    OutlinedTextField(value = equip, onValueChange = { equip = it }, label = { Text("Gerät") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApexPillChip(label = "kg", selected = unit == "kg", onClick = { unit = "kg" })
                        ApexPillChip(label = "lbs", selected = unit == "lbs", onClick = { unit = "lbs" })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        vm.createCustomExercise(name, muscle, equip, unit, "", "", Triple(activeSplit, targetDay.first, targetDay.second))
                        showCreateCustomExercise = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showCreateCustomExercise = false }) { Text("Abbrechen") } }
        )
    }

    val running = session
    if (running != null) {
        LiveWorkout(vm,running,allSets,catalog,restTimer,{editSetTarget=it},{infoAndChartTarget=it},
            { t,w -> warmupTarget=t.exerciseName to (w to t.unit) })
        return
    }
    LazyColumn(contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            var options by remember { mutableStateOf(false) }
            val split = SplitPresetCatalog.findByCode(activeSplit)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Training", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(split.title, style = MaterialTheme.typography.bodyMedium, color = MutedText)
                }
                Box {
                    IconButton(onClick = { options = true }) { Icon(Icons.Default.Tune, "Training anpassen") }
                    DropdownMenu(expanded = options, onDismissRequest = { options = false }) {
                        DropdownMenuItem(text = { Text("Split wechseln") },
                            onClick = { options = false; showSplitPicker = true })
                        DropdownMenuItem(text = { Text("Muskelgruppen anpassen") },
                            onClick = { options = false; showAiCoachDialog = true })
                        DropdownMenuItem(text = { Text("Trainingstage & Erinnerung") },
                            onClick = { options = false; showScheduleDialog = true })
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable { showScheduleDialog = true }.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (scheduleCfg.eveningReminderEnabled) Icons.Default.NotificationsActive else Icons.Default.CalendarToday,
                        "Trainingswoche", Modifier.size(18.dp), tint = MutedText)
                    Text(if (days.size != scheduleCfg.trainingDays.size) "${days.size} Trainingstage wählen" else scheduleCfg.daysSummary(),
                        color = if (days.size != scheduleCfg.trainingDays.size) AccentAmber else OnBgColor,
                        style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = { showCardioDialog = true }) { Text("+ Cardio") }
            }
        }
        if (canUndo) item { TextButton(onClick = { vm.undoPlan() }) { Text("Planänderung zurücknehmen") } }

        items(days, key = { it.first }) { (dayCode, dayTitle) ->
            val dayExercises = splitTemplates.filter { it.dayCode == dayCode }
            val isExpanded = expandedDays[dayCode] ?: false
            val totalDaySets = dayExercises.sumOf { it.targetSets }
            val assignedWeekdays = scheduleCfg.trainingDays.sorted().filter { wd ->
                WorkoutScheduleManager.assignedDayForWeekday(wd, scheduleCfg, days)?.first == dayCode
            }

            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { expandedDays[dayCode] = !isExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(dayTitle, style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            if (assignedWeekdays.isNotEmpty()) {
                                Text(assignedWeekdays.joinToString(" · ") { WorkoutScheduleManager.dayShortName(it) },
                                    style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                            }
                            Text("${dayExercises.size} Übungen · $totalDaySets Sätze", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Aufklappen",
                            tint = if (isExpanded) AccentGreen else MutedText
                        )
                    }

                    if (isExpanded) {
                        Button(onClick={vm.training.begin(dayExercises)},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                            Icon(Icons.Default.PlayArrow,null)
                            Text("Einheit starten")
                        }
                        dayExercises.forEach { ex ->
                            key(ex.id) {
                                val history = allSets.filter { it.exerciseName == ex.exerciseName }
                                val todaySets = history.filter {
                                    it.date == todayStr && it.dayCode == ex.dayCode && it.splitType == ex.splitType
                                }.sortedBy { it.setNumber }
                                val advice = remember(history, ex) { ProgressiveOverloadEngine.evaluate(ex, history) }
                                val partner = WorkoutRules.partner(dayExercises, ex)
                                var menu by remember { mutableStateOf(false) }
                                HorizontalDivider(color = CardBorder)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Row(Modifier.weight(1f).clickable(onClickLabel = "Ausführung und Verlauf") {
                                        infoAndChartTarget = ex
                                    }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ExerciseThumbnail(ex.exerciseName)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(ex.exerciseName, style = MaterialTheme.typography.titleSmall)
                                            Text("${ex.targetSets} × ${ex.repMin}–${ex.repMax}  ·  ${ex.restSeconds} s Pause",
                                                style = MaterialTheme.typography.bodySmall, color = MutedText)
                                            if (partner != null) Text("Mit ${partner.exerciseName}",
                                                style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                            if (ProgressAnalytics.isCurrentPR(history, todayStr, ex.unit)) {
                                                Text("Neuer Bestwert", color = AccentGreen, style = MaterialTheme.typography.labelMedium)
                                            } else if (advice.suggestedWeight > 0) {
                                                Text("Ziel  ${compact(advice.suggestedWeight)} ${ex.unit} × ${advice.suggestedReps}",
                                                    style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                                            }
                                        }
                                    }
                                    Box {
                                        IconButton(onClick = { menu = true }) {
                                            Icon(Icons.Default.MoreVert, "${ex.exerciseName} bearbeiten", tint = MutedText)
                                        }
                                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                            @Composable fun Option(label: String, action: () -> Unit) {
                                                DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; action() })
                                            }
                                            Option("Ausführung & Verlauf") { infoAndChartTarget = ex }
                                            Option("Foto ändern") { quickPhotoPickTemplate = ex }
                                            Option("Sätze & Pause") { editTemplateTarget = ex }
                                            Option("Übung tauschen") { swapTargetTemplate = ex }
                                            Option("Aufwärmen") { warmupTarget = ex.exerciseName to (advice.suggestedWeight to ex.unit) }
                                            Option(if (ex.unit == "kg") "Auf lbs umstellen" else "Auf kg umstellen") { vm.toggleExerciseUnit(ex) }
                                            Option("Aus dem Plan entfernen") { deleting = ex }
                                        }
                                    }
                                }
                                if (todaySets.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                                    todaySets.forEach { s ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "Satz ${s.setNumber} · ${s.weight} ${s.unit} × ${s.reps} (RIR ${s.rir})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = OnBgColor
                                            )
                                            Row {
                                                IconButton(onClick = { editSetTarget = s }, modifier = Modifier.size(26.dp)) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = MutedText)
                                                }
                                                IconButton(onClick = { vm.deleteWorkoutSet(s) }, modifier = Modifier.size(36.dp)) {
                                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = MutedText)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            TextButton(onClick={addExerciseDayTarget=dayCode to dayTitle}) { Text("+ Übung") }
                            TextButton(onClick={arrangeRows=dayExercises}) { Text("Sortieren & Supersätze") }
                        }
                    }
                }
            }
        }
        // Cardio
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Cardio · 7 Tage", style = MaterialTheme.typography.titleSmall, color = OnBgColor)
                            Text("$weekCardioMin Min. · $weekCardioKcal kcal", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        FilledTonalButton(onClick = { showCardioDialog = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cardio", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    if (cardioLogs.isNotEmpty()) {
                        val lastCardio = cardioLogs.first()
                        HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Zuletzt: ${lastCardio.activityType} · ${lastCardio.durationMinutes} Min. (${lastCardio.date})", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            IconButton(onClick = { vm.deleteCardio(lastCardio) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = MutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}
