package com.apexfit.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.*
import com.apexfit.app.domain.CaffeineDecayCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun createTempMealPhotoFile(context: Context): File {
    val dir = File(context.cacheDir, "meal_photos").apply { mkdirs() }
    return File(dir, "meal_${System.currentTimeMillis()}.jpg")
}

private fun decodeMealPhotoFile(file: File, maxDimension: Int = 1024): Bitmap? {
    if (!file.exists() || file.length() == 0L) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (bounds.outWidth / sample > maxDimension * 2 || bounds.outHeight / sample > maxDimension * 2) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val rawBmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null

    val rotationDegrees = runCatching {
        when (ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)

    return if (rotationDegrees != 0f) {
        val m = Matrix().apply { postRotate(rotationDegrees) }
        Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
    } else {
        rawBmp
    }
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
    // Wenn eine Mahlzeit angetippt wird, öffnet sich ein sauberer Untertab (kein kleines Pop-up!)
    var activeMealSubTab by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (activeMealSubTab != null) {
        val (mealCode, mealTitle) = activeMealSubTab!!
        MealDetailSubScreen(
            vm = vm,
            profile = profile,
            selectedDate = selectedDate,
            mealCode = mealCode,
            mealTitle = mealTitle,
            foodLogs = foodLogs,
            savedFoods = savedFoods,
            recipes = recipes,
            onBack = { activeMealSubTab = null }
        )
        return
    }

    var subTab by remember { mutableIntStateOf(0) } // Nur noch 0=Ernährung, 1=Rezepte (Einkauf & Meal-Prep € entfernt!)

    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Ernährung") }) }
            item { FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Rezepte (${recipes.size})") }) }
        }

        when (subTab) {
            0 -> NutritionOverviewContent(
                vm = vm,
                profile = profile,
                selectedDate = selectedDate,
                foodLogs = foodLogs,
                waterLogs = waterLogs,
                caffeineLogs = caffeineLogs,
                supplements = supplements,
                supplementChecks = supplementChecks,
                onOpenMeal = { code, title -> activeMealSubTab = code to title }
            )
            1 -> RecipesAndShoppingScreen(
                vm = vm,
                recipes = recipes,
                shoppingList = shoppingList,
                showShoppingOnly = false
            )
        }
    }
}

@Composable
private fun MealDetailSubScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    selectedDate: LocalDate,
    mealCode: String,
    mealTitle: String,
    foodLogs: List<FoodLogEntity>,
    savedFoods: List<SavedFoodEntity>,
    recipes: List<RecipeEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scannedProduct by vm.scannedProduct.collectAsState()
    val onlineSearchResults by vm.onlineSearchResults.collectAsState()
    val photoEstimate by vm.photoEstimate.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    val dateStr = selectedDate.toString()
    val totalDayKcal = foodLogs.sumOf { it.calories }
    val mealLogs = foodLogs.filter { it.mealCategory == mealCode }

    var filterTab by remember { mutableIntStateOf(0) } // 0=Zuletzt, 1=Häufig, 2=Favoriten, 3=Rezepte
    var searchQuery by remember { mutableStateOf("") }
    var showScanner by remember { mutableStateOf(false) }

    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }

    val aiFullPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        val f = pendingPhotoFile
        if (success && f != null) {
            val bmp = decodeMealPhotoFile(f, 1024)
            runCatching { f.delete() }
            if (bmp != null) {
                vm.analyzeFoodPhoto(bmp, searchQuery)
            }
        }
        pendingPhotoFile = null
    }

    fun launchFullResMealCamera() {
        val f = createTempMealPhotoFile(context)
        pendingPhotoFile = f
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
        aiFullPhotoLauncher.launch(uri)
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

    // Automatisches KI-Foto-Ergebnis (volle Auflösung + Portionsanpassung)
    photoEstimate?.let { est ->
        if (!est.isFood) {
            AlertDialog(
                onDismissRequest = { vm.clearPhotoEstimate() },
                containerColor = CardBg,
                shape = RoundedCornerShape(22.dp),
                title = { Text(est.mealName, style = MaterialTheme.typography.titleMedium, color = AccentAmber) },
                text = { Text(est.confidenceNote, style = MaterialTheme.typography.bodyMedium, color = OnBgColor) },
                confirmButton = {
                    Button(onClick = {
                        vm.clearPhotoEstimate()
                        launchFullResMealCamera()
                    }) { Text("Neues Foto") }
                },
                dismissButton = {
                    TextButton(onClick = { vm.clearPhotoEstimate() }) { Text("Schließen") }
                }
            )
        } else {
            val baseGrams = est.estimatedGrams.coerceAtLeast(1f)
            var adjustedGramsStr by remember(est) { mutableStateOf(baseGrams.roundToInt().toString()) }
            val chosenGrams = adjustedGramsStr.replace(",", ".").toFloatOrNull()?.coerceAtLeast(1f) ?: baseGrams
            val scale = chosenGrams / baseGrams
            val scaledKcal = (est.calories * scale).roundToInt()
            val scaledP = est.protein * scale
            val scaledC = est.carbs * scale
            val scaledF = est.fat * scale

            AlertDialog(
                onDismissRequest = { vm.clearPhotoEstimate() },
                containerColor = CardBg,
                shape = RoundedCornerShape(22.dp),
                title = {
                    Column {
                        Text("Mit AI erkannt", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                        Text(est.mealName, style = MaterialTheme.typography.titleMedium)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(est.confidenceNote, style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                        OutlinedTextField(
                            value = adjustedGramsStr,
                            onValueChange = { adjustedGramsStr = it },
                            label = { Text("Menge anpassen (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Menge: ${chosenGrams.roundToInt()} g", fontWeight = FontWeight.Bold, color = OnBgColor)
                                Text("$scaledKcal kcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = AccentGreen, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Proteine: ${scaledP.roundToInt()} g • Kohlenhydrate: ${scaledC.roundToInt()} g • Fette: ${scaledF.roundToInt()} g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        vm.logFood(
                            name = "${est.mealName} (AI)",
                            grams = chosenGrams,
                            calories = scaledKcal,
                            protein = scaledP,
                            carbs = scaledC,
                            fat = scaledF,
                            source = "PHOTO_AI",
                            mealCategory = mealCode,
                            date = dateStr
                        )
                        vm.clearPhotoEstimate()
                    }) { Text("Übernehmen") }
                },
                dismissButton = { TextButton(onClick = { vm.clearPhotoEstimate() }) { Text("Abbrechen") } }
            )
        }
    }

    // Barcode-Treffer
    scannedProduct?.let { prod ->
        var gramsStr by remember(prod) { mutableStateOf("100") }
        val g = gramsStr.replace(",", ".").toFloatOrNull() ?: 100f
        val f = g / 100f
        AlertDialog(
            onDismissRequest = { vm.clearScannedProduct() },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text(prod.name, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gramsStr,
                        onValueChange = { gramsStr = it },
                        label = { Text("Menge (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${(prod.kcalPer100g * f).roundToInt()} kcal • ${(prod.proteinPer100g * f).roundToInt()} g Proteine • ${(prod.carbsPer100g * f).roundToInt()} g Kohlenhydrate • ${(prod.fatPer100g * f).roundToInt()} g Fette",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentGreen
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.logFood(
                        name = prod.name,
                        grams = g,
                        calories = (prod.kcalPer100g * f).roundToInt(),
                        protein = prod.proteinPer100g * f,
                        carbs = prod.carbsPer100g * f,
                        fat = prod.fatPer100g * f,
                        source = "BARCODE",
                        mealCategory = mealCode,
                        date = dateStr,
                        alsoSaveToLibrary = true
                    )
                    vm.clearScannedProduct()
                }) { Text("Hinzufügen") }
            },
            dismissButton = { TextButton(onClick = { vm.clearScannedProduct() }) { Text("Abbrechen") } }
        )
    }

    val displayedFoods = remember(savedFoods, filterTab, searchQuery) {
        val base = when (filterTab) {
            2 -> savedFoods.filter { it.isPinned }
            else -> savedFoods
        }
        if (searchQuery.isBlank()) base else base.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(Modifier.fillMaxSize()) {
        // Header im MCI-Stil: < FRÜHSTÜCK   1259 / 2120 kcal
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Zurück", tint = OnBgColor)
                }
                Text(mealTitle.uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = OnBgColor)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceAlt,
                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.7f))
            ) {
                Text(
                    "$totalDayKcal / ${profile.targetCalories} kcal",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelMedium,
                    color = OnBgColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Unter-Reiter: Zuletzt | Häufig | Favoriten | Rezepte
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Zuletzt", "Häufig", "Favoriten", "Rezepte").forEachIndexed { idx, lbl ->
                item {
                    FilterChip(
                        selected = filterTab == idx,
                        onClick = { filterTab = idx },
                        label = { Text(lbl, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }

        if (isLoading) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AccentGreen)
                Text("KI analysiert Foto / Produkt...", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
            }
        }

        // Liste
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (mealLogs.isNotEmpty()) {
                item { Text("HEUTE IN $mealTitle".uppercase(), style = MaterialTheme.typography.labelSmall, color = MutedText) }
                items(mealLogs, key = { "logged_${it.id}" }) { entry ->
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, fontWeight = FontWeight.Bold, color = OnBgColor)
                                Text(
                                    "${entry.calories} kcal · ${entry.grams.roundToInt()} g • ${entry.protein.roundToInt()} g Proteine",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                            IconButton(onClick = { vm.deleteFoodLog(entry) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Löschen", tint = MutedText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (onlineSearchResults.isNotEmpty()) {
                item { Text("ONLINE-TREFFER", style = MaterialTheme.typography.labelSmall, color = AccentBlue) }
                items(onlineSearchResults) { prod ->
                    McSlot(modifier = Modifier.fillMaxWidth().clickable { vm.selectScannedProduct(prod) }) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(prod.name, fontWeight = FontWeight.Bold, color = OnBgColor)
                                Text("${prod.kcalPer100g.roundToInt()} kcal · 100 g • ${prod.proteinPer100g.roundToInt()} g Proteine", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = AccentGreen)
                        }
                    }
                }
            }

            if (filterTab == 3) {
                items(recipes, key = { "rec_${it.id}" }) { rec ->
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rec.title, fontWeight = FontWeight.Bold, color = OnBgColor)
                                Text("${rec.calories} kcal • ${rec.protein.roundToInt()} g Proteine • ${rec.carbs.roundToInt()} g Kohlenhydrate • ${rec.fat.roundToInt()} g Fette", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            IconButton(onClick = {
                                vm.logFood(rec.title, 350f, rec.calories, rec.protein, rec.carbs, rec.fat, "RECIPE", mealCode, dateStr)
                            }) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Hinzufügen", tint = AccentGreen)
                            }
                        }
                    }
                }
            } else {
                item { Text("AUSWAHL", style = MaterialTheme.typography.labelSmall, color = MutedText) }
                items(displayedFoods, key = { "food_${it.id}" }) { food ->
                    val f = food.defaultPortionGrams / 100f
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(food.name, fontWeight = FontWeight.Bold, color = OnBgColor)
                                    if (food.isPinned) Icon(Icons.Default.Favorite, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    "${(food.kcalPer100g * f).roundToInt()} kcal · ${food.defaultPortionGrams.roundToInt()} g • ${(food.proteinPer100g * f).roundToInt()} g Proteine",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                            IconButton(onClick = {
                                vm.logFood(
                                    name = food.name,
                                    grams = food.defaultPortionGrams,
                                    calories = (food.kcalPer100g * f).roundToInt(),
                                    protein = food.proteinPer100g * f,
                                    carbs = food.carbsPer100g * f,
                                    fat = food.fatPer100g * f,
                                    source = "SAVED",
                                    mealCategory = mealCode,
                                    date = dateStr
                                )
                            }) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = "Hinzufügen", tint = OnBgColor)
                            }
                        }
                    }
                }
            }
        }

        // Schwebende Bottom-Leiste wie im Screenshot: Suche + Barcode + KI-Kamera
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Suche") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { vm.searchOnlineProducts(searchQuery) }) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Online suchen", tint = AccentGreen)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(onClick = { showScanner = true }, modifier = Modifier.size(50.dp)) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Barcode")
            }
            FilledIconButton(onClick = { launchFullResMealCamera() }, modifier = Modifier.size(50.dp)) {
                Icon(Icons.Default.CameraAlt, contentDescription = "KI-Foto")
            }
        }
    }
}

@Composable
private fun NutritionOverviewContent(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    selectedDate: LocalDate,
    foodLogs: List<FoodLogEntity>,
    waterLogs: List<WaterLogEntity>,
    caffeineLogs: List<CaffeineLogEntity>,
    supplements: List<SupplementItemEntity>,
    supplementChecks: List<SupplementCheckEntity>,
    onOpenMeal: (String, String) -> Unit
) {
    val dateStr = selectedDate.toString()
    val dateLabel = when (selectedDate) {
        LocalDate.now() -> "Heute"
        LocalDate.now().minusDays(1) -> "Gestern"
        LocalDate.now().plusDays(1) -> "Morgen"
        else -> selectedDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }

    val context = LocalContext.current
    var showAddSuppDialog by remember { mutableStateOf(false) }
    var editScheduleTarget by remember { mutableStateOf<SupplementItemEntity?>(null) }
    var showAllSupplements by remember { mutableStateOf(false) }
    var scheduleVersion by remember { mutableIntStateOf(0) }

    // Monster Ultra = 150 mg!
    val caffeinePresets = remember { listOf("Monster Ultra" to 150, "Red Bull" to 80, "Espresso" to 65) }
    var selectedCaffeineSource by remember { mutableStateOf("Monster Ultra") }
    var customCaffeineMg by remember { mutableStateOf("150") }
    var selectedBefore12 by remember { mutableStateOf(true) }

    val totalKcal = foodLogs.sumOf { it.calories }
    val totalProtein = foodLogs.sumOf { it.protein.toDouble() }.toFloat()
    val totalCarbs = foodLogs.sumOf { it.carbs.toDouble() }.toFloat()
    val totalFat = foodLogs.sumOf { it.fat.toDouble() }.toFloat()
    val totalWaterMl = waterLogs.sumOf { it.amountMl }

    val caffeineSummary = remember(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute) {
        CaffeineDecayCalculator.evaluate(caffeineLogs, profile.bedtimeHour, profile.bedtimeMinute)
    }

    if (showAddSuppDialog) {
        var sName by remember { mutableStateOf("") }
        var sDose by remember { mutableStateOf("") }
        var sDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) }
        var sHour by remember { mutableIntStateOf(8) }
        var sMinute by remember { mutableIntStateOf(0) }

        AlertDialog(
            onDismissRequest = { showAddSuppDialog = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Supplement hinzufügen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sDose, onValueChange = { sDose = it }, label = { Text("Dosis (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SupplementSchedulePickerFields(
                        days = sDays,
                        onDaysChange = { sDays = it },
                        hour = sHour,
                        minute = sMinute,
                        onTimeChange = { h, m -> sHour = h; sMinute = m }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (sName.isNotBlank()) {
                        SupplementScheduleStore.saveForNewName(context, sName, SupplementSchedule(sDays, sHour, sMinute))
                        vm.addSupplement(sName, sDose)
                        scheduleVersion++
                        showAddSuppDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showAddSuppDialog = false }) { Text("Abbrechen") } }
        )
    }

    editScheduleTarget?.let { supp ->
        val existing = remember(supp, scheduleVersion) { SupplementScheduleStore.load(context, supp) }
        var sDays by remember(supp) { mutableStateOf(existing.daysOfWeek) }
        var sHour by remember(supp) { mutableIntStateOf(existing.hour) }
        var sMinute by remember(supp) { mutableIntStateOf(existing.minute) }

        AlertDialog(
            onDismissRequest = { editScheduleTarget = null },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Text("Einnahmezeit anpassen", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                    Text(supp.name, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                SupplementSchedulePickerFields(
                    days = sDays,
                    onDaysChange = { sDays = it },
                    hour = sHour,
                    minute = sMinute,
                    onTimeChange = { h, m -> sHour = h; sMinute = m }
                )
            },
            confirmButton = {
                Button(onClick = {
                    SupplementScheduleStore.saveForExisting(context, supp, SupplementSchedule(sDays, sHour, sMinute))
                    scheduleVersion++
                    editScheduleTarget = null
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editScheduleTarget = null }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.shiftNutritionDate(-1) }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Tag zurück") }
                TextButton(onClick = { vm.resetNutritionDateToToday() }) { Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = OnBgColor) }
                IconButton(onClick = { vm.shiftNutritionDate(+1) }) { Icon(Icons.Default.ChevronRight, contentDescription = "Tag vor") }
            }
        }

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

        item { Text("MAHLZEITEN", style = MaterialTheme.typography.labelMedium, color = MutedText) }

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

            McCard(modifier = Modifier.clickable { onOpenMeal(catCode, catLabel) }) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = SurfaceAlt,
                                border = BorderStroke(2.dp, if (mealKcal > 0) AccentGreen else CardBorder)
                            ) {
                                Icon(imageVector = mealIcon, contentDescription = null, tint = if (mealKcal > 0) AccentGreen else MutedText, modifier = Modifier.padding(10.dp).size(20.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(catLabel, style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                                    if (mealKcal > 0) {
                                        Text("$mealKcal kcal", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = AccentGreen)
                                    }
                                }
                                if (mealLogs.isNotEmpty()) {
                                    Text(mealLogs.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodySmall, color = MutedText, maxLines = 1)
                                }
                            }
                        }

                        // Kleines Zeichen neben der Mahlzeit: Gleiches vom Vortag übernehmen + Plus für Untertab
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { vm.copyMealFromPreviousDay(catCode) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = "Vom Vortag kopieren", tint = MutedText, modifier = Modifier.size(18.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = SurfaceAlt,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.size(34.dp).clickable { onOpenMeal(catCode, catLabel) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Öffnen", tint = OnBgColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    if (mealLogs.isNotEmpty()) {
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.25f))
                        mealLogs.forEach { entry ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${entry.name} (${entry.grams.roundToInt()} g)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${entry.calories} kcal • ${entry.protein.roundToInt()} g Proteine • ${entry.carbs.roundToInt()} g Kohlenhydrate • ${entry.fat.roundToInt()} g Fette",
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

        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.WaterDrop, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Text("Wasser ($dateLabel)", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${"%.2f".format(totalWaterMl / 1000f)} L / ${"%.2f".format(profile.waterGoalMl / 1000f)} L", color = AccentBlue, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    McXpBar(progress = totalWaterMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1), color = AccentBlue, height = 8.dp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(250, 500, 750).forEach { ml ->
                            FilledTonalButton(onClick = { vm.addWater(ml, dateStr) }, modifier = Modifier.weight(1f)) { Text("+${ml} ml") }
                        }
                    }
                }
            }
        }

        item {
            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocalCafe, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                            Text("Koffein (Vor / Nach 12:00)", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("${caffeineSummary.totalMg} mg heute", color = AccentGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedBefore12, onClick = { selectedBefore12 = true }, label = { Text("Vor 12:00 (${caffeineSummary.beforeNoonMg} mg)") })
                        FilterChip(selected = !selectedBefore12, onClick = { selectedBefore12 = false }, label = { Text("Nach 12:00 (${caffeineSummary.afterNoonMg} mg)") })
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        caffeinePresets.forEach { (drinkName, defaultMg) ->
                            FilterChip(
                                selected = selectedCaffeineSource == drinkName,
                                onClick = {
                                    selectedCaffeineSource = drinkName
                                    customCaffeineMg = defaultMg.toString()
                                },
                                label = { Text(drinkName, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = customCaffeineMg, onValueChange = { customCaffeineMg = it }, label = { Text("mg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                        Button(onClick = {
                            val mg = customCaffeineMg.toIntOrNull() ?: 0
                            if (mg > 0) vm.addCaffeine(selectedCaffeineSource, mg, selectedBefore12, dateStr)
                        }) { Text("+ Loggen") }
                    }

                    caffeineLogs.forEach { entry ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("• ${entry.label}: ${entry.amountMg} mg (${if (entry.hourOfDay < 12) "Vor 12:00" else "Nach 12:00"})", style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { vm.deleteCaffeine(entry) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            val scheduledPairs = remember(supplements, selectedDate, scheduleVersion) {
                supplements
                    .map { it to SupplementScheduleStore.load(context, it) }
                    .sortedBy { it.second.sortKey() }
            }
            val dueToday = scheduledPairs.filter { it.second.isDueOn(selectedDate) }
            val visibleSupps = if (showAllSupplements) scheduledPairs else dueToday

            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Supplements ($dateLabel)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (showAllSupplements) "Alle ${scheduledPairs.size} Supplements" else "${dueToday.size} von ${scheduledPairs.size} heute fällig",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (scheduledPairs.size != dueToday.size || showAllSupplements) {
                                TextButton(onClick = { showAllSupplements = !showAllSupplements }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                    Text(if (showAllSupplements) "Nur fällige" else "Alle", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = { showAddSuppDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = "Supplement hinzufügen")
                            }
                        }
                    }

                    if (visibleSupps.isEmpty()) {
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Für $dateLabel sind keine Supplements geplant.",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    } else {
                        visibleSupps.forEach { (supp, sched) ->
                            val isChecked = supplementChecks.any { it.supplementId == supp.id }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).clickable { editScheduleTarget = supp }
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { vm.toggleSupplementCheck(supp.id, isChecked, dateStr) }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(supp.name, fontWeight = FontWeight.SemiBold, color = OnBgColor)
                                        Text(
                                            "${sched.timeFormatted()} Uhr • ${sched.daysSummary()}",
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AccentBlue
                                        )
                                        if (supp.dosage.isNotBlank()) {
                                            Text(supp.dosage, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editScheduleTarget = supp }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Schedule, contentDescription = "Zeitplan ändern", tint = AccentGreen, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            SupplementScheduleStore.remove(context, supp)
                                            vm.deleteSupplement(supp)
                                            scheduleVersion++
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Löschen", modifier = Modifier.size(16.dp), tint = MutedText)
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


private data class SupplementSchedule(
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7), // 1=Mo .. 7=So
    val hour: Int = 8,
    val minute: Int = 0
) {
    val isDaily: Boolean get() = daysOfWeek.size == 7

    fun timeFormatted(): String = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun sortKey(): Int = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)

    fun isDueOn(date: LocalDate): Boolean = date.dayOfWeek.value in daysOfWeek

    fun daysSummary(): String {
        if (daysOfWeek.size == 7) return "Täglich"
        if (daysOfWeek.isEmpty()) return "Kein Tag"
        val labels = mapOf(1 to "Mo", 2 to "Di", 3 to "Mi", 4 to "Do", 5 to "Fr", 6 to "Sa", 7 to "So")
        return daysOfWeek.sorted().mapNotNull { labels[it] }.joinToString(", ")
    }
}

private object SupplementScheduleStore {
    private const val PREFS_NAME = "apex_supplement_schedules_v46"

    private fun defaultFor(supp: SupplementItemEntity): SupplementSchedule {
        val d = "${supp.name} ${supp.dosage}".lowercase()
        val hour = when {
            d.contains("abend") || d.contains("schlaf") || d.contains("magnesium") || d.contains("zink") -> 21
            d.contains("pre-workout") || d.contains("training") -> 17
            d.contains("mittag") -> 12
            else -> 8
        }
        return SupplementSchedule(daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7), hour = hour, minute = 0)
    }

    private fun encode(schedule: SupplementSchedule): String {
        val days = schedule.daysOfWeek.sorted().joinToString(",")
        return "$days|${schedule.hour.coerceIn(0, 23)}|${schedule.minute.coerceIn(0, 59)}"
    }

    private fun decode(raw: String): SupplementSchedule? {
        val parts = raw.split("|")
        if (parts.size != 3) return null
        val days = parts[0].split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
        val h = parts[1].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val m = parts[2].toIntOrNull()?.coerceIn(0, 59) ?: return null
        return SupplementSchedule(daysOfWeek = if (days.isEmpty()) setOf(1, 2, 3, 4, 5, 6, 7) else days, hour = h, minute = m)
    }

    fun load(context: Context, supp: SupplementItemEntity): SupplementSchedule {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val byId = prefs.getString("id_${supp.id}", null)
        if (byId != null) decode(byId)?.let { return it }
        val byName = prefs.getString("name_${supp.name.trim().lowercase()}", null)
        if (byName != null) {
            decode(byName)?.let { parsed ->
                prefs.edit().putString("id_${supp.id}", byName).apply()
                return parsed
            }
        }
        return defaultFor(supp)
    }

    fun saveForExisting(context: Context, supp: SupplementItemEntity, schedule: SupplementSchedule) {
        val encoded = encode(schedule)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("id_${supp.id}", encoded)
            .putString("name_${supp.name.trim().lowercase()}", encoded)
            .apply()
    }

    fun saveForNewName(context: Context, name: String, schedule: SupplementSchedule) {
        val encoded = encode(schedule)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("name_${name.trim().lowercase()}", encoded)
            .apply()
    }

    fun remove(context: Context, supp: SupplementItemEntity) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("id_${supp.id}")
            .remove("name_${supp.name.trim().lowercase()}")
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplementSchedulePickerFields(
    days: Set<Int>,
    onDaysChange: (Set<Int>) -> Unit,
    hour: Int,
    minute: Int,
    onTimeChange: (Int, Int) -> Unit
) {
    val allDays = setOf(1, 2, 3, 4, 5, 6, 7)
    val dayItems = listOf(1 to "Mo", 2 to "Di", 3 to "Mi", 4 to "Do", 5 to "Fr", 6 to "Sa", 7 to "So")
    var showClockDialog by remember { mutableStateOf(false) }

    if (showClockDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = hour.coerceIn(0, 23),
            initialMinute = minute.coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showClockDialog = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    "Uhrzeit wählen",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnBgColor
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onTimeChange(timePickerState.hour, timePickerState.minute)
                    showClockDialog = false
                }) { Text("Übernehmen") }
            },
            dismissButton = {
                TextButton(onClick = { showClockDialog = false }) { Text("Abbrechen") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("EINNAHME-TAGE", style = MaterialTheme.typography.labelSmall, color = MutedText)
        FilterChip(
            selected = days.size == 7,
            onClick = { onDaysChange(allDays) },
            label = { Text("Täglich (Mo – So)") }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(dayItems) { (dayNum, label) ->
                val selected = dayNum in days
                FilterChip(
                    selected = selected,
                    onClick = {
                        val next = if (selected) days - dayNum else days + dayNum
                        if (next.isNotEmpty()) onDaysChange(next)
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Text("UHRZEIT", style = MaterialTheme.typography.labelSmall, color = MutedText)
        McSlot(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showClockDialog = true }
        ) {
            Row(
                Modifier
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = AccentGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "%02d:%02d Uhr".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59)),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnBgColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Ändern", style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
