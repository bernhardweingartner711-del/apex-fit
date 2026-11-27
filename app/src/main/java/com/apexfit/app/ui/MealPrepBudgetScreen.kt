package com.apexfit.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

private data class MpZutat(
    val id: Int,
    val name: String,
    val kategorie: String,
    val packungG: Float,
    val preisEur: Float,
    val protein100g: Float,
    val kcal100g: Float
) {
    val proteinProEur: Float
        get() = if (preisEur > 0f) ((protein100g * packungG / 100f) / preisEur) else 0f
}

private data class MpGericht(
    val id: Int,
    val name: String,
    val kategorie: String,
    val zubereitungMin: Int,
    val zutaten: List<Pair<Int, Float>> // zutatId -> mengeG
)

private data class MpEinkaufItem(
    val zutat: MpZutat,
    val benoetigtG: Float,
    val packungen: Int,
    val kostenEur: Float
)

private object MpSeed {
    val defaultZutaten = listOf(
        MpZutat(1, "Magertopfen (Magerquark)", "Milchprodukte", 250f, 0.89f, 12.0f, 67f),
        MpZutat(2, "Skyr Natur", "Milchprodukte", 500f, 1.49f, 11.0f, 63f),
        MpZutat(3, "Hühnerbrustfilet", "Fleisch", 500f, 4.99f, 23.0f, 110f),
        MpZutat(4, "Putenfaschiertes mager", "Fleisch", 400f, 3.79f, 21.0f, 140f),
        MpZutat(5, "Rinderfaschiertes mager", "Fleisch", 400f, 4.49f, 20.0f, 175f),
        MpZutat(6, "Eier (10 Stk.)", "Eier", 600f, 2.99f, 13.0f, 143f),
        MpZutat(7, "Thunfisch im eig. Saft", "Fisch", 150f, 1.69f, 25.0f, 108f),
        MpZutat(8, "Lachsfilet (TK)", "Fisch", 250f, 4.49f, 20.0f, 208f),
        MpZutat(9, "Cottage Cheese", "Milchprodukte", 200f, 1.19f, 12.5f, 98f),
        MpZutat(10, "Feta Light", "Milchprodukte", 150f, 1.79f, 19.0f, 170f),
        MpZutat(11, "Mozzarella Light", "Milchprodukte", 125f, 1.19f, 20.0f, 165f),
        MpZutat(12, "Tofu Natur", "Pflanzlich", 400f, 2.29f, 15.0f, 144f),
        MpZutat(13, "Rote Linsen (trocken)", "Hülsenfrüchte", 500f, 1.69f, 25.0f, 340f),
        MpZutat(14, "Kichererbsen (Dose)", "Hülsenfrüchte", 265f, 0.99f, 7.5f, 130f),
        MpZutat(15, "Kidneybohnen (Dose)", "Hülsenfrüchte", 255f, 0.89f, 8.0f, 110f),
        MpZutat(16, "Whey Protein Pulver", "Supplements", 1000f, 24.90f, 78.0f, 380f),
        MpZutat(17, "Haferflocken", "Beilagen", 500f, 0.79f, 13.5f, 370f),
        MpZutat(18, "Basmatireis (trocken)", "Beilagen", 1000f, 2.29f, 7.5f, 350f),
        MpZutat(19, "Vollkornnudeln (trocken)", "Beilagen", 500f, 1.29f, 13.0f, 345f),
        MpZutat(20, "Kartoffeln", "Beilagen", 2000f, 2.49f, 2.0f, 77f),
        MpZutat(21, "Süßkartoffeln", "Beilagen", 1000f, 2.49f, 1.6f, 86f),
        MpZutat(22, "Protein-Wraps (4 Stk.)", "Beilagen", 240f, 2.29f, 22.0f, 290f),
        MpZutat(23, "Passierte Tomaten", "Vorrat", 500f, 0.99f, 1.3f, 30f),
        MpZutat(24, "Brokkoli (TK)", "Gemüse", 750f, 1.79f, 3.0f, 34f),
        MpZutat(25, "Blattspinat (TK)", "Gemüse", 450f, 1.29f, 3.0f, 23f),
        MpZutat(26, "Wok-/Kaisergemüse (TK)", "Gemüse", 750f, 1.99f, 2.0f, 40f),
        MpZutat(27, "Beerenmix (TK)", "Obst", 500f, 2.79f, 1.0f, 45f),
        MpZutat(28, "Putenschinken mager", "Fleisch", 150f, 1.89f, 21.0f, 105f)
    )

    val defaultGerichte = listOf(
        MpGericht(1, "Hühnerbrust mit Reis & Brokkoli", "Hauptgericht", 20, listOf(3 to 200f, 18 to 80f, 24 to 200f)),
        MpGericht(2, "Puten-Bolognese mit Vollkornnudeln", "Hauptgericht", 25, listOf(4 to 180f, 19 to 90f, 23 to 200f)),
        MpGericht(3, "Rote-Linsen-Dal mit Basmatireis", "Veggie", 25, listOf(13 to 100f, 18 to 70f, 23 to 150f, 25 to 100f)),
        MpGericht(4, "Skyr-Beeren-Protein-Bowl", "Frühstück", 5, listOf(2 to 350f, 16 to 30f, 17 to 50f, 27 to 100f)),
        MpGericht(5, "Topfen-Overnight-Oats", "Frühstück", 5, listOf(1 to 250f, 17 to 70f, 16 to 20f, 27 to 80f)),
        MpGericht(6, "Thunfisch-Reis-Salat mit Bohnen", "Schnell", 15, listOf(7 to 150f, 18 to 80f, 15 to 100f, 26 to 150f)),
        MpGericht(7, "Chili con Carne (Rind & Kidneybohnen)", "Meal-Prep", 30, listOf(5 to 180f, 15 to 150f, 23 to 200f, 18 to 70f)),
        MpGericht(8, "Hühner-Protein-Wrap mit Cottage Cheese", "Schnell", 15, listOf(3 to 180f, 22 to 120f, 9 to 100f, 25 to 80f)),
        MpGericht(9, "Rührei mit Cottage Cheese & Kartoffeln", "Veggie", 20, listOf(6 to 240f, 9 to 200f, 20 to 300f, 25 to 100f)),
        MpGericht(10, "Lachsfilet mit Süßkartoffel & Brokkoli", "Hauptgericht", 25, listOf(8 to 150f, 21 to 250f, 24 to 200f)),
        MpGericht(11, "Tofu-Wok-Pfanne mit Reis", "Vegan", 20, listOf(12 to 200f, 18 to 80f, 26 to 250f)),
        MpGericht(12, "Kichererbsen-Spinat-Curry mit Linsen", "Vegan", 25, listOf(14 to 200f, 13 to 60f, 23 to 150f, 25 to 150f, 18 to 60f)),
        MpGericht(13, "Puten-Kartoffel-Pfanne mit Feta Light", "Meal-Prep", 25, listOf(4 to 180f, 20 to 300f, 10 to 75f, 26 to 150f)),
        MpGericht(14, "Mozzarella-Tomaten-Pasta mit Huhn", "Hauptgericht", 20, listOf(3 to 160f, 19 to 80f, 11 to 125f, 23 to 150f)),
        MpGericht(15, "Thunfisch-Wrap mit Cottage Cheese", "Schnell", 10, listOf(7 to 150f, 22 to 120f, 9 to 100f)),
        MpGericht(16, "High-Protein-Topfenschmarrn mit Beeren", "Frühstück", 15, listOf(1 to 250f, 6 to 180f, 17 to 50f, 27 to 80f)),
        MpGericht(17, "Rinderfaschiertes mit Süßkartoffel & Brokkoli", "Meal-Prep", 25, listOf(5 to 180f, 21 to 250f, 24 to 200f)),
        MpGericht(18, "Putenschinken-Omelett mit Feta & Spinat", "Schnell", 12, listOf(6 to 240f, 28 to 100f, 10 to 50f, 25 to 120f)),
        MpGericht(19, "Linsen-Tofu-Bolognese mit Vollkornnudeln", "Vegan", 25, listOf(12 to 150f, 13 to 70f, 19 to 80f, 23 to 200f)),
        MpGericht(20, "Protein-Porridge Deluxe mit Skyr & Beeren", "Frühstück", 10, listOf(17 to 80f, 16 to 40f, 2 to 150f, 27 to 100f))
    )
}

@Composable
fun MealPrepBudgetScreen(vm: ApexViewModel) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apex_mealprep_budget", Context.MODE_PRIVATE) }

    var subMode by remember { mutableIntStateOf(0) } // 0 = 20 Gerichte, 1 = Plan & Einkauf, 2 = Zutaten Ranking
    var selectedCategory by remember { mutableStateOf("Alle") }

    // Gespeicherte Preis-Anpassungen laden
    var customPrices by remember {
        mutableStateOf(
            MpSeed.defaultZutaten.associate { z ->
                z.id to prefs.getFloat("price_${z.id}", z.preisEur)
            }
        )
    }

    // Gespeicherten Wochenplan laden (gerichtId -> portionen)
    var wochenplan by remember {
        mutableStateOf(
            MpSeed.defaultGerichte.mapNotNull { g ->
                val p = prefs.getInt("plan_${g.id}", 0)
                if (p > 0) g.id to p else null
            }.toMap()
        )
    }

    var editZutatTarget by remember { mutableStateOf<MpZutat?>(null) }

    val zutatenList = remember(customPrices) {
        MpSeed.defaultZutaten.map { z -> z.copy(preisEur = customPrices[z.id] ?: z.preisEur) }
    }
    val zutatenById = remember(zutatenList) { zutatenList.associateBy { it.id } }

    fun updatePortionen(gerichtId: Int, newCount: Int) {
        val clamped = newCount.coerceIn(0, 14)
        val updated = wochenplan.toMutableMap()
        if (clamped == 0) updated.remove(gerichtId) else updated[gerichtId] = clamped
        wochenplan = updated
        prefs.edit().putInt("plan_$gerichtId", clamped).apply()
    }

    // Preis-Bearbeitungs-Dialog
    editZutatTarget?.let { z ->
        var priceStr by remember(z) { mutableStateOf("%.2f".format(z.preisEur)) }
        AlertDialog(
            onDismissRequest = { editZutatTarget = null },
            containerColor = CardBg,
            title = { Text("Preis anpassen: ${z.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Packungsgröße: ${z.packungG.roundToInt()} g • ${z.protein100g}g Protein / 100g", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    OutlinedTextField(
                        value = priceStr,
                        onValueChange = { priceStr = it },
                        label = { Text("Supermarktpreis (€)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = priceStr.replace(",", ".").toFloatOrNull()
                    if (p != null && p > 0.05f) {
                        customPrices = customPrices.toMutableMap().apply { put(z.id, p) }
                        prefs.edit().putFloat("price_${z.id}", p).apply()
                        editZutatTarget = null
                    }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { editZutatTarget = null }) { Text("Abbrechen") } }
        )
    }

    // Einkaufsliste berechnen (analog View v_mp_einkaufsliste)
    val einkaufsliste = remember(wochenplan, zutatenById) {
        val bedarfMap = mutableMapOf<Int, Float>()
        wochenplan.forEach { (gId, portionen) ->
            val g = MpSeed.defaultGerichte.firstOrNull { it.id == gId } ?: return@forEach
            g.zutaten.forEach { (zId, mengeG) ->
                bedarfMap[zId] = (bedarfMap[zId] ?: 0f) + (mengeG * portionen)
            }
        }
        bedarfMap.mapNotNull { (zId, totalG) ->
            val z = zutatenById[zId] ?: return@mapNotNull null
            val packs = ceil(totalG / z.packungG).toInt().coerceAtLeast(1)
            MpEinkaufItem(z, totalG, packs, packs * z.preisEur)
        }.sortedWith(compareBy({ it.zutat.kategorie }, { it.zutat.name }))
    }

    val totalPortionen = wochenplan.values.sum()
    val totalEinkaufEur = einkaufsliste.sumOf { it.kostenEur.toDouble() }.toFloat()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unter-Navigation: 20 Gerichte | Plan & Einkauf | Zutaten €/g
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = subMode == 0, onClick = { subMode = 0 }, label = { Text("20 Gerichte", maxLines = 1) }, modifier = Modifier.weight(1f))
                FilterChip(selected = subMode == 1, onClick = { subMode = 1 }, label = { Text("Plan ($totalPortionen)", maxLines = 1) }, modifier = Modifier.weight(1f))
                FilterChip(selected = subMode == 2, onClick = { subMode = 2 }, label = { Text("Zutaten €/P", maxLines = 1) }, modifier = Modifier.weight(1f))
            }
        }

        when (subMode) {
            // TAB 0: 20 Gerichte mit Kosten, Protein, Kcal & g Protein/€
            0 -> {
                item {
                    val cats = listOf("Alle", "Hauptgericht", "Meal-Prep", "Frühstück", "Schnell", "Veggie", "Vegan")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cats) { c ->
                            FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c) })
                        }
                    }
                }

                val filtered = MpSeed.defaultGerichte
                    .filter { selectedCategory == "Alle" || it.kategorie == selectedCategory }
                    .sortedByDescending { g ->
                        val prot = g.zutaten.sumOf { (zId, m) -> ((zutatenById[zId]?.protein100g ?: 0f) * m / 100f).toDouble() }
                        val cost = g.zutaten.sumOf { (zId, m) ->
                            val z = zutatenById[zId]
                            if (z != null && z.packungG > 0f) (m / z.packungG * z.preisEur).toDouble() else 0.0
                        }
                        if (cost > 0.0) prot / cost else 0.0
                    }

                items(filtered, key = { it.id }) { g ->
                    val kosten = g.zutaten.sumOf { (zId, m) ->
                        val z = zutatenById[zId]
                        if (z != null && z.packungG > 0f) (m / z.packungG * z.preisEur).toDouble() else 0.0
                    }.toFloat()
                    val protein = g.zutaten.sumOf { (zId, m) -> ((zutatenById[zId]?.protein100g ?: 0f) * m / 100f).toDouble() }.toFloat()
                    val kcal = g.zutaten.sumOf { (zId, m) -> ((zutatenById[zId]?.kcal100g ?: 0f) * m / 100f).toDouble() }.roundToInt()
                    val protProEur = if (kosten > 0f) protein / kosten else 0f
                    val count = wochenplan[g.id] ?: 0

                    McCard(borderColor = if (count > 0) AccentGreen else CardBorder.copy(alpha = 0.6f)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${g.kategorie} • ${g.zubereitungMin} Min.", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                }
                                McSlot(containerColor = AccentGreen.copy(alpha = 0.16f), borderColor = AccentGreen) {
                                    Text(
                                        "${"%.1f".format(protProEur)} g/€",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AccentGreen,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            Text(
                                "${"%.1f".format(protein)}g Protein • ${"%.2f".format(kosten)} € • $kcal kcal",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                color = AccentBlue
                            )

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (count > 0) {
                                    OutlinedButton(onClick = { updatePortionen(g.id, count - 1) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("-") }
                                    Text("${count}x im Plan", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = AccentGreen)
                                }
                                Button(
                                    onClick = { updatePortionen(g.id, count + 1) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (count == 0) "Zum Plan" else "+1 Portion", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val estFat = (kcal * 0.22f / 9f)
                                        val estCarbs = ((kcal - protein * 4f - estFat * 9f).coerceAtLeast(10f) / 4f)
                                        vm.logFood(
                                            name = g.name,
                                            grams = g.zutaten.sumOf { it.second.toDouble() }.toFloat(),
                                            calories = kcal,
                                            protein = protein,
                                            carbs = estCarbs,
                                            fat = estFat,
                                            source = "MEALPREP",
                                            mealCategory = if (g.kategorie == "Frühstück") "BREAKFAST" else "LUNCH"
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) { Text("Tracken", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }

            // TAB 1: Wochenplan & automatische Packungs-Einkaufsliste
            1 -> {
                item {
                    McCard(borderColor = AccentGreen) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Wochenplan-Bilanz", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Portionen: $totalPortionen", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                Text("Einkauf gesamt: ${"%.2f".format(totalEinkaufEur)} €", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = AccentGreen)
                            }
                            if (totalPortionen > 0) {
                                Text(
                                    "Ø pro Portion (inkl. ganzer Packungen): ${"%.2f".format(totalEinkaufEur / totalPortionen)} €",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                        }
                    }
                }

                if (wochenplan.isEmpty()) {
                    item {
                        Text(
                            "Noch keine Gerichte im Plan – tippe unter '20 Gerichte' bei deinen Favoriten auf '+ Zum Plan', dann wird hier automatisch die Packungs-Einkaufsliste berechnet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                } else {
                    item { Text("Automatische Einkaufsliste (${einkaufsliste.size} Artikel)", style = MaterialTheme.typography.titleSmall) }

                    items(einkaufsliste, key = { it.zutat.id }) { item ->
                        McCard {
                            Row(
                                Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.zutat.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${item.zutat.kategorie} • Bedarf: ${item.benoetigtG.roundToInt()} g → ${item.packungen}× Packung (${item.zutat.packungG.roundToInt()} g)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                }
                                Text(
                                    "${"%.2f".format(item.kostenEur)} €",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentGreen
                                )
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                einkaufsliste.forEach { item ->
                                    vm.addManualShoppingItem("${item.packungen}× ${item.zutat.name} (${item.benoetigtG.roundToInt()}g Bedarf, ~${"%.2f".format(item.kostenEur)}€)")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Alle Artikel in meine Einkaufsliste übernehmen")
                        }
                    }
                }
            }

            // TAB 2: 28 Zutaten Ranking nach Gramm Protein pro Euro + Preis-Editor
            2 -> {
                item {
                    Text("Zutaten-Ranking nach g Protein pro Euro (antippen zum Preis ändern)", style = MaterialTheme.typography.bodySmall, color = MutedText)
                }

                val ranked = zutatenList.sortedByDescending { it.proteinProEur }
                items(ranked, key = { it.id }) { z ->
                    McCard {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(z.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${z.kategorie} • ${z.packungG.roundToInt()} g für ${"%.2f".format(z.preisEur)} € • ${z.protein100g}g P/100g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "${"%.1f".format(z.proteinProEur)} g/€",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AccentGreen
                                )
                                IconButton(onClick = { editZutatTarget = z }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Preis ändern", modifier = Modifier.size(16.dp), tint = AccentBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
