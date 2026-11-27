package com.apexfit.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.RecipeEntity
import com.apexfit.app.data.ShoppingItemEntity
import kotlin.math.roundToInt

@Composable
fun RecipesAndShoppingScreen(
    vm: ApexViewModel,
    recipes: List<RecipeEntity>,
    shoppingList: List<ShoppingItemEntity>
) {
    var showShoppingMode by remember { mutableStateOf(false) }
    var showCreateRecipeDialog by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf("Alle") }
    var sortCriterion by remember { mutableStateOf("PROTEIN_DESC") }
    var expandedRecipeId by remember { mutableStateOf<Long?>(null) }

    val categories = listOf("Alle", "Meal Prep", "Frühstück", "Pre/Post-Workout", "Quick", "Eigenes")
    val sortOptions = listOf(
        "PROTEIN_DESC" to "Meistes Protein",
        "KCAL_ASC" to "Wenigste Kalorien",
        "TIME_ASC" to "Schnellste Zeit",
        "RATIO_DESC" to "Beste Protein/kcal Ratio"
    )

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
            title = { Text("Eigenes Rezept anlegen") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(value = rTitle, onValueChange = { rTitle = it }, label = { Text("Titel") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Meal Prep", "Frühstück", "Pre/Post-Workout", "Quick", "Eigenes")) { c ->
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
                    item {
                        OutlinedTextField(
                            value = rIngs,
                            onValueChange = { rIngs = it },
                            label = { Text("Zutaten (eine pro Zeile)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = rSteps,
                            onValueChange = { rSteps = it },
                            label = { Text("Zubereitung (ein Schritt pro Zeile)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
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

    val displayedRecipes = remember(recipes, selectedCategory, sortCriterion) {
        val base = if (selectedCategory == "Alle") recipes else recipes.filter { it.category == selectedCategory }
        when (sortCriterion) {
            "PROTEIN_DESC" -> base.sortedByDescending { it.protein }
            "KCAL_ASC" -> base.sortedBy { it.calories }
            "TIME_ASC" -> base.sortedBy { it.prepMinutes }
            "RATIO_DESC" -> base.sortedByDescending { it.proteinPer100Kcal }
            else -> base
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Umschalter Rezepte vs. Einkaufsliste
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showShoppingMode,
                    onClick = { showShoppingMode = false },
                    label = { Text("Rezepte (${recipes.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showShoppingMode,
                    onClick = { showShoppingMode = true },
                    label = { Text("Einkaufsliste (${shoppingList.count { !it.isChecked }})") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (showShoppingMode) {
            item {
                var newItem by remember { mutableStateOf("") }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newItem,
                        onValueChange = { newItem = it },
                        label = { Text("Zutat manuell hinzufügen...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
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
                item {
                    Text(
                        "Noch leer – tippe bei einem Rezept auf 'Einkaufsliste', um alle Zutaten automatisch zu übernehmen.",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                items(shoppingList, key = { it.id }) { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(10.dp)) {
                        Row(
                            Modifier.padding(10.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = item.isChecked, onCheckedChange = { vm.toggleShoppingItem(item) })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.ingredient,
                                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.isChecked) Color.Gray else Color.White
                                )
                                Text(item.sourceRecipe, style = MaterialTheme.typography.labelSmall, color = AccentBlue)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sortierbare High-Protein Rezepte", fontWeight = FontWeight.Bold)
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
                                Text(
                                    label,
                                    color = if (sortCriterion == key) AccentGreen else Color.White,
                                    fontWeight = if (sortCriterion == key) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }

            items(displayedRecipes, key = { it.id }) { recipe ->
                val isExpanded = expandedRecipeId == recipe.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.clickable { expandedRecipeId = if (isExpanded) null else recipe.id }
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(recipe.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${recipe.prepMinutes} Min.", color = AccentBlue, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            "${recipe.calories} kcal • ${recipe.protein.roundToInt()}g P • ${recipe.carbs.roundToInt()}g C • ${recipe.fat.roundToInt()}g F (${"%.1f".format(recipe.proteinPer100Kcal)}g P/100 kcal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentGreen
                        )

                        if (isExpanded) {
                            HorizontalDivider(color = Color.DarkGray)
                            Text("Zutaten:", fontWeight = FontWeight.SemiBold)
                            recipe.ingredientsList().forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text("Zubereitung:", fontWeight = FontWeight.SemiBold)
                            recipe.stepsList().forEachIndexed { idx, s -> Text("${idx + 1}. $s", style = MaterialTheme.typography.bodySmall) }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    vm.logFood(
                                        name = recipe.title,
                                        grams = 450f,
                                        calories = recipe.calories,
                                        protein = recipe.protein,
                                        carbs = recipe.carbs,
                                        fat = recipe.fat,
                                        source = "RECIPE"
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Heute tracken") }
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
