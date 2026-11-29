package com.apexfit.app.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.CaffeineDecayCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun isTypicalBreakfastItem(name: String): Boolean {
    val n = name.lowercase()
    val mainCourseKeywords = listOf(
        "hühn", "huhn", "pute", "rind", "fleisch", "faschiert", "lachs", "thunfisch",
        "kartoffel", "süßkartoffel", "reis", "pasta", "nudel", "bolognese", "gyros",
        "curry", "chili", "burger", "wrap", "feta", "kürbis", "brokkoli", "reispudding"
    )
    return mainCourseKeywords.none { n.contains(it) }
}

@Composable
fun NutritionHubScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    selectedDate: LocalDate,
    foodLogs: List<FoodLogEntity>,
    waterLogs: List<WaterLogEntity>,
    caffeineLogs: List<CaffeineLogEntity>,
    supplements: List<SupplementItemEntity>,
    supplementChecks: List<SupplementCheckEntity>,
    savedFoods: List<SavedFoodEntity>,
    comboMeals: List<ComboMealEntity>,
    recipes: List<RecipeEntity>,
    shoppingList: List<ShoppingItemEntity>
) {
    var subTab by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Ernährung") }) }
            item { FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Rezepte (${recipes.size})") }) }
            item { FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text("Meal-Prep €") }) }
            item { FilterChip(selected = subTab == 3, onClick = { subTab = 3 }, label = { Text("Einkauf (${shoppingList.count { !it.isChecked }})") }) }
        }

        when (subTab) {
            0 -> NutritionTrackerContent(
                vm = vm,
                profile = profile,
                selectedDate = selectedDate,
                foodLogs = foodLogs,
                waterLogs = waterLogs,
                caffeineLogs = caffeineLogs,
                supplements = supplements,
                supplementChecks = supplementChecks,
                savedFoods = savedFoods,
                comboMeals = comboMeals
            )
            1 -> RecipesAndShoppingScreen(
                vm = vm,
                recipes = recipes,
                shoppingList = shoppingList,
                showShoppingOnly = false
            )
            2 -> MealPrepBudgetScreen(vm = vm)
            3 -> RecipesAndShoppingScreen(
                vm = vm,
                recipes = recipes,
                shoppingList = shoppingList,
                showShoppingOnly = true
            )
        }
    }
}

@Composable
private fun NutritionTrackerContent(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    selectedDate: LocalDate,
    foodLogs: List<FoodLogEntity>,
    waterLogs: List<WaterLogEntity>,
    caffeineLogs: List<CaffeineLogEntity>,
    supplements: List<SupplementItemEntity>,
    supplementChecks: List<SupplementCheckEntity>,
    savedFoods: List<SavedFoodEntity>,
    comboMeals: List<ComboMealEntity>
) {
    val context = LocalContext.current
    val scannedProduct by vm.scannedProduct.collectAsState()
    val onlineSearchResults by vm.onlineSearchResults.collectAsState()
    val photoEstimate by vm.photoEstimate.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    val dateStr = selectedDate.toString()
    val dateLabel = when (selectedDate) {
        LocalDate.now() -> "Heute"
        LocalDate.now().minusDays(1) -> "Gestern"
        LocalDate.now().plusDays(1) -> "Morgen"
        else -> selectedDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    var activeMealCategory by remember { mutableStateOf("BREAKFAST") }
    var showAddToMealDialog by remember { mutableStateOf(false) }
    var showQuickMacroDialog by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var showCreateFoodDialog by remember { mutableStateOf(false) }
    var showSaveComboDialog by remember { mutableStateOf(false) }
    var showAddSuppDialog by remember { mutableStateOf(false) }
    var photoHint by remember { mutableStateOf("") }

    val caffeinePresets = remember { listOf("Monster" to 160, "Red Bull" to 80, "Espresso" to 65) }
    var selectedCaffeineSource by remember { mutableStateOf("Monster") }
    var customCaffeineMg by remember { mutableStateOf("160") }
    var selectedBefore12 by remember { mutableStateOf(true) }

    val totalKcal = foodLogs.sumOf { it.calories }
    val totalProtein = foodLogs.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs = foodLogs.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat = foodLogs.sumOf { it.fat.toDouble() }.toFloat()
    val totalWaterMl = waterLogs.sumOf { it.amountMl }

    val caffeineSummary = remember(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute) {
        CaffeineDecayCalculator.evaluate(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            vm.analyzeFoodPhoto(bmp, photoHint)
        }
    }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) vm.analyzeFoodPhoto(bmp, photoHint)
    }

    val labelPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) vm.scanNutritionLabelFromPhoto(bmp, photoHint)
    }

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeDetected = { code ->
                showScanner = false
                vm.lookupBarcode(code)
            },
            onDismiss = { showScanner = false }
        )
    }

    scannedProduct?.let { prod ->
        var prodName by remember(prod) { mutableStateOf(prod.name) }
        var kcal100Str by remember(prod) { mutableStateOf(prod.kcalPer100g.roundToInt().toString()) }
        var prot100Str by remember(prod) { mutableStateOf(prod.proteinPer100g.toString()) }
        var carbs100Str by remember(prod) { mutableStateOf(prod.carbsPer100g.toString()) }
        var fat100Str by remember(prod) { mutableStateOf(prod.fatPer100g.toString()) }
        var gramsStr by remember { mutableStateOf("80") }
        var saveToLib by remember { mutableStateOf(true) }

        val k100 = kcal100Str.replace(",", ".").toFloatOrNull() ?: prod.kcalPer100g
        val p100 = prot100Str.replace(",", ".").toFloatOrNull() ?: prod.proteinPer100g
        val c100 = carbs100Str.replace(",", ".").toFloatOrNull() ?: prod.carbsPer100g
        val f100 = fat100Str.replace(",", ".").toFloatOrNull() ?: prod.fatPer100g
        val g = gramsStr.replace(",", ".").toFloatOrNull() ?: 80f
        val factor = g / 100f
        val mealTitle = SeedData.mealCategories.firstOrNull { it.first == activeMealCategory }?.second ?: "Frühstück"

        AlertDialog(
            onDismissRequest = { vm.clearScannedProduct() },
            containerColor = CardBg,
            title = { Text(if (prod.barcode == "LABEL_OCR") "Nährwert-Scan → $mealTitle" else "Produkt → $mealTitle") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Produktname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = kcal100Str, onValueChange = { kcal100Str = it }, label = { Text("kcal / 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = prot100Str, onValueChange = { prot100Str = it }, label = { Text("Protein / 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = carbs100Str, onValueChange = { carbs100Str = it }, label = { Text("Carbs / 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = fat100Str, onValueChange = { fat100Str = it }, label = { Text("Fett / 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        OutlinedTextField(value = gramsStr, onValueChange = { gramsStr = it }, label = { Text("Portionsmenge (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Portion (${g.roundToInt()}g): ${(k100 * factor).roundToInt()} kcal • ${(p100 * factor).roundToInt()}g P • ${(c100 * factor).roundToInt()}g C • ${(f100 * factor).roundToInt()}g F",
                                modifier = Modifier.padding(10.dp),
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = saveToLib, onCheckedChange = { saveToLib = it })
                            Text("Als Favorit speichern")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.logFood(
                        name = prodName.trim().ifBlank { "Gescanntes Produkt" },
                        grams = g,
                        calories = (k100 * factor).roundToInt(),
                        protein = p100 * factor,
                        carbs = c100 * factor,
                        fat = f100 * factor,
                        source = if (prod.barcode == "LABEL_OCR") "LABEL_PHOTO" else "BARCODE",
                        mealCategory = activeMealCategory,
                        date = dateStr,
                        alsoSaveToLibrary = saveToLib
                    )
                    vm.clearScannedProduct()
                }) { Text("Einführen & Tracken") }
            },
            dismissButton = { TextButton(onClick = { vm.clearScannedProduct() }) { Text("Abbrechen") } }
        )
    }

    photoEstimate?.let { est ->
        var name by remember { mutableStateOf(est.mealName) }
        var kcal by remember { mutableStateOf(est.calories.toString()) }
        var prot by remember { mutableStateOf(est.protein.roundToInt().toString()) }
        var carbs by remember { mutableStateOf(est.carbs.roundToInt().toString()) }
        var fat by remember { mutableStateOf(est.fat.roundToInt().toString()) }

        AlertDialog(
            onDismissRequest = { vm.clearPhotoEstimate() },
            containerColor = CardBg,
            title = { Text("KI-Foto-Analyse") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(est.confidenceNote, style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Gericht") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = kcal, onValueChange = { kcal = it }, label = { Text("kcal") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prot, onValueChange = { prot = it }, label = { Text("Protein (g)") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs (g)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fett (g)") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.logFood(
                        name = name,
                        grams = est.estimatedGrams,
                        calories = kcal.toIntOrNull() ?: est.calories,
                        protein = prot.toFloatOrNull() ?: est.protein,
                        carbs = carbs.toFloatOrNull() ?: est.carbs,
                        fat = fat.toFloatOrNull() ?: est.fat,
                        source = "PHOTO_AI",
                        mealCategory = activeMealCategory,
                        date = dateStr
                    )
                    vm.clearPhotoEstimate()
                }) { Text("Übernehmen") }
            },
            dismissButton = { TextButton(onClick = { vm.clearPhotoEstimate() }) { Text("Verwerfen") } }
        )
    }

    if (showQuickMacroDialog) {
        var qName by remember { mutableStateOf("") }
        var qKcal by remember { mutableStateOf("") }
        var qProt by remember { mutableStateOf("") }
        var qCarbs by remember { mutableStateOf("") }
        var qFat by remember { mutableStateOf("") }
        val mealTitle = SeedData.mealCategories.firstOrNull { it.first == activeMealCategory }?.second ?: "Snack"

        AlertDialog(
            onDismissRequest = { showQuickMacroDialog = false },
            containerColor = CardBg,
            title = { Text("Schnell-Makros → $mealTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qName, onValueChange = { qName = it }, label = { Text("Bezeichnung") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qKcal, onValueChange = { qKcal = it }, label = { Text("kcal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qProt, onValueChange = { qProt = it }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = qCarbs, onValueChange = { qCarbs = it }, label = { Text("Carbs (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = qFat, onValueChange = { qFat = it }, label = { Text("Fett (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = qProt.replace(",", ".").toFloatOrNull() ?: 0f
                    val c = qCarbs.replace(",", ".").toFloatOrNull() ?: 0f
                    val f = qFat.replace(",", ".").toFloatOrNull() ?: 0f
                    val k = qKcal.toIntOrNull() ?: (p * 4f + c * 4f + f * 9f).roundToInt()
                    if (k > 0 || p > 0f) {
                        vm.logFood(
                            name = qName.ifBlank { "Schnelleingabe" },
                            grams = 100f,
                            calories = k,
                            protein = p,
                            carbs = c,
                            fat = f,
                            source = "QUICK",
                            mealCategory = activeMealCategory,
                            date = dateStr
                        )
                        showQuickMacroDialog = false
                    }
                }) { Text("Eintragen") }
            },
            dismissButton = { TextButton(onClick = { showQuickMacroDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showAddToMealDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val mealTitle = SeedData.mealCategories.firstOrNull { it.first == activeMealCategory }?.second ?: "Mahlzeit"
        val isBreakfast = activeMealCategory == "BREAKFAST"
        val mealSuitableSaved = if (isBreakfast) savedFoods.filter { isTypicalBreakfastItem(it.name) } else savedFoods
        val filteredSaved = mealSuitableSaved.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.brand.contains(searchQuery, ignoreCase = true)
        }
        val suitableCombos = if (isBreakfast) comboMeals.filter { isTypicalBreakfastItem(it.name) } else comboMeals

        AlertDialog(
            onDismissRequest = {
                showAddToMealDialog = false
                vm.clearOnlineSearch()
            },
            containerColor = CardBg,
            title = { Text("Tracken in: $mealTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = {
                                showAddToMealDialog = false
                                showScanner = true
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Barcode", style = MaterialTheme.typography.labelSmall) }
                        FilledTonalButton(
                            onClick = {
                                showAddToMealDialog = false
                                labelPhotoLauncher.launch(null)
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1.2f)
                        ) { Text("Nährwert-Foto", style = MaterialTheme.typography.labelSmall) }
                        FilledTonalButton(
                            onClick = {
                                showAddToMealDialog = false
                                showQuickMacroDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(0.9f)
                        ) { Text("Makros", style = MaterialTheme.typography.labelSmall) }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(if (isBreakfast) "Müsli, Skyr, Hafer suchen..." else "Lokal oder Online suchen...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { vm.searchOnlineProducts(searchQuery) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Icon(Icons.Default.Search, contentDescription = null)
                        }
                    }

                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    LazyColumn(modifier = Modifier.heightIn(max = 290.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onlineSearchResults.isNotEmpty()) {
                            item { Text("Open Food Facts Treffer:", style = MaterialTheme.typography.labelSmall, color = AccentBlue) }
                            items(onlineSearchResults) { prod ->
                                McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                    showAddToMealDialog = false
                                    vm.clearOnlineSearch()
                                    vm.selectScannedProduct(prod)
                                }) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(prod.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        Text("${prod.brand} • ${prod.kcalPer100g.roundToInt()} kcal • ${prod.proteinPer100g}g P / 100g", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                                    }
                                }
                            }
                        }

                        if (suitableCombos.isNotEmpty() && searchQuery.isBlank()) {
                            item { Text("Kombi-Mahlzeiten:", style = MaterialTheme.typography.labelSmall, color = AccentGreen) }
                            items(suitableCombos, key = { "dlg_combo_${it.id}" }) { meal ->
                                McSlot(modifier = Modifier.fillMaxWidth().clickable {
                                    vm.logFood(
                                        name = meal.name,
                                        grams = meal.totalGrams,
                                        calories = meal.calories,
                                        protein = meal.protein,
                                        carbs = meal.carbs,
                                        fat = meal.fat,
                                        source = "COMBO",
                                        mealCategory = activeMealCategory,
                                        date = dateStr
                                    )
                                    showAddToMealDialog = false
                                }) {
                                    Row(Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(meal.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                            Text("${meal.calories} kcal • ${meal.protein.roundToInt()}g P", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                                        }
                                        Text("+1x", color = AccentGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                if (isBreakfast) "Frühstück & eingescannte Müslis (★ = Favorit):" else "Deine Lebensmittel (★ = Angeheftet):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText
                            )
                        }
                        items(filteredSaved, key = { "dlg_saved_${it.id}" }) { food ->
                            var gInput by remember { mutableStateOf(food.defaultPortionGrams.roundToInt().toString()) }
                            McSlot(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(8.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(onClick = { vm.toggleSavedFoodPin(food) }, modifier = Modifier.size(26.dp)) {
                                        Icon(
                                            if (food.isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Anheften",
                                            tint = if (food.isPinned) AccentGreen else MutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(food.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                        Text("${food.kcalPer100g.roundToInt()} kcal • ${food.proteinPer100g}g P", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    }
                                    OutlinedTextField(
                                        value = gInput,
                                        onValueChange = { gInput = it },
                                        modifier = Modifier.width(64.dp),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                    Button(
                                        onClick = {
                                            val g = gInput.toFloatOrNull() ?: food.defaultPortionGrams
                                            val f = g / 100f
                                            vm.logFood(
                                                name = food.name,
                                                grams = g,
                                                calories = (food.kcalPer100g * f).roundToInt(),
                                                protein = food.proteinPer100g * f,
                                                carbs = food.carbsPer100g * f,
                                                fat = food.fatPer100g * f,
                                                source = "SAVED",
                                                mealCategory = activeMealCategory,
                                                date = dateStr
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) { Text("+") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAddToMealDialog = false
                    showCreateFoodDialog = true
                }) { Text("+ Neues Lebensmittel") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddToMealDialog = false
                    vm.clearOnlineSearch()
                }) { Text("Fertig") }
            }
        )
    }

    if (showCreateFoodDialog) {
        var fName by remember { mutableStateOf("") }
        var fBrand by remember { mutableStateOf("") }
        var fKcal by remember { mutableStateOf("") }
        var fProt by remember { mutableStateOf("") }
        var fCarbs by remember { mutableStateOf("") }
        var fFat by remember { mutableStateOf("") }
        var fPortion by remember { mutableStateOf("80") }
        var fPinned by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateFoodDialog = false },
            containerColor = CardBg,
            title = { Text("Eigenes Lebensmittel speichern") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fName, onValueChange = { fName = it }, label = { Text("Name") })
                    OutlinedTextField(value = fBrand, onValueChange = { fBrand = it }, label = { Text("Marke (optional)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fKcal, onValueChange = { fKcal = it }, label = { Text("kcal / 100g") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = fProt, onValueChange = { fProt = it }, label = { Text("Protein / 100g") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fCarbs, onValueChange = { fCarbs = it }, label = { Text("Carbs / 100g") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = fFat, onValueChange = { fFat = it }, label = { Text("Fett / 100g") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = fPortion, onValueChange = { fPortion = it }, label = { Text("Standard-Portion (g)") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = fPinned, onCheckedChange = { fPinned = it })
                        Text("Als Favorit anheften ★")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (fName.isNotBlank()) {
                        vm.saveCustomFood(
                            SavedFoodEntity(
                                name = fName.trim(),
                                brand = fBrand.trim(),
                                kcalPer100g = fKcal.replace(",", ".").toFloatOrNull() ?: 0f,
                                proteinPer100g = fProt.replace(",", ".").toFloatOrNull() ?: 0f,
                                carbsPer100g = fCarbs.replace(",", ".").toFloatOrNull() ?: 0f,
                                fatPer100g = fFat.replace(",", ".").toFloatOrNull() ?: 0f,
                                defaultPortionGrams = fPortion.toFloatOrNull() ?: 80f,
                                isPinned = fPinned
                            )
                        )
                        showCreateFoodDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showCreateFoodDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showSaveComboDialog) {
        var comboName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveComboDialog = false },
            containerColor = CardBg,
            title = { Text("Tag als Kombi-Mahlzeit speichern") },
            text = { OutlinedTextField(value = comboName, onValueChange = { comboName = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    vm.saveSelectedDayAsComboMeal(comboName)
                    showSaveComboDialog = false
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showSaveComboDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showAddSuppDialog) {
        var sName by remember { mutableStateOf("") }
        var sDose by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSuppDialog = false },
            containerColor = CardBg,
            title = { Text("Supplement hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Name") })
                    OutlinedTextField(value = sDose, onValueChange = { sDose = it }, label = { Text("Dosis / Zeitpunkt") })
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Datumszeile (< Heute >)
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.shiftNutritionDate(-1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Tag zurück")
                }
                TextButton(onClick = { vm.resetNutritionDateToToday() }) {
                    Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                }
                IconButton(onClick = { vm.shiftNutritionDate(+1) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Tag vor")
                }
            }
        }

        // 2. MCI-Ring-Übersicht (Gegessen | Übrig im Kreisbogen | Ziel + 3 Makro-Balken)
        item {
            MciNutritionOverviewCard(
                eatenKcal = totalKcal,
                targetKcal = profile.targetCalories,
                proteinG = totalProtein,
                targetProteinG = profile.targetProtein,
                carbsG = totalCarbs,
                targetCarbsG = profile.targetCarbs,
                fatG = totalFat,
                targetFatG = profile.targetFat
            )
        }

        // 3. Scanner & Foto-Aktionen
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedButton(onClick = { showScanner = true }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Barcode", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    FilledTonalButton(onClick = { labelPhotoLauncher.launch(null) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nährwert-Foto", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = { cameraPhotoLauncher.launch(null) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Teller-Foto", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = { imagePickerLauncher.launch("image/*") }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Galerie", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    OutlinedButton(onClick = { vm.copyPreviousDayFoodLogs() }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text("Vortag", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (isLoading) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        // 4. Angeheftete Frühstücks- & Müsli-Favoriten
        val pinnedBreakfastFoods = savedFoods.filter { it.isPinned && isTypicalBreakfastItem(it.name) }
        if (pinnedBreakfastFoods.isNotEmpty()) {
            item {
                Text("FRÜHSTÜCK & MÜSLI-FAVORITEN ★", style = MaterialTheme.typography.labelSmall, color = MutedText)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pinnedBreakfastFoods, key = { "pin_${it.id}" }) { food ->
                        val f = food.defaultPortionGrams / 100f
                        McSlot(
                            modifier = Modifier.clickable {
                                vm.logFood(
                                    name = food.name,
                                    grams = food.defaultPortionGrams,
                                    calories = (food.kcalPer100g * f).roundToInt(),
                                    protein = food.proteinPer100g * f,
                                    carbs = food.carbsPer100g * f,
                                    fat = food.fatPer100g * f,
                                    source = "FAV",
                                    mealCategory = "BREAKFAST",
                                    date = dateStr
                                )
                            }
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("★ ${food.name}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${food.defaultPortionGrams.roundToInt()}g • ${(food.kcalPer100g * f).roundToInt()} kcal • ${(food.proteinPer100g * f).roundToInt()}g P",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. MAHLZEITEN im MCI-Stil (Kreis-Icon links + Titel, kcal & geloggte Items + rundes '+' rechts)
        item {
            Text("MAHLZEITEN", style = MaterialTheme.typography.labelMedium, color = MutedText)
        }

        items(SeedData.mealCategories, key = { it.first }) { (catCode, catLabel) ->
            val mealLogs = foodLogs.filter { it.mealCategory == catCode }
            val mealKcal = mealLogs.sumOf { it.calories }
            val mealIcon = when (catCode) {
                "BREAKFAST" -> Icons.Default.FreeBreakfast
                "LUNCH" -> Icons.Default.LunchDining
                "DINNER" -> Icons.Default.DinnerDining
                "PRE_WORKOUT" -> Icons.Default.Bolt
                else -> Icons.Default.Cookie
            }

            McCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = SurfaceAlt,
                                border = BorderStroke(2.dp, if (mealKcal > 0) AccentGreen else CardBorder)
                            ) {
                                Icon(
                                    imageVector = mealIcon,
                                    contentDescription = null,
                                    tint = if (mealKcal > 0) AccentGreen else MutedText,
                                    modifier = Modifier.padding(10.dp).size(20.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(catLabel, style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                    if (mealKcal > 0) {
                                        Text(
                                            "$mealKcal kcal",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OnBgColor
                                        )
                                    }
                                }
                                if (mealLogs.isNotEmpty()) {
                                    Text(
                                        mealLogs.joinToString(", ") { it.name },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = SurfaceAlt,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .size(34.dp)
                                .clickable {
                                    activeMealCategory = catCode
                                    showAddToMealDialog = true
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Hinzufügen", tint = OnBgColor, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (mealLogs.isNotEmpty()) {
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.28f))
                        mealLogs.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${entry.name} (${entry.grams.roundToInt()}g)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${entry.calories} kcal • ${entry.protein.roundToInt()}g P • ${entry.carbs.roundToInt()}g C • ${entry.fat.roundToInt()}g F",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedText
                                    )
                                }
                                IconButton(onClick = { vm.deleteFoodLog(entry) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp), tint = MutedText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Wassertracker
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Text("Wasser ($dateLabel)", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "${"%.2f".format(totalWaterMl / 1000f)} L / ${"%.2f".format(profile.waterGoalMl / 1000f)} L",
                            color = AccentBlue,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    McXpBar(progress = totalWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1), color = AccentBlue, height = 8.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(250, 500, 750).forEach { ml ->
                            FilledTonalButton(onClick = { vm.addWater(ml, dateStr) }, modifier = Modifier.weight(1f)) {
                                Text("+${ml} ml")
                            }
                        }
                    }
                }
            }
        }

        // 7. Koffein-Tracker
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocalCafe, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                            Text("Koffein (Vor / Nach 12:00)", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            "${caffeineSummary.totalMg} / ${profile.caffeineLimitMg} mg",
                            color = if (caffeineSummary.totalMg > profile.caffeineLimitMg) AccentRed else AccentGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("VOR 12:00 UHR", style = MaterialTheme.typography.labelSmall, color = AccentAmber)
                                Text("${caffeineSummary.beforeNoonMg} mg", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("NACH 12:00 UHR", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                                Text("${caffeineSummary.afterNoonMg} mg", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }

                    val bedStr = "%02d:%02d".format(profile.bedtimeHour, profile.bedtimeMinute)
                    val sleepColor = when {
                        caffeineSummary.remainingAtBedtimeMg <= 45 -> AccentAmber
                        caffeineSummary.remainingAtBedtimeMg <= 95 -> AccentGreen
                        else -> AccentRed
                    }
                    McSlot(
                        containerColor = sleepColor.copy(alpha = 0.14f),
                        borderColor = sleepColor.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text("Aktiv zur Schlafenszeit ($bedStr Uhr): ca. ${caffeineSummary.remainingAtBedtimeMg} mg", fontWeight = FontWeight.Bold, color = sleepColor, style = MaterialTheme.typography.labelMedium)
                            Text(caffeineSummary.sleepStatusLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedBefore12, onClick = { selectedBefore12 = true }, label = { Text("Vor 12:00") })
                        FilterChip(selected = !selectedBefore12, onClick = { selectedBefore12 = false }, label = { Text("Nach 12:00") })
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        caffeinePresets.forEach { (drinkName, defaultMg) ->
                            FilterChip(
                                selected = selectedCaffeineSource == drinkName,
                                onClick = {
                                    selectedCaffeineSource = drinkName
                                    customCaffeineMg = defaultMg.toString()
                                },
                                label = { Text(drinkName, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customCaffeineMg,
                            onValueChange = { customCaffeineMg = it },
                            label = { Text("mg ($selectedCaffeineSource)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = {
                            val mg = customCaffeineMg.toIntOrNull() ?: 0
                            if (mg > 0) vm.addCaffeine(selectedCaffeineSource, mg, selectedBefore12, dateStr)
                        }) { Text("+ Loggen") }
                    }

                    caffeineLogs.forEach { entry ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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

        // 8. Supplements
        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Supplements ($dateLabel)", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { showAddSuppDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }
                    supplements.forEach { supp ->
                        val isChecked = supplementChecks.any { it.supplementId == supp.id }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(checked = isChecked, onCheckedChange = { vm.toggleSupplementCheck(supp.id, isChecked, dateStr) })
                                Column {
                                    Text(supp.name, fontWeight = FontWeight.SemiBold)
                                    if (supp.dosage.isNotBlank()) Text(supp.dosage, style = MaterialTheme.typography.bodySmall, color = MutedText)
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

        item {
            OutlinedButton(
                onClick = { showSaveComboDialog = true },
                enabled = foodLogs.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Diesen Tag als Kombi-Vorlage speichern") }
        }
    }
}
