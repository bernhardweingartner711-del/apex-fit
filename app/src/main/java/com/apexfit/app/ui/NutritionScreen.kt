package com.apexfit.app.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
    var subTab by remember { mutableIntStateOf(0) } // 0=Tracker, 1=Rezepte, 2=Einkauf

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Essen") }, modifier = Modifier.weight(1f))
            FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Rezepte (${recipes.size})") }, modifier = Modifier.weight(1.2f))
            FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text("Einkauf (${shoppingList.count { !it.isChecked }})") }, modifier = Modifier.weight(1.1f))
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
            2 -> RecipesAndShoppingScreen(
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

    // Koffein States (direkt im Essen-Tab integriert!)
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

    if (showScanner) {
        BarcodeScannerDialog(
            onBarcodeDetected = { code ->
                showScanner = false
                vm.lookupBarcode(code)
            },
            onDismiss = { showScanner = false }
        )
    }

    // Gescanntes / Online gefundenes Produkt Dialog
    scannedProduct?.let { prod ->
        var gramsStr by remember { mutableStateOf("100") }
        var saveToLib by remember { mutableStateOf(true) }
        val g = gramsStr.replace(",", ".").toFloatOrNull() ?: 100f
        val factor = g / 100f
        val mealTitle = SeedData.mealCategories.firstOrNull { it.first == activeMealCategory }?.second ?: "Snack"

        AlertDialog(
            onDismissRequest = { vm.clearScannedProduct() },
            containerColor = CardBg,
            title = { Text("${prod.name} → $mealTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prod.brand.isNotBlank()) Text("Marke: ${prod.brand}", color = MutedText)
                    Text("Pro 100g: ${prod.kcalPer100g.roundToInt()} kcal | ${prod.proteinPer100g}g P | ${prod.carbsPer100g}g C | ${prod.fatPer100g}g F")
                    OutlinedTextField(value = gramsStr, onValueChange = { gramsStr = it }, label = { Text("Menge (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    Text(
                        "Portion (${g.roundToInt()}g): ${(prod.kcalPer100g * factor).roundToInt()} kcal • ${(prod.proteinPer100g * factor).roundToInt()}g P",
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveToLib, onCheckedChange = { saveToLib = it })
                        Text("In meine Lebensmittel speichern")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.logFood(
                        name = prod.name,
                        grams = g,
                        calories = (prod.kcalPer100g * factor).roundToInt(),
                        protein = prod.proteinPer100g * factor,
                        carbs = prod.carbsPer100g * factor,
                        fat = prod.fatPer100g * factor,
                        source = "BARCODE",
                        mealCategory = activeMealCategory,
                        date = dateStr,
                        alsoSaveToLibrary = saveToLib
                    )
                    vm.clearScannedProduct()
                }) { Text("Tracken") }
            },
            dismissButton = { TextButton(onClick = { vm.clearScannedProduct() }) { Text("Abbrechen") } }
        )
    }

    // KI-Foto Dialog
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

    // Direkte manuelle Makro-Schnelleingabe (v2.1!)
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
                    OutlinedTextField(value = qName, onValueChange = { qName = it }, label = { Text("Bezeichnung (z. B. Kantine / Burger)") }, singleLine = true)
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

    // Smart-Dialog: Lebensmittel/Online-Suche/Favoriten zu gewählter Mahlzeit hinzufügen
    if (showAddToMealDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val mealTitle = SeedData.mealCategories.firstOrNull { it.first == activeMealCategory }?.second ?: "Mahlzeit"
        val filteredSaved = savedFoods.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.brand.contains(searchQuery, ignoreCase = true)
        }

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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Scan", style = MaterialTheme.typography.labelSmall) }
                        FilledTonalButton(
                            onClick = {
                                showAddToMealDialog = false
                                cameraPhotoLauncher.launch(null)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Foto", style = MaterialTheme.typography.labelSmall) }
                        FilledTonalButton(
                            onClick = {
                                showAddToMealDialog = false
                                showQuickMacroDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Makros", style = MaterialTheme.typography.labelSmall) }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Lokal oder Online suchen...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { vm.searchOnlineProducts(searchQuery) },
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) { Icon(Icons.Default.Search, contentDescription = null) }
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

                        if (comboMeals.isNotEmpty() && searchQuery.isBlank()) {
                            item { Text("Kombi-Mahlzeiten:", style = MaterialTheme.typography.labelSmall, color = AccentGreen) }
                            items(comboMeals, key = { "dlg_combo_${it.id}" }) { meal ->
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

                        item { Text("Deine Lebensmittel (★ = Angeheftet):", style = MaterialTheme.typography.labelSmall, color = MutedText) }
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
        var fPortion by remember { mutableStateOf("100") }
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
                        Text("Direkt als Favorit anheften ★")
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
                                defaultPortionGrams = fPortion.toFloatOrNull() ?: 100f,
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
            text = { OutlinedTextField(value = comboName, onValueChange = { comboName = it }, label = { Text("Name (z. B. Standard-Tag)") }, singleLine = true) },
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
        // 1. DATUMS-UMSCHALTER (< Heute >)
        item {
            McCard {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.shiftNutritionDate(-1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Tag zurück")
                    }
                    TextButton(onClick = { vm.resetNutritionDateToToday() }) {
                        Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                    }
                    IconButton(onClick = { vm.shiftNutritionDate(+1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Tag vor")
                    }
                }
            }
        }

        // 2. GANZ OBEN: MCI-STYLE ZIEL-SLIDER-HUD (Kalorien, Protein, Carbs, Fett)
        item {
            McCard(borderColor = AccentGreen) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val phaseName = when (profile.goalPhase) {
                            "LEAN_BULK" -> "Lean Bulk"
                            "CUT" -> "Cut"
                            "ADAPTIVE" -> "Leistungs-Adaptiv"
                            else -> "Erhalt"
                        }
                        Text("Tagesziele ($phaseName)", style = MaterialTheme.typography.titleSmall, color = AccentGreen)
                        val kcalLeft = profile.targetCalories - totalKcal
                        Text(
                            if (kcalLeft >= 0) "$kcalLeft kcal offen" else "${-kcalLeft} kcal drüber",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (kcalLeft >= 0) AccentGreen else AccentRed
                        )
                    }

                    MacroGoalSliderRow("Kalorien", totalKcal.toFloat(), profile.targetCalories.toFloat(), "kcal", AccentGreen)
                    MacroGoalSliderRow("Protein", totalProtein, profile.targetProtein.toFloat(), "g", AccentAmber)
                    MacroGoalSliderRow("Kohlenhydrate", totalCarbs, profile.targetCarbs.toFloat(), "g", AccentBlue)
                    MacroGoalSliderRow("Fett", totalFat, profile.targetFat.toFloat(), "g", CardBorder)

                    // Schnellaktionen direkt unterm HUD
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { showScanner = true }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { cameraPhotoLauncher.launch(null) }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Foto", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { vm.copyPreviousDayFoodLogs() }, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.weight(1.1f)) {
                            Text("Vortag", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // 3. ANGEHEFTETE FAVORITEN (1-Klick-Tracken z. B. fürs tägliche Frühstück)
        val pinnedFoods = savedFoods.filter { it.isPinned }
        if (pinnedFoods.isNotEmpty()) {
            item {
                Text("Angeheftete Favoriten ★ (1-Klick)", style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pinnedFoods, key = { "pin_${it.id}" }) { food ->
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
                                    mealCategory = activeMealCategory,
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

        // 4. MAHLZEITEN WIE BEI MCI (Frühstück, Mittag, Abend, Snack, Pre-Workout)
        items(SeedData.mealCategories, key = { it.first }) { (catCode, catLabel) ->
            val mealLogs = foodLogs.filter { it.mealCategory == catCode }
            val mealKcal = mealLogs.sumOf { it.calories }
            val mealProt = mealLogs.sumOf { it.protein.toDouble() }.roundToInt()
            val mealCarbs = mealLogs.sumOf { it.carbs.toDouble() }.roundToInt()
            val mealFat = mealLogs.sumOf { it.fat.toDouble() }.roundToInt()

            McCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(catLabel, style = MaterialTheme.typography.titleSmall, color = OnBgColor)
                            Text(
                                "$mealKcal kcal • ${mealProt}g P • ${mealCarbs}g C • ${mealFat}g F",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (mealKcal > 0) AccentGreen else MutedText
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                activeMealCategory = catCode
                                showAddToMealDialog = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tracken", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (mealLogs.isNotEmpty()) {
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.35f))
                        mealLogs.forEach { entry ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${entry.name} (${entry.grams.roundToInt()}g)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${entry.calories} kcal • ${entry.protein.roundToInt()}g P • ${entry.carbs.roundToInt()}g C • ${entry.fat.roundToInt()}g F",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedText
                                    )
                                }
                                IconButton(onClick = { vm.deleteFoodLog(entry) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MutedText)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. WASSERTRACKER DIREKT IM ESSEN-TAB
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
                    McXpBar(progress = (totalWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1)), color = AccentBlue, height = 10.dp)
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

        // 6. KOFFEIN-TRACKER DIREKT IM ESSEN-TAB (Monster / Red Bull / Espresso + Schlaf-Kurve)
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

        // 7. SUPPLEMENTS DIREKT IM ESSEN-TAB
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

        // 8. Kombi speichern
        item {
            OutlinedButton(
                onClick = { showSaveComboDialog = true },
                enabled = foodLogs.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Diesen Tag als Kombi-Vorlage speichern")
            }
        }
    }
}
