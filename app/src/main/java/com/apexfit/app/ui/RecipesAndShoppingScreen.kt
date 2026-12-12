package com.apexfit.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.RecipeEntity
import com.apexfit.app.data.SeedData
import com.apexfit.app.data.ShoppingItemEntity
import kotlin.math.roundToInt

@Composable
fun RecipesAndShoppingScreen(
    vm: ApexViewModel,
    recipes: List<RecipeEntity>,
    shoppingList: List<ShoppingItemEntity>,
    showShoppingOnly: Boolean = false
) {
    val importedRecipe by vm.importedRecipe.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    var showCreateRecipeDialog by remember { mutableStateOf(false) }
    var chefkochUrlInput by remember { mutableStateOf("") }
    var trackRecipeDialogTarget by remember { mutableStateOf<RecipeEntity?>(null) }

    var selectedCategory by remember { mutableStateOf("Alle") }
    var sortCriterion by remember { mutableStateOf("PROTEIN_DESC") }
    var expandedRecipeId by remember { mutableStateOf<Long?>(null) }

    val profile by vm.profile.collectAsState()
    val logged by vm.selectedDateFoodLogs.collectAsState()
    val date by vm.selectedNutritionDate.collectAsState()
    val config by com.apexfit.app.domain.WorkoutScheduleManager.scheduleState.collectAsState()
    val target = com.apexfit.app.domain.WorkoutRules.goalForDay(profile,config.trainingDays,date)
    val left = target.targetCalories - logged.sumOf { it.calories }
    val proteinLeft = (target.targetProtein - logged.sumOf { it.protein.toDouble() }).coerceAtLeast(0.0)
    val categories = listOf("Alle", "Meal Prep", "Frühstück", "Pre/Post-Workout", "Quick", "Importiert")
    val sortOptions = listOf(
        "FIT" to "Passt heute",
        "PROTEIN_DESC" to "Meistes Protein",
        "KCAL_ASC" to "Wenigste Kalorien",
        "TIME_ASC" to "Schnellste Zeit",
        "RATIO_DESC" to "Beste Protein/kcal Ratio"
    )

    // Dialog: Rezept in bestimmte Mahlzeit tracken
    trackRecipeDialogTarget?.let { recipe ->
        AlertDialog(
            onDismissRequest = { trackRecipeDialogTarget = null },
            containerColor = CardBg,
            title = { Text("In welche Mahlzeit?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${recipe.title} (${recipe.calories} kcal • ${recipe.protein.roundToInt()}g P)", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    SeedData.mealCategories.forEach { (code, label) ->
                        FilledTonalButton(
                            onClick = {
                                vm.logFood(
                                    name = recipe.title,
                                    grams = 450f,
                                    calories = recipe.calories,
                                    protein = recipe.protein,
                                    carbs = recipe.carbs,
                                    fat = recipe.fat,
                                    source = "RECIPE",
                                    mealCategory = code
                                )
                                trackRecipeDialogTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { trackRecipeDialogTarget = null }) { Text("Abbrechen") } }
        )
    }

    // Dialog: Importiertes Chefkoch-Rezept prüfen & speichern
    importedRecipe?.let { imp ->
        var rTitle by remember(imp) { mutableStateOf(imp.title) }
        var rMin by remember(imp) { mutableStateOf(imp.prepMinutes.toString()) }
        var rKcal by remember(imp) { mutableStateOf(imp.calories.toString()) }
        var rProt by remember(imp) { mutableStateOf(imp.protein.roundToInt().toString()) }
        var rCarbs by remember(imp) { mutableStateOf(imp.carbs.roundToInt().toString()) }
        var rFat by remember(imp) { mutableStateOf(imp.fat.roundToInt().toString()) }
        var rIngs by remember(imp) { mutableStateOf(imp.ingredientsText) }
        var rSteps by remember(imp) { mutableStateOf(imp.stepsText) }

        AlertDialog(
            onDismissRequest = { vm.clearImportedRecipe() },
            containerColor = CardBg,
            title = { Text("Chefkoch-Rezept importiert") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("Titel") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rMin, onValueChange = { rMin = it }, label = { Text("Min.") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rKcal, onValueChange = { rKcal = it }, label = { Text("kcal") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rProt, onValueChange = { rProt = it }, label = { Text("P (g)") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rCarbs, onValueChange = { rCarbs = it }, label = { Text("C (g)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rFat, onValueChange = { rFat = it }, label = { Text("F (g)") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item { OutlinedTextField(value = rIngs, onValueChange = { rIngs = it }, label = { Text("Zutaten") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = rSteps, onValueChange = { rSteps = it }, label = { Text("Zubereitung") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addCustomRecipe(
                        RecipeEntity(
                            title = rTitle.trim().ifBlank { "Importiertes Rezept" },
                            category = "Importiert",
                            prepMinutes = rMin.toIntOrNull() ?: 25,
                            calories = rKcal.toIntOrNull() ?: 550,
                            protein = rProt.toFloatOrNull() ?: 40f,
                            carbs = rCarbs.toFloatOrNull() ?: 50f,
                            fat = rFat.toFloatOrNull() ?: 16f,
                            ingredientsText = rIngs,
                            stepsText = rSteps,
                            isCustom = true
                        )
                    )
                    chefkochUrlInput = ""
                    vm.clearImportedRecipe()
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { vm.clearImportedRecipe() }) { Text("Abbrechen") } }
        )
    }

    if (showCreateRecipeDialog) {
        var rTitle by remember { mutableStateOf("") }
        var rCat by remember { mutableStateOf("Meal Prep") }
        var rMin by remember { mutableStateOf("15") }
        var rKcal by remember { mutableStateOf("550") }
        var rProt by remember { mutableStateOf("50") }
        var rCarbs by remember { mutableStateOf("45") }
        var rFat by remember { mutableStateOf("15") }
        var rIngs by remember { mutableStateOf("") }
        var rSteps by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateRecipeDialog = false },
            containerColor = CardBg,
            title = { Text("Eigenes Rezept anlegen") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("Titel") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Meal Prep", "Frühstück", "Pre/Post-Workout", "Quick")) { c ->
                                FilterChip(selected = rCat == c, onClick = { rCat = c }, label = { Text(c) })
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rMin, onValueChange = { rMin = it }, label = { Text("Min.") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rKcal, onValueChange = { rKcal = it }, label = { Text("kcal") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rProt, onValueChange = { rProt = it }, label = { Text("Prot (g)") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rCarbs, onValueChange = { rCarbs = it }, label = { Text("Carbs (g)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = rFat, onValueChange = { rFat = it }, label = { Text("Fett (g)") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item { OutlinedTextField(value = rIngs, onValueChange = { rIngs = it }, label = { Text("Zutaten (eine pro Zeile)") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = rSteps, onValueChange = { rSteps = it }, label = { Text("Zubereitung (ein Schritt pro Zeile)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (rTitle.isNotBlank()) {
                        vm.addCustomRecipe(
                            RecipeEntity(
                                title = rTitle.trim(),
                                category = rCat,
                                prepMinutes = rMin.toIntOrNull() ?: 15,
                                calories = rKcal.toIntOrNull() ?: 500,
                                protein = rProt.toFloatOrNull() ?: 40f,
                                carbs = rCarbs.toFloatOrNull() ?: 40f,
                                fat = rFat.toFloatOrNull() ?: 15f,
                                ingredientsText = rIngs.ifBlank { "Zutaten nach Wahl" },
                                stepsText = rSteps.ifBlank { "Nach Belieben zubereiten." },
                                isCustom = true
                            )
                        )
                        showCreateRecipeDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showCreateRecipeDialog = false }) { Text("Abbrechen") } }
        )
    }

    val displayedRecipes = remember(recipes, selectedCategory, sortCriterion,left,proteinLeft) {
        val base = if (selectedCategory == "Alle") recipes else recipes.filter { it.category == selectedCategory }
        when (sortCriterion) {
            "FIT" -> base.filter { it.calories in 1..left }.sortedBy { kotlin.math.abs(proteinLeft - it.protein) }
            "PROTEIN_DESC" -> base.sortedByDescending { it.protein }
            "KCAL_ASC" -> base.sortedBy { it.calories }
            "TIME_ASC" -> base.sortedBy { it.prepMinutes }
            "RATIO_DESC" -> base.sortedByDescending { it.proteinPer100Kcal }
            else -> base
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showShoppingOnly) {
            item {
                var newItem by remember { mutableStateOf("") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newItem, onValueChange = { newItem = it }, label = { Text("Zutat manuell hinzufügen...") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(onClick = {
                        if (newItem.isNotBlank()) {
                            vm.addManualShoppingItem(newItem)
                            newItem = ""
                        }
                    }) { Text("+") }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { vm.clearCheckedShoppingItems() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Abgehakte Einträge entfernen")
                }
            }

            if (shoppingList.isEmpty()) {
                item { Text("Noch leer – tippe bei einem Rezept auf 'Einkauf', um alle Zutaten zu übernehmen.", color = MutedText, style = MaterialTheme.typography.bodySmall) }
            } else {
                items(shoppingList, key = { it.id }) { item ->
                    McCard {
                        Row(Modifier.padding(10.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = item.isChecked, onCheckedChange = { vm.toggleShoppingItem(item) })
                            Column(Modifier.weight(1f)) {
                                Text(item.ingredient, textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None, color = if (item.isChecked) MutedText else OnBgColor)
                                Text(item.sourceRecipe, style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                            }
                        }
                    }
                }
            }
        } else {
            // Chefkoch.de Rezept-Importer
            item {
                McCard(borderColor = AccentBlue) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Link, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                            Text("Chefkoch.de Rezept importieren", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chefkochUrlInput,
                                onValueChange = { chefkochUrlInput = it },
                                label = { Text("https://www.chefkoch.de/rezepte/...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Button(
                                onClick = { vm.importChefkochUrl(chefkochUrlInput) },
                                enabled = chefkochUrlInput.startsWith("http") && !isLoading
                            ) { Text("Import") }
                        }
                        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("High-Protein Rezepte (${displayedRecipes.size})", style = MaterialTheme.typography.titleSmall)
                    FilledTonalButton(onClick = { showCreateRecipeDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Eigenes")
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sortOptions) { (key, label) ->
                        AssistChip(
                            onClick = { sortCriterion = key },
                            label = {
                                Text(label, color = if (sortCriterion == key) AccentGreen else OnBgColor, fontWeight = if (sortCriterion == key) FontWeight.Bold else FontWeight.Normal)
                            }
                        )
                    }
                }
            }

            if (sortCriterion=="FIT") item {
                Text(if(displayedRecipes.isEmpty()) "Kein Rezept im verbleibenden Budget." else "Bis $left kcal · nach fehlendem Protein sortiert",color=MutedText)
            }
            items(displayedRecipes, key = { it.id }) { recipe ->
                val isExpanded = expandedRecipeId == recipe.id
                McCard(modifier = Modifier.clickable { expandedRecipeId = if (isExpanded) null else recipe.id }) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(recipe.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text("${recipe.prepMinutes} Min.", color = AccentBlue, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            "${recipe.calories} kcal • ${recipe.protein.roundToInt()}g P • ${recipe.carbs.roundToInt()}g C • ${recipe.fat.roundToInt()}g F (${"%.1f".format(recipe.proteinPer100Kcal)}g P/100 kcal)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentGreen
                        )

                        if (isExpanded) {
                            HorizontalDivider(color = CardBorder.copy(alpha = 0.4f))
                            Text("Zutaten:", fontWeight = FontWeight.SemiBold)
                            recipe.ingredientsList().forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text("Zubereitung:", fontWeight = FontWeight.SemiBold)
                            recipe.stepsList().forEachIndexed { idx, s -> Text("${idx + 1}. $s", style = MaterialTheme.typography.bodySmall) }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { trackRecipeDialogTarget = recipe }, modifier = Modifier.weight(1f)) { Text("Tracken") }
                            OutlinedButton(onClick = { vm.addRecipeToShoppingList(recipe) }) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Einkauf")
                            }
                        }
                    }
                }
            }
        }
    }
}
