package com.apexfit.app

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import com.apexfit.app.domain.WorkoutRules
import com.apexfit.app.domain.AiTrainingCoachEngine
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleManager
import com.apexfit.app.health.HealthSummary
import com.apexfit.app.network.AppUpdateInfo
import com.apexfit.app.network.AppUpdateManager
import com.apexfit.app.network.NutritionAiService
import com.apexfit.app.network.UpdateCheckOutcome
import com.apexfit.app.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApexThemeState.init(this)
        NutritionAiService.initApiKey(this)
        WorkoutScheduleManager.init(this)

        setContent {
            val palette = ApexThemeState.current
            val darkColors = darkColorScheme(
                primary = palette.accentGreen,
                onPrimary = Color(0xFF09090C),
                secondary = palette.accentBlue,
                onSecondary = Color(0xFF09090C),
                secondaryContainer = palette.surfaceAlt,
                onSecondaryContainer = palette.onBg,
                primaryContainer = palette.accentGreen.copy(alpha = .14f),
                onPrimaryContainer = palette.accentGreen,
                background = palette.darkBg,
                surface = palette.cardBg,
                surfaceVariant = palette.surfaceAlt,
                outline = palette.cardBorder.copy(alpha = 0.65f),
                onBackground = palette.onBg,
                onSurface = palette.onBg,
                onSurfaceVariant = palette.mutedText
            )
            MaterialTheme(
                colorScheme = darkColors,
                shapes = McShapes,
                typography = McTypography
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = DarkBg) {
                    ApexFitApp()
                }
            }
        }
    }
}

private data class LocalSplitProposal(
    val newSplitCode: String?,
    val focusPrompt: String?,
    val summaryLabel: String
)

private fun detectLocalSplitProposal(userText: String): LocalSplitProposal? {
    val lower = userText.lowercase()
    val detectedSplit: String? = when {
        lower.contains("ober unter ober unter") || lower.contains("ok/uk") || lower.contains("ok uk") ||
            ((lower.contains("upper") || lower.contains("ober")) && (lower.contains("4") || lower.contains("vier"))) -> "UL_4X"
        lower.contains("6 tage") || lower.contains("6x") || lower.contains("2x ppl") -> "PPL_6X"
        lower.contains("5 tage") || lower.contains("5x") || lower.contains("ppl ul") -> "PPL_UL_5X"
        lower.contains("2 tage") || lower.contains("2x gk") || lower.contains("2x ganz") -> "GK_2X"
        lower.contains("ppl") || lower.contains("push pull legs") -> "PPL"
        lower.contains("3x") || lower.contains("ganzkörper") || lower.contains("ganzkoerper") -> "GK_3X"
        lower.contains("upper") || lower.contains("lower") || lower.contains("ul_gk") -> "UL_GK"
        lower.contains("pp_gk") || lower.contains("push / pull / gk") -> "PP_GK"
        else -> null
    }
    val hasFocus = lower.contains("trizeps") || lower.contains("rücken") || lower.contains("ruecken") ||
        lower.contains("schulter") || lower.contains("bizeps") || lower.contains("unterarm") ||
        lower.contains("quad") || lower.contains("weniger") || lower.contains("mehr") || lower.contains("satz")

    if (detectedSplit == null && !hasFocus) return null
    val splitLabel = detectedSplit?.let { SplitPresetCatalog.displayNameFor(it) } ?: "Aktueller Split"
    val summary = if (detectedSplit != null && hasFocus) "Auf $splitLabel wechseln & Fokus anwenden"
    else if (detectedSplit != null) "Split auf $splitLabel wechseln"
    else "Satzvolumen auf Wunsch-Fokus anpassen"
    return LocalSplitProposal(detectedSplit, if (hasFocus) userText else null, summary)
}

private data class MiniChatMessage(
    val role: String,
    val fullText: String,
    val splitAction: LocalSplitProposal? = null,
    val animateTyping: Boolean = false
)

@Composable
private fun SmoothAssistantBubble(
    text: String,
    animateTyping: Boolean,
    splitAction: LocalSplitProposal?,
    onApplySplitProposal: (LocalSplitProposal) -> Unit
) {
    var visibleCount by remember(text, animateTyping) { mutableIntStateOf(if (animateTyping) 1 else text.length) }
    LaunchedEffect(text, animateTyping) {
        if (animateTyping) {
            visibleCount = 1
            while (visibleCount < text.length) {
                delay(14L)
                visibleCount = (visibleCount + 4).coerceAtMost(text.length)
            }
        } else visibleCount = text.length
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBg,
        border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Apex Coach", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AccentGreen)
            Text(text.take(visibleCount), style = MaterialTheme.typography.bodyMedium, color = OnBgColor)
            if (visibleCount >= text.length && splitAction != null) {
                FilledTonalButton(onClick = { onApplySplitProposal(splitAction) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(splitAction.summaryLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MiniGeminiDialog(
    profile: UserProfileEntity,
    todayKcal: Int,
    todayProteinG: Float,
    todayCaffeineMg: Int,
    healthSummary: HealthSummary,
    report: String,
    onApplySplitProposal: (LocalSplitProposal) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var hasLiveKey by remember { mutableStateOf(NutritionAiService.hasActiveApiKey()) }
    var showKeyDialog by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            MiniChatMessage(
                role = "assistant",
                fullText = if (NutritionAiService.hasActiveApiKey()) {
                    "Hey! Schreib mir ganz normal – egal ob wir deinen Split umbauen, übers Training quatschen oder deine Makros checken."
                } else {
                    "Hey! Aktuell fehlt noch dein Gemini API-Key. Tippe oben rechts auf das Schlüssel-Symbol, füge deinen kostenlosen Key von aistudio.google.com/apikey ein und wir können ganz normal live chatten."
                }
            )
        )
    }

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    var share by remember { mutableStateOf(false) }
    val contextSummary = if (share) {
        "Split ${profile.activeSplit}, Gewicht ${profile.weightKg} kg, Ziel ${profile.targetCalories} kcal. Heute $todayKcal kcal, ${todayProteinG.roundToInt()} g Protein, $todayCaffeineMg mg Koffein. " +
            "Schlaf ${healthSummary.lastSleepHours ?: "unbekannt"}. $report"
    } else "Keine persönlichen Daten freigegeben. Keine Werte erfinden."

    fun sendQuestion(rawQuestion: String) {
        val q = rawQuestion.trim()
        if (q.isEmpty() || isThinking) return
        messages.add(MiniChatMessage("user", q))
        inputText = ""
        isThinking = true
        val proposal = detectLocalSplitProposal(q)
        val history = messages.dropLast(1).map { it.role to it.fullText }
        scope.launch {
            val replyText = NutritionAiService.askFitnessCoachAssistant(q, contextSummary, history)
            share = false
            messages.add(MiniChatMessage("assistant", replyText, proposal, animateTyping = true))
            isThinking = false
        }
    }

    if (showKeyDialog) {
        var keyDraft by remember { mutableStateOf(NutritionAiService.effectiveApiKey()) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Gemini API-Key", color = AccentGreen) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Hol dir deinen kostenlosen Schlüssel auf aistudio.google.com/apikey und füge ihn hier ein. Danach funktionieren Live-Chat und Foto-Mahlzeiten direkt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("API-Key") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    NutritionAiService.saveUserApiKey(context, keyDraft)
                    hasLiveKey = NutritionAiService.hasActiveApiKey()
                    showKeyDialog = false
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showKeyDialog = false }) { Text("Abbrechen") } }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            shape = RoundedCornerShape(22.dp),
            color = DarkBg,
            border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.5f))
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("COACH", fontWeight = FontWeight.Bold, color = AccentGreen)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (hasLiveKey) AccentGreen.copy(alpha = 0.16f) else AccentAmber.copy(alpha = 0.16f),
                            modifier = Modifier.clickable { showKeyDialog = true }
                        ) {
                            Text(
                                text = if (hasLiveKey) "Live KI" else "Key fehlt",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasLiveKey) AccentGreen else AccentAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showKeyDialog = true }) {
                            Icon(Icons.Default.Key, contentDescription = "API-Key", tint = AccentBlue)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Schließen", tint = OnBgColor)
                        }
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.35f))
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(checked=share,onCheckedChange={share=it})
                    Text("Trainingsverlauf, Körpergewicht, Schlaf und Ernährung für diese Anfrage mit Gemini teilen",style=MaterialTheme.typography.bodySmall,modifier=Modifier.weight(1f))
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        if (msg.role == "user") {
                            Surface(shape = RoundedCornerShape(16.dp), color = SurfaceAlt, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Du", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AccentBlue)
                                    Text(msg.fullText, style = MaterialTheme.typography.bodyMedium, color = OnBgColor)
                                }
                            }
                        } else {
                            SmoothAssistantBubble(msg.fullText, msg.animateTyping, msg.splitAction, onApplySplitProposal)
                        }
                    }
                    if (isThinking) item { Text("Schreibt...", style = MaterialTheme.typography.bodySmall, color = MutedText, modifier = Modifier.padding(4.dp)) }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Schreib mir einfach...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendQuestion(inputText) }),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = { sendQuestion(inputText) },
                        enabled = inputText.isNotBlank() && !isThinking,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Senden")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApexFitApp(vm: ApexViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onboardingPrefs = remember { context.getSharedPreferences("apex_first_start_v40", Context.MODE_PRIVATE) }
    var showFirstStartDialog by remember { mutableStateOf(!onboardingPrefs.getBoolean("perms_asked", false)) }
    var showInitialSplitSetup by remember {
        mutableStateOf(
            onboardingPrefs.getBoolean("perms_asked", false) &&
                !onboardingPrefs.getBoolean("split_setup_v412_done", false)
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshHealthConnect()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<LocalSplitProposal?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSplitPickerDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showMiniGemini by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateOutcome by remember { mutableStateOf<UpdateCheckOutcome?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateErrorMsg by remember { mutableStateOf<String?>(null) }
    val appScope = rememberCoroutineScope()

    fun runUpdateCheck(openDialogOnResult: Boolean) {
        if (isCheckingUpdate) return
        appScope.launch {
            isCheckingUpdate = true
            updateErrorMsg = null
            val res = AppUpdateManager.checkForUpdate(context)
            updateOutcome = res
            if (res is UpdateCheckOutcome.Ready && res.info.isUpdateAvailable) {
                availableUpdate = res.info
                showUpdateDialog = true
            } else if (openDialogOnResult) {
                showUpdateDialog = true
            }
            isCheckingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        delay(1200L)
        runUpdateCheck(openDialogOnResult = false)
    }

    val profile by vm.profile.collectAsState()
    val selectedDate by vm.selectedNutritionDate.collectAsState()
    val todayFoodLogs by vm.todayFoodLogs.collectAsState()
    val recentFoodLogs by vm.recentFoodLogs.collectAsState()
    val selectedDateFoodLogs by vm.selectedDateFoodLogs.collectAsState()
    val selectedDateWaterLogs by vm.selectedDateWaterLogs.collectAsState()
    val selectedDateCaffeineLogs by vm.selectedDateCaffeineLogs.collectAsState()
    val selectedDateSuppChecks by vm.selectedDateSupplementChecks.collectAsState()
    val todayWaterLogs by vm.todayWaterLogs.collectAsState()
    val todayCaffeineLogs by vm.todayCaffeineLogs.collectAsState()
    val savedFoods by vm.savedFoods.collectAsState()
    val comboMeals by vm.comboMeals.collectAsState()
    val recipes by vm.recipes.collectAsState()
    val shoppingList by vm.shoppingList.collectAsState()
    val templates by vm.workoutTemplates.collectAsState()
    val catalog by vm.exerciseCatalog.collectAsState()
    val allSets by vm.allWorkoutSets.collectAsState()
    val cardioLogs by vm.cardioLogs.collectAsState()
    val weightLogs by vm.weightLogs.collectAsState()
    val supplements by vm.supplements.collectAsState()
    val dayExceptions by vm.dayExceptions.collectAsState()
    val healthSummary by vm.healthSummary.collectAsState()
    val restTimer by vm.restTimer.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val session by vm.training.active.collectAsState()
    val schedule by WorkoutScheduleManager.scheduleState.collectAsState()
    val today by vm.today.collectAsState()
    val dayProfile = WorkoutRules.goalForDay(profile,schedule.trainingDays,today)
    val result by vm.training.recap.collectAsState()
    result?.let { summary ->
        AlertDialog(onDismissRequest={vm.training.recap.value=null},containerColor=CardBg,
            title={Text("Training geschafft",color=AccentGreen)},text={
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Kicker(summary.title)
                    Text(elapsed(summary.seconds),fontSize=34.sp,fontWeight=FontWeight.Bold)
                    Text("${summary.sets} Sätze  ·  ${summary.reps} Wiederholungen")
                    Text("${summary.kg.roundToInt()} kg Trainingsvolumen")
                    Text("${summary.records} neue Gewichtsrekorde",color=AccentGreen)
                }
            },confirmButton={Button(onClick={vm.training.recap.value=null;selectedTab=3}){Text("Fortschritt ansehen")}},
            dismissButton={TextButton(onClick={vm.training.recap.value=null;selectedTab=0}){Text("Fertig")}})
    }
    pending?.let { p ->
        val split = p.newSplitCode ?: profile.activeSplit
        val report = AiTrainingCoachEngine.analyzeSplit(templates.filter { it.splitType==split },p.focusPrompt.orEmpty())
        AlertDialog(onDismissRequest={pending=null},containerColor=CardBg,title={Text("Planänderung prüfen")},text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(SplitPresetCatalog.displayNameFor(split),color=AccentGreen)
                Text(report.analysisText)
                if (report.focusMuscles.isNotEmpty() || report.deprioritizedMuscles.isNotEmpty()) report.proposedChanges.forEach { Text(it) }
                Text("Du kannst die letzte Änderung im Trainingsplan zurücknehmen.",color=MutedText)
            }
        },confirmButton={Button(onClick={vm.applyPlan(split,p.focusPrompt.orEmpty());pending=null;showMiniGemini=false}){Text("Übernehmen")}},
            dismissButton={TextButton(onClick={pending=null}){Text("Abbrechen")}})
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { snackbarHostState.showSnackbar(it); vm.clearBanner() }
    }

    val multiPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    val healthPermLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refreshHealthConnect()
    }

    if (showFirstStartDialog) {
        var onboardingSplit by remember(profile.activeSplit) { mutableStateOf(profile.activeSplit) }
        AlertDialog(
            onDismissRequest = {
                onboardingPrefs.edit()
                    .putBoolean("perms_asked", true)
                    .putBoolean("split_setup_v412_done", true)
                    .apply()
                showFirstStartDialog = false
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = CardBg,
            title = { Text("Willkommen bei APEX FIT", color = AccentGreen, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "1. Wähle deinen Trainings-Split (jederzeit in den Einstellungen änderbar):",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnBgColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(SplitPresetCatalog.allSplits, key = { it.code }) { opt ->
                            val isSel = onboardingSplit == opt.code
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) AccentGreen.copy(alpha = 0.16f) else SurfaceAlt,
                                border = BorderStroke(
                                    if (isSel) 2.dp else 1.dp,
                                    if (isSel) AccentGreen else CardBorder.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.fillMaxWidth().clickable { onboardingSplit = opt.code }
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            opt.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSel) AccentGreen else OnBgColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            "${opt.daysPerWeek}T",
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AccentBlue
                                        )
                                    }
                                    Text(opt.dayPreview, style = MaterialTheme.typography.labelSmall, color = MutedText)
                                }
                            }
                        }
                    }
                    Text(
                        "2. Erlaube Kamera & Health Connect für Mahlzeiten-Scans und automatische Fitdays-Körperdaten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.setActiveSplit(onboardingSplit)
                    WorkoutScheduleManager.useSuggestedDays(context,onboardingSplit)
                    onboardingPrefs.edit()
                        .putBoolean("perms_asked", true)
                        .putBoolean("split_setup_v412_done", true)
                        .apply()
                    showFirstStartDialog = false
                    val perms = buildList {
                        add(Manifest.permission.CAMERA)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                    }.toTypedArray()
                    multiPermLauncher.launch(perms)
                    if (healthSummary.isAvailable && !healthSummary.hasPermissions) {
                        healthPermLauncher.launch(vm.healthManager.requiredPermissions)
                    }
                }) { Text("Starten & Verbinden") }
            },
            dismissButton = {
                TextButton(onClick = {
                    vm.setActiveSplit(onboardingSplit)
                    WorkoutScheduleManager.useSuggestedDays(context,onboardingSplit)
                    onboardingPrefs.edit()
                        .putBoolean("perms_asked", true)
                        .putBoolean("split_setup_v412_done", true)
                        .apply()
                    showFirstStartDialog = false
                }) { Text("Nur Split speichern") }
            }
        )
    }

    if (showInitialSplitSetup && !showFirstStartDialog) {
        SplitPickerDialog(
            currentSplitCode = profile.activeSplit,
            title = "Dein Trainings-Split",
            subtitle = "Neu: Wähle jetzt aus 2 bis 6 Tagen (z. B. Ober / Unter / Ober / Unter). Später jederzeit oben über das Zahnrad oder im Training änderbar.",
            confirmLabel = "Übernehmen",
            dismissLabel = "Später",
            onSelectSplit = { code ->
                vm.setActiveSplit(code)
                onboardingPrefs.edit().putBoolean("split_setup_v412_done", true).apply()
                showInitialSplitSetup = false
            },
            onDismiss = {
                onboardingPrefs.edit().putBoolean("split_setup_v412_done", true).apply()
                showInitialSplitSetup = false
            }
        )
    }

    if (showSettingsDialog) {
        AppSettingsDialog(
            activeSplitCode = profile.activeSplit,
            activeThemeName = ApexThemeState.activeTheme.displayName,
            healthConnected = healthSummary.hasPermissions,
            healthStatusNote = healthSummary.statusMessage,
            hasUpdateAvailable = availableUpdate?.isUpdateAvailable == true,
            onOpenSplitPicker = {
                showSettingsDialog = false
                showSplitPickerDialog = true
            },
            onOpenSchedulePicker = {
                showSettingsDialog = false
                showScheduleDialog = true
            },
            onOpenThemePicker = {
                showSettingsDialog = false
                showThemePicker = true
            },
            onSyncHealth = {
                showSettingsDialog = false
                if (!healthSummary.hasPermissions && healthSummary.isAvailable) {
                    healthPermLauncher.launch(vm.healthManager.requiredPermissions)
                } else {
                    vm.refreshHealthConnect(showFeedbackBanner = true)
                }
            },
            onOpenHealthConnectApp = {
                showSettingsDialog = false
                vm.healthManager.openHealthConnectSettings()
            },
            onCheckUpdate = {
                showSettingsDialog = false
                runUpdateCheck(openDialogOnResult = true)
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showScheduleDialog) {
        TrainingScheduleDialog(
            activeSplitCode = profile.activeSplit,
            splitTemplates = templates,
            onDismiss = { showScheduleDialog = false }
        )
    }

    if (showSplitPickerDialog) {
        SplitPickerDialog(
            currentSplitCode = profile.activeSplit,
            onSelectSplit = { code ->
                vm.setActiveSplit(code)
                showSplitPickerDialog = false
            },
            onDismiss = { showSplitPickerDialog = false }
        )
    }

    if (showMiniGemini) {
        MiniGeminiDialog(
            profile = dayProfile,
            report = remember(allSets,templates,weightLogs,profile,today) {
                val past = allSets.filter { it.date in today.minusDays(28).toString()..today.toString() }
                val split = templates.filter { it.splitType==profile.activeSplit }
                val byName = past.groupBy { it.exerciseName }
                val details = split.distinctBy { it.exerciseName }.take(30).joinToString("\n") { ex ->
                    val log = byName[ex.exerciseName].orEmpty().take(6).joinToString { "${it.date} ${it.weight}${it.unit}×${it.reps}" }
                    "${ex.exerciseName}, ${ex.targetSets} Sätze geplant, letzte Sätze $log"
                }
                "Letzte 28 Tage, ${past.size} Sätze. Gewichtsverlauf ${weightLogs.distinctBy { it.date }.take(7).map { it.weightKg }}. $details"
            },
            todayKcal = todayFoodLogs.sumOf { it.calories },
            todayProteinG = todayFoodLogs.sumOf { it.protein.toDouble() }.toFloat(),
            todayCaffeineMg = todayCaffeineLogs.sumOf { it.amountMg },
            healthSummary = healthSummary,
            onApplySplitProposal = { p -> showMiniGemini=false; pending=p },
            onDismiss = { showMiniGemini = false }
        )
    }

    if (showUpdateDialog) {
        var tokenDraft by remember { mutableStateOf(AppUpdateManager.getSavedToken(context)) }
        val readyInfo = (updateOutcome as? UpdateCheckOutcome.Ready)?.info ?: availableUpdate
        val needsAccessMsg = (updateOutcome as? UpdateCheckOutcome.NeedsAccess)?.message
        val errMsg = updateErrorMsg ?: (updateOutcome as? UpdateCheckOutcome.Error)?.message

        AlertDialog(
            onDismissRequest = { if (!isDownloadingUpdate) showUpdateDialog = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = CardBg,
            title = {
                Column {
                    Text("APP-UPDATE", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                    Text(
                        when {
                            readyInfo?.isUpdateAvailable == true -> readyInfo.title
                            isCheckingUpdate -> "Suche nach Updates..."
                            else -> "APEX FIT ${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = OnBgColor
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Installierter Build: #${BuildConfig.APEX_BUILD_NUMBER}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedText
                    )

                    if (isCheckingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (readyInfo != null) {
                        if (readyInfo.isUpdateAvailable) {
                            Text(readyInfo.notes, style = MaterialTheme.typography.bodySmall, color = OnBgColor)
                        } else {
                            Text("Du hast bereits die neueste Version (Build #${readyInfo.remoteBuildNumber}).", style = MaterialTheme.typography.bodySmall, color = AccentGreen)
                        }
                    }

                    if (needsAccessMsg != null) {
                        Text(needsAccessMsg, style = MaterialTheme.typography.bodySmall, color = AccentAmber)
                        OutlinedTextField(
                                value = tokenDraft,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            onValueChange = { tokenDraft = it },
                            label = { Text("GitHub Token (optional bei privatem Repo)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilledTonalButton(
                            onClick = {
                                AppUpdateManager.saveToken(context, tokenDraft)
                                runUpdateCheck(openDialogOnResult = true)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Token speichern & prüfen") }
                    }

                    if (errMsg != null) {
                        Text(errMsg, style = MaterialTheme.typography.bodySmall, color = AccentRed)
                    }

                    if (isDownloadingUpdate) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "Lade Update... ${(downloadProgress * 100).roundToInt()} %",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGreen
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (readyInfo != null && readyInfo.isUpdateAvailable) {
                    Button(
                        enabled = !isDownloadingUpdate,
                        onClick = {
                            if (!AppUpdateManager.canInstallPackages(context)) {
                                AppUpdateManager.openInstallPermissionSettings(context)
                                updateErrorMsg = "Bitte erlaube einmalig 'Apps aus dieser Quelle installieren' und tippe danach erneut auf Jetzt updaten."
                            } else {
                                appScope.launch {
                                    isDownloadingUpdate = true
                                    downloadProgress = 0f
                                    updateErrorMsg = null
                                    val result = AppUpdateManager.downloadApk(context, readyInfo) { p ->
                                        downloadProgress = p
                                    }
                                    isDownloadingUpdate = false
                                    result.onSuccess { apkFile ->
                                        showUpdateDialog = false
                                        AppUpdateManager.launchApkInstaller(context, apkFile)
                                    }.onFailure { ex ->
                                        updateErrorMsg = ex.localizedMessage ?: "Download fehlgeschlagen"
                                    }
                                }
                            }
                        }
                    ) { Text("Jetzt updaten") }
                } else {
                    Button(
                        enabled = !isCheckingUpdate,
                        onClick = { runUpdateCheck(openDialogOnResult = true) }
                    ) { Text("Neu prüfen") }
                }
            },
            dismissButton = {
                if (!isDownloadingUpdate) {
                    TextButton(onClick = { showUpdateDialog = false }) { Text("Schließen") }
                }
            }
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = CardBg,
            title = { Text("Design wählen", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexThemeId.entries.forEach { theme ->
                        val isSelected = ApexThemeState.activeTheme == theme
                        val p = theme.palette
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = p.cardBg,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) p.accentGreen else p.cardBorder.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth().clickable { ApexThemeState.select(context, theme); showThemePicker = false }
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(theme.displayName, fontWeight = FontWeight.Bold, color = if (isSelected) p.accentGreen else p.onBg)
                                    Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = p.mutedText)
                                }
                                if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = p.accentGreen)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemePicker = false }) { Text("Schließen") } }
        )
    }

    Scaffold(
        containerColor = DarkBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.clickable { runUpdateCheck(openDialogOnResult = true) }
                        ) {
                            ApexMark()
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = OnBgColor, letterSpacing = 1.2.sp)) {
                                        append("APEX")
                                    }
                                    withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = AccentGreen, letterSpacing = 1.2.sp)) {
                                        append(" FIT")
                                    }
                                },
                                fontSize = 18.sp
                            )
                            if (availableUpdate?.isUpdateAvailable == true) {
                                Box(Modifier.size(7.dp).background(AccentGreen, CircleShape))
                            }
                        }
                    },
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Surface(
                                onClick = { showMiniGemini = true },
                                shape = CircleShape,
                                color = SurfaceAlt,
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(14.dp))
                                    Text("Coach", style = MaterialTheme.typography.labelLarge, color = OnBgColor)
                                }
                            }
                            Surface(
                                onClick = { showSettingsDialog = true },
                                shape = CircleShape,
                                color = SurfaceAlt,
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Settings, contentDescription = "Einstellungen", tint = MutedText, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBg)
                )
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.06f))
            }
        },
        bottomBar = {
            Column {
                if(session!=null && selectedTab!=1) {
                    Surface(onClick={selectedTab=1},color=AccentGreen,contentColor=DarkBg) {
                        Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow,null)
                            Text("Training fortsetzen",Modifier.weight(1f),fontWeight=FontWeight.Bold)
                            if(restTimer.isRunning) Text("Pause  " + elapsed(restTimer.remainingSeconds.toLong()))
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = Color.White.copy(alpha = 0.07f))
                NavigationBar(
                    containerColor = DarkBg,
                    tonalElevation = 0.dp
                ) {
                    @Composable
                    fun NavItem(idx: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
                        val isSel = selectedTab == idx
                        NavigationBarItem(
                            selected = isSel,
                            onClick = { selectedTab = idx },
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                            label = {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentGreen,
                                selectedTextColor = OnBgColor,
                                indicatorColor = AccentGreen.copy(alpha = 0.14f),
                                unselectedIconColor = MutedText,
                                unselectedTextColor = MutedText
                            )
                        )
                    }
                    NavItem(0, Icons.Default.Dashboard, "Heute")
                    NavItem(1, Icons.Default.FitnessCenter, "Training")
                    NavItem(2, Icons.Default.Restaurant, "Essen")
                    NavItem(3, Icons.Default.Insights, "Fortschritt")
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> TodayDashboardScreen(
                    vm = vm,
                    profile = dayProfile,
                    todayFoodLogs = todayFoodLogs,
                    recentFoodLogs = recentFoodLogs,
                    todayWaterLogs = todayWaterLogs,
                    allSets = allSets,
                    cardioLogs = cardioLogs,
                    weightLogs = weightLogs,
                    dayExceptions = dayExceptions,
                    healthSummary = healthSummary,
                    onConnectHealth = { healthPermLauncher.launch(vm.healthManager.requiredPermissions) },
                    onNavigateToTab = { target: Int ->
                        selectedTab = when (target) {
                            1, 2 -> 1
                            3 -> 2
                            else -> 3
                        }
                    }
                )
                1 -> TrainingOverloadScreen(
                    vm = vm,
                    profile = profile,
                    templates = templates,
                    catalog = catalog,
                    allSets = allSets,
                    cardioLogs = cardioLogs,
                    restTimer = restTimer
                )
                2 -> NutritionHubScreen(
                    vm = vm,
                    profile = WorkoutRules.goalForDay(profile,schedule.trainingDays,selectedDate),
                    selectedDate = selectedDate,
                    foodLogs = selectedDateFoodLogs,
                    waterLogs = selectedDateWaterLogs,
                    caffeineLogs = selectedDateCaffeineLogs,
                    supplements = supplements,
                    supplementChecks = selectedDateSuppChecks,
                    savedFoods = savedFoods,
                    comboMeals = comboMeals,
                    recipes = recipes,
                    shoppingList = shoppingList
                )
                3 -> CoachCalculatorScreen(
                    vm = vm,
                    profile = profile,
                    weightLogs = weightLogs,
                    allSets = allSets,
                    dayExceptions = dayExceptions,
                    recentFoodLogs = recentFoodLogs,
                    healthSummary = healthSummary,
                    onConnectHealth = { healthPermLauncher.launch(vm.healthManager.requiredPermissions) }
                )
            }
        }
    }
}
