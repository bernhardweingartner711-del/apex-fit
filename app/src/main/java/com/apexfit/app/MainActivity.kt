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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apexfit.app.ui.*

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

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val healthPermLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) {
        vm.refreshHealthConnect()
    }

    if (showMiniGemini) {
        MiniGeminiDialog(
            profile = profile,
            todayKcal = todayFoodLogs.sumOf { it.calories },
            todayProteinG = todayFoodLogs.sumOf { it.protein.toDouble() }.toFloat(),
            todayCaffeineMg = todayCaffeineLogs.sumOf { it.amountMg },
            healthSummary = healthSummary,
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
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) p.accentGreen else p.cardBorder.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth().clickable {
                                ApexThemeState.select(context, theme)
                                showThemePicker = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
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
                    .padding(horizontal = 8.dp, vertical = 6.dp)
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
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    )
                }
                NavItem(0, Icons.Default.Dashboard, "Heute")
                NavItem(1, Icons.Default.FitnessCenter, "Training")
                NavItem(2, Icons.Default.DirectionsRun, "Cardio")
                NavItem(3, Icons.Default.Restaurant, "Essen")
                NavItem(4, Icons.Default.Tune, "Coach")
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
                    onNavigateToTab = { selectedTab = it }
                )
                1 -> TrainingOverloadScreen(
                    vm = vm,
                    profile = profile,
                    templates = templates,
                    catalog = catalog,
                    allSets = allSets,
                    restTimer = restTimer
                )
                2 -> CardioScreen(
                    vm = vm,
                    profile = profile,
                    cardioLogs = cardioLogs
                )
                3 -> NutritionHubScreen(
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
                4 -> CoachCalculatorScreen(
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
