package com.apexfit.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.health.HealthSummary
import com.apexfit.app.network.NutritionAiService
import com.apexfit.app.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ApexThemeState.init(this)

        setContent {
            val palette = ApexThemeState.current
            val darkColors = darkColorScheme(
                primary = palette.accentGreen,
                onPrimary = Color(0xFF09090C),
                secondary = palette.accentBlue,
                onSecondary = Color(0xFF09090C),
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
        lower.contains("ppl") || lower.contains("push pull legs") || lower.contains("push / pull / legs") -> "PPL"
        lower.contains("3x") || lower.contains("ganzkörper") || lower.contains("ganzkoerper") -> "GK_3X"
        lower.contains("upper") || lower.contains("lower") || lower.contains("ul_gk") -> "UL_GK"
        lower.contains("pp_gk") || lower.contains("push / pull / gk") -> "PP_GK"
        else -> null
    }
    val hasFocus = lower.contains("trizeps") || lower.contains("rücken") || lower.contains("ruecken") ||
        lower.contains("schulter") || lower.contains("bizeps") || lower.contains("unterarm") ||
        lower.contains("quad") || lower.contains("weniger") || lower.contains("mehr") || lower.contains("satz")

    if (detectedSplit == null && !hasFocus) return null

    val splitLabel = when (detectedSplit) {
        "PPL" -> "Push / Pull / Legs"
        "GK_3X" -> "3x Ganzkörper"
        "UL_GK" -> "Upper / Lower / GK"
        "PP_GK" -> "Push / Pull / GK"
        else -> "Aktueller Split"
    }
    val summary = if (detectedSplit != null && hasFocus) {
        "Auf $splitLabel wechseln & Fokus anwenden"
    } else if (detectedSplit != null) {
        "Split auf $splitLabel wechseln"
    } else {
        "Satzvolumen auf Wunsch-Fokus anpassen"
    }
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
    var visibleCount by remember(text, animateTyping) {
        mutableIntStateOf(if (animateTyping) 1 else text.length)
    }

    LaunchedEffect(text, animateTyping) {
        if (animateTyping) {
            visibleCount = 1
            while (visibleCount < text.length) {
                delay(18L)
                visibleCount = (visibleCount + 3).coerceAtMost(text.length)
            }
        } else {
            visibleCount = text.length
        }
    }

    val shownText = text.take(visibleCount)
    val finishedTyping = visibleCount >= text.length

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBg,
        border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Mini-Gemini", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AccentGreen)
            Text(shownText, style = MaterialTheme.typography.bodyMedium, color = OnBgColor)
            if (finishedTyping && splitAction != null) {
                FilledTonalButton(
                    onClick = { onApplySplitProposal(splitAction) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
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
    onApplySplitProposal: (LocalSplitProposal) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            MiniChatMessage(
                role = "assistant",
                fullText = "Wir können deinen Split (UL/GK, PPL, PP/GK, 3x GK) und dein Satzvolumen besprechen oder direkt anpassen.",
                animateTyping = false
            )
        )
    }

    val quickPrompts = remember {
        listOf(
            "Wechsle auf Push / Pull / Legs",
            "Mehr Rücken, Schultern & Trizeps",
            "Welcher Split passt zu mir?",
            "Wie entsteht mein Kalorienziel?"
        )
    }

    val contextSummary = remember(profile, todayKcal, todayProteinG, todayCaffeineMg, healthSummary) {
        buildString {
            append("Split: ${profile.activeSplit}, Gewicht: ${profile.weightKg} kg, Ziel: ${profile.targetCalories} kcal. ")
            append("Heute: $todayKcal kcal, ${todayProteinG.roundToInt()}g Proteine, ${todayCaffeineMg}mg Koffein.")
            if (healthSummary.hasPermissions) append(" Schritte: ${healthSummary.todaySteps}.")
        }
    }

    fun sendQuestion(rawQuestion: String) {
        val q = rawQuestion.trim()
        if (q.isEmpty() || isThinking) return
        messages.add(MiniChatMessage("user", q, animateTyping = false))
        inputText = ""
        isThinking = true

        val proposal = detectLocalSplitProposal(q)
        val wantsDirectChange = q.lowercase().contains("wechsel") ||
            q.lowercase().contains("änder") ||
            q.lowercase().contains("aender") ||
            q.lowercase().contains("stell") ||
            q.lowercase().contains("mach ") ||
            q.lowercase().contains("mehr ") ||
            q.lowercase().contains("weniger ")

        val historySnapshot = messages.dropLast(1).map { it.role to it.fullText }
        scope.launch {
            val replyText = NutritionAiService.askFitnessCoachAssistant(
                question = q,
                contextSummary = contextSummary,
                chatHistory = historySnapshot
            )
            if (wantsDirectChange && proposal != null) {
                onApplySplitProposal(proposal)
            }
            messages.add(
                MiniChatMessage(
                    role = "assistant",
                    fullText = replyText,
                    splitAction = if (wantsDirectChange) null else proposal,
                    animateTyping = true
                )
            )
            isThinking = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().imePadding().padding(10.dp),
            shape = RoundedCornerShape(18.dp),
            color = DarkBg,
            border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.5f))
        ) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("MINI-GEMINI", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentGreen, style = MaterialTheme.typography.titleSmall)
                        Text("Split: ${profile.activeSplit}", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen", tint = OnBgColor)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.35f))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickPrompts) { prompt ->
                        AssistChip(
                            onClick = { sendQuestion(prompt) },
                            enabled = !isThinking,
                            label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages) { msg ->
                        if (msg.role == "user") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceAlt,
                                border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Du", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AccentBlue)
                                    Text(msg.fullText, style = MaterialTheme.typography.bodyMedium, color = OnBgColor)
                                }
                            }
                        } else {
                            SmoothAssistantBubble(
                                text = msg.fullText,
                                animateTyping = msg.animateTyping,
                                splitAction = msg.splitAction,
                                onApplySplitProposal = onApplySplitProposal
                            )
                        }
                    }

                    if (isThinking) {
                        item {
                            Text("Überlegt...", style = MaterialTheme.typography.bodySmall, color = MutedText, modifier = Modifier.padding(4.dp))
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Split besprechen...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendQuestion(inputText) }),
                        modifier = Modifier.weight(1f)
                    )
                    FilledIconButton(
                        onClick = { sendQuestion(inputText) },
                        enabled = inputText.isNotBlank() && !isThinking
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
    var selectedTab by remember { mutableIntStateOf(0) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showMiniGemini by remember { mutableStateOf(false) }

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

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearBanner()
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val healthPermLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refreshHealthConnect()
    }

    if (showMiniGemini) {
        MiniGeminiDialog(
            profile = profile,
            todayKcal = todayFoodLogs.sumOf { it.calories },
            todayProteinG = todayFoodLogs.sumOf { it.protein.toDouble() }.toFloat(),
            todayCaffeineMg = todayCaffeineLogs.sumOf { it.amountMg },
            healthSummary = healthSummary,
            onApplySplitProposal = { proposal ->
                proposal.newSplitCode?.let { vm.setActiveSplit(it) }
                proposal.focusPrompt?.let { vm.applyAiTrainingCoachPlan(it) }
            },
            onDismiss = { showMiniGemini = false }
        )
    }

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = CardBg,
            title = { Text("Design wählen", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexThemeId.entries.forEach { theme ->
                        val isSelected = ApexThemeState.activeTheme == theme
                        val p = theme.palette
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.cardBg,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) p.accentGreen else p.cardBorder.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                ApexThemeState.select(context, theme)
                                showThemePicker = false
                            }
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(12.dp).background(p.accentGreen, RoundedCornerShape(4.dp)).border(1.dp, p.darkBg))
                                        Box(Modifier.size(12.dp).background(p.accentBlue, RoundedCornerShape(4.dp)).border(1.dp, p.darkBg))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(12.dp).background(p.cardBorder, RoundedCornerShape(4.dp)).border(1.dp, p.darkBg))
                                        Box(Modifier.size(12.dp).background(p.accentAmber, RoundedCornerShape(4.dp)).border(1.dp, p.darkBg))
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(theme.displayName, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = if (isSelected) p.accentGreen else p.onBg, style = MaterialTheme.typography.labelLarge)
                                    Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = p.mutedText)
                                }
                                if (isSelected) Icon(Icons.Default.Check, contentDescription = null, tint = p.accentGreen, modifier = Modifier.size(18.dp))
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("APEX FIT", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = AccentGreen)
                            Spacer(Modifier.width(8.dp))
                            AssistChip(
                                onClick = {
                                    if (!healthSummary.hasPermissions && healthSummary.isAvailable) {
                                        healthPermLauncher.launch(vm.healthManager.requiredPermissions)
                                    } else {
                                        vm.refreshHealthConnect()
                                    }
                                },
                                label = { Text(if (healthSummary.hasPermissions) "HC ✓" else "Health", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    },
                    actions = {
                        AssistChip(
                            onClick = { showMiniGemini = true },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(14.dp)) },
                            label = { Text("AI", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        AssistChip(
                            onClick = { showThemePicker = true },
                            leadingIcon = { Box(Modifier.size(10.dp).background(AccentGreen, RoundedCornerShape(4.dp)).border(1.dp, CardBorder)) },
                            label = { Text(ApexThemeState.activeTheme.shortName, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBg)
                )
                HorizontalDivider(thickness = 1.dp, color = CardBorder.copy(alpha = 0.45f))
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = CardBg,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CardBorder.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            ) {
                @Composable
                fun NavItem(idx: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        label = {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    )
                }
                NavItem(0, Icons.Default.Dashboard, "Heute")
                NavItem(1, Icons.Default.FitnessCenter, "Training")
                NavItem(2, Icons.Default.Restaurant, "Essen")
                NavItem(3, Icons.Default.Tune, "Coach")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> TodayDashboardScreen(
                    vm = vm,
                    profile = profile,
                    todayFoodLogs = todayFoodLogs,
                    recentFoodLogs = recentFoodLogs,
                    todayWaterLogs = todayWaterLogs,
                    allSets = allSets,
                    cardioLogs = cardioLogs,
                    weightLogs = weightLogs,
                    dayExceptions = dayExceptions,
                    healthSummary = healthSummary,
                    onConnectHealth = { healthPermLauncher.launch(vm.healthManager.requiredPermissions) },
                    onNavigateToTab = { target ->
                        selectedTab = when (target) {
                            1 -> 1
                            2 -> 1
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
                    profile = profile,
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
                    recentFoodLogs = recentFoodLogs
                )
            }
        }
    }
}
