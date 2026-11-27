package com.apexfit.app.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.ComboMealEntity
import com.apexfit.app.data.FoodLogEntity
import com.apexfit.app.data.SavedFoodEntity
import kotlin.math.roundToInt

@Composable
fun NutritionTrackerScreen(
    vm: ApexViewModel,
    foodLogs: List<FoodLogEntity>,
    savedFoods: List<SavedFoodEntity>,
    comboMeals: List<ComboMealEntity>
) {
    val context = LocalContext.current
    val scannedProduct by vm.scannedProduct.collectAsState()
    val photoEstimate by vm.photoEstimate.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    var showScanner by remember { mutableStateOf(false) }
    var showCreateFoodDialog by remember { mutableStateOf(false) }
    var showSaveComboDialog by remember { mutableStateOf(false) }
    var photoHint by remember { mutableStateOf("") }
    var searchSavedQuery by remember { mutableStateOf("") }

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

    // Gescanntes Barcode-Produkt Dialog
    scannedProduct?.let { prod ->
        var gramsStr by remember { mutableStateOf("100") }
        var saveToLib by remember { mutableStateOf(true) }
        val g = gramsStr.toFloatOrNull() ?: 100f
        val factor = g / 100f

        AlertDialog(
            onDismissRequest = { vm.clearScannedProduct() },
            title = { Text(prod.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (prod.brand.isNotBlank()) Text("Marke: ${prod.brand}", color = Color.LightGray)
                    Text("Pro 100g: ${prod.kcalPer100g.roundToInt()} kcal | ${prod.proteinPer100g}g P | ${prod.carbsPer100g}g C | ${prod.fatPer100g}g F")
                    OutlinedTextField(
                        value = gramsStr,
                        onValueChange = { gramsStr = it },
                        label = { Text("Menge (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text(
                        "Portion (${g.roundToInt()}g): ${(prod.kcalPer100g * factor).roundToInt()} kcal • ${(prod.proteinPer100g * factor).roundToInt()}g P",
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveToLib, onCheckedChange = { saveToLib = it })
                        Text("In 'Gespeicherte Lebensmittel' merken")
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
                        alsoSaveToLibrary = saveToLib
                    )
                    vm.clearScannedProduct()
                }) { Text("Tracken") }
            },
            dismissButton = { TextButton(onClick = { vm.clearScannedProduct() }) { Text("Abbrechen") } }
        )
    }

    // KI-Foto-Analyse Dialog
    photoEstimate?.let { est ->
        var name by remember { mutableStateOf(est.mealName) }
        var kcal by remember { mutableStateOf(est.calories.toString()) }
        var prot by remember { mutableStateOf(est.protein.roundToInt().toString()) }
        var carbs by remember { mutableStateOf(est.carbs.roundToInt().toString()) }
        var fat by remember { mutableStateOf(est.fat.roundToInt().toString()) }
        var saveAsFood by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { vm.clearPhotoEstimate() },
            title = { Text("KI-Foto-Nährwertanalyse") },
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveAsFood, onCheckedChange = { saveAsFood = it })
                        Text("Als Lebensmittel abspeichern")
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
                        alsoSaveToLibrary = saveAsFood
                    )
                    vm.clearPhotoEstimate()
                }) { Text("Übernehmen") }
            },
            dismissButton = { TextButton(onClick = { vm.clearPhotoEstimate() }) { Text("Verwerfen") } }
        )
    }

    // Neues Lebensmittel speichern
    if (showCreateFoodDialog) {
        var fName by remember { mutableStateOf("") }
        var fBrand by remember { mutableStateOf("") }
        var fKcal by remember { mutableStateOf("") }
        var fProt by remember { mutableStateOf("") }
        var fCarbs by remember { mutableStateOf("") }
        var fFat by remember { mutableStateOf("") }
        var fPortion by remember { mutableStateOf("100") }

        AlertDialog(
            onDismissRequest = { showCreateFoodDialog = false },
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
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (fName.isNotBlank()) {
                        vm.saveCustomFood(
                            SavedFoodEntity(
                                name = fName.trim(),
                                brand = fBrand.trim(),
                                kcalPer100g = fKcal.toFloatOrNull() ?: 0f,
                                proteinPer100g = fProt.toFloatOrNull() ?: 0f,
                                carbsPer100g = fCarbs.toFloatOrNull() ?: 0f,
                                fatPer100g = fFat.toFloatOrNull() ?: 0f,
                                defaultPortionGrams = fPortion.toFloatOrNull() ?: 100f
                            )
                        )
                        showCreateFoodDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showCreateFoodDialog = false }) { Text("Abbrechen") } }
        )
    }

    // Heutige Einträge als Kombi-Mahlzeit speichern
    if (showSaveComboDialog) {
        var comboName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveComboDialog = false },
            title = { Text("Als Kombi-Mahlzeit speichern") },
            text = {
                OutlinedTextField(
                    value = comboName,
                    onValueChange = { comboName = it },
                    label = { Text("Name (z. B. Standard-Frühstück)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveTodayAsComboMeal(comboName)
                    showSaveComboDialog = false
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showSaveComboDialog = false }) { Text("Abbrechen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KI-Foto, Barcode & Vortag kopieren
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("KI-Foto, Barcode & Schnellaktionen", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = photoHint,
                        onValueChange = { photoHint = it },
                        label = { Text("Optionaler Hinweis fürs Foto (z. B. 220g Rind + Süßkartoffel)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { cameraPhotoLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Foto")
                        }
                        FilledTonalButton(onClick = { imagePickerLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                            Text("Galerie")
                        }
                        Button(
                            onClick = { showScanner = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan")
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.copyYesterdayFoodLogs() }, modifier = Modifier.weight(1f)) {
                            Text("Vortag kopieren", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = { showSaveComboDialog = true },
                            enabled = foodLogs.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Tag als Kombi sichern", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Kombi-Mahlzeiten (Vorlagen)
        item {
            Text("Kombi-Mahlzeiten (${comboMeals.size})", fontWeight = FontWeight.Bold)
        }
        items(comboMeals, key = { "combo_${it.id}" }) { meal ->
            var portionFactor by remember { mutableStateOf("1.0") }
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(12.dp)) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(meal.name, fontWeight = FontWeight.Bold)
                        Text(meal.ingredientsSummary, style = MaterialTheme.typography.bodySmall, color = Color.LightGray, maxLines = 2)
                        Text(
                            "${meal.calories} kcal • ${meal.protein.roundToInt()}g P • ${meal.carbs.roundToInt()}g C • ${meal.fat.roundToInt()}g F",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentGreen
                        )
                    }
                    OutlinedTextField(
                        value = portionFactor,
                        onValueChange = { portionFactor = it },
                        label = { Text("x") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(64.dp),
                        singleLine = true
                    )
                    Button(onClick = {
                        val f = portionFactor.replace(",", ".").toFloatOrNull() ?: 1f
                        vm.logFood(
                            name = meal.name,
                            grams = meal.totalGrams * f,
                            calories = (meal.calories * f).roundToInt(),
                            protein = meal.protein * f,
                            carbs = meal.carbs * f,
                            fat = meal.fat * f,
                            source = "COMBO"
                        )
                    }) { Text("+") }
                }
            }
        }

        // Gespeicherte Lebensmittel Bibliothek
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gespeicherte Lebensmittel (${savedFoods.size})", fontWeight = FontWeight.Bold)
                FilledTonalButton(onClick = { showCreateFoodDialog = true }) { Text("+ Neu speichern") }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchSavedQuery,
                onValueChange = { searchSavedQuery = it },
                label = { Text("Lebensmittel durchsuchen...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        val filteredFoods = savedFoods.filter {
            it.name.contains(searchSavedQuery, ignoreCase = true) ||
                it.brand.contains(searchSavedQuery, ignoreCase = true)
        }

        items(filteredFoods, key = { "saved_${it.id}" }) { food ->
            var grams by remember { mutableStateOf(food.defaultPortionGrams.roundToInt().toString()) }
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(12.dp)) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(food.name, fontWeight = FontWeight.Bold)
                        Text(
                            "${food.kcalPer100g.roundToInt()} kcal • ${food.proteinPer100g}g P / 100g",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it },
                        label = { Text("g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(76.dp),
                        singleLine = true
                    )
                    Button(onClick = {
                        val g = grams.toFloatOrNull() ?: food.defaultPortionGrams
                        val f = g / 100f
                        vm.logFood(
                            name = food.name,
                            grams = g,
                            calories = (food.kcalPer100g * f).roundToInt(),
                            protein = food.proteinPer100g * f,
                            carbs = food.carbsPer100g * f,
                            fat = food.fatPer100g * f,
                            source = "SAVED"
                        )
                    }) { Text("+") }
                }
            }
        }

        // Heute getrackt
        item { Text("Heute getrackt (${foodLogs.size})", fontWeight = FontWeight.Bold) }
        items(foodLogs, key = { "log_${it.id}" }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(12.dp)) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${item.name} (${item.grams.roundToInt()}g)", fontWeight = FontWeight.SemiBold)
                        Text(
                            "${item.calories} kcal • ${item.protein.roundToInt()}g P • ${item.carbs.roundToInt()}g C • ${item.fat.roundToInt()}g F [${item.source}]",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                    IconButton(onClick = { vm.deleteFoodLog(item) }) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                    }
                }
            }
        }
    }
}
