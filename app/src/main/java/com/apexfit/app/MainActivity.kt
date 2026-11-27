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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                onPrimary = Color(0xFF140F0C),
                secondary = palette.accentBlue,
                onSecondary = Color(0xFF140F0C),
                background = palette.darkBg,
                surface = palette.cardBg,
                surfaceVariant = palette.surfaceAlt,
                outline = palette.cardBorder.copy(alpha = 0.7f),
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

    val profile by vm.profile.collectAsState()
    val selectedDate by vm.selectedNutritionDate.collectAsState()
    val todayFoodLogs by vm.todayFoodLogs.collectAsState()
    val recentFoodLogs by vm.recentFoodLogs.collectAsState()
    val selectedDateFoodLogs by vm.selectedDateFoodLogs.collectAsState()
    val selectedDateWaterLogs by vm.selectedDateWaterLogs.collectAsState()
    val selectedDateCaffeineLogs by vm.selectedDateCaffeineLogs.collectAsState()
    val selectedDateSuppChecks by vm.selectedDateSupplementChecks.collectAsState()
    val todayWaterLogs by vm.todayWaterLogs.collectAsState()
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

    if (showThemePicker) {
        AlertDialog(
            onDismissRequest = { showThemePicker = false },
            shape = RoundedCornerShape(10.dp),
            containerColor = CardBg,
            title = { Text("Warme Optik wählen", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexThemeId.entries.forEach { theme ->
                        val isSelected = ApexThemeState.activeTheme == theme
                        val p = theme.palette
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = p.cardBg,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) p.accentGreen else p.cardBorder.copy(alpha = 0.7f)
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
                                        Box(Modifier.size(12.dp).background(p.accentGreen, RoundedCornerShape(2.dp)).border(1.dp, p.darkBg))
                                        Box(Modifier.size(12.dp).background(p.accentBlue, RoundedCornerShape(2.dp)).border(1.dp, p.darkBg))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(Modifier.size(12.dp).background(p.cardBorder, RoundedCornerShape(2.dp)).border(1.dp, p.darkBg))
                                        Box(Modifier.size(12.dp).background(p.accentAmber, RoundedCornerShape(2.dp)).border(1.dp, p.darkBg))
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
                            onClick = { showThemePicker = true },
                            leadingIcon = { Box(Modifier.size(10.dp).background(AccentGreen, RoundedCornerShape(2.dp)).border(1.dp, CardBorder)) },
                            label = { Text(ApexThemeState.activeTheme.shortName, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBg)
                )
                HorizontalDivider(thickness = 1.dp, color = CardBorder.copy(alpha = 0.55f))
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.5.dp, color = CardBorder.copy(alpha = 0.65f))
                NavigationBar(containerColor = CardBg) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                        label = { Text("Heute") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.FitnessCenter, contentDescription = null) },
                        label = { Text("Training") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.DirectionsRun, contentDescription = null) },
                        label = { Text("Cardio") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Restaurant, contentDescription = null) },
                        label = { Text("Essen") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("Coach") }
                    )
                }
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
                    dayExceptions = dayExceptions
                )
            }
        }
    }
}
