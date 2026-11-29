package com.apexfit.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.DayExceptionEntity
import com.apexfit.app.data.FoodLogEntity
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.data.WeightLogEntity
import com.apexfit.app.data.WorkoutSetEntity
import com.apexfit.app.domain.NutritionCalculator
import com.apexfit.app.health.HealthSummary
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.math.abs

private data class ProgressPhotoEntry(val file: File, val dateLabel: String)

private fun saveProgressPhoto(context: Context, bitmap: Bitmap): File {
    val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
    val file = File(dir, "progress_${LocalDate.now()}_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
    }
    return file
}

private fun loadProgressPhotos(context: Context): List<ProgressPhotoEntry> {
    val dir = File(context.filesDir, "progress_photos")
    if (!dir.exists()) return emptyList()
    return dir.listFiles()
        ?.filter { it.extension.equals("jpg", ignoreCase = true) }
        ?.sortedByDescending { it.lastModified() }
        ?.map { f ->
            val datePart = f.name.removePrefix("progress_").take(10)
            ProgressPhotoEntry(f, datePart)
        } ?: emptyList()
}

@Composable
fun CoachCalculatorScreen(
    vm: ApexViewModel,
    profile: UserProfileEntity,
    weightLogs: List<WeightLogEntity>,
    allSets: List<WorkoutSetEntity>,
    dayExceptions: List<DayExceptionEntity>,
    recentFoodLogs: List<FoodLogEntity> = emptyList(),
    healthSummary: HealthSummary = HealthSummary()
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("apex_progress_prefs_v40", Context.MODE_PRIVATE) }
    val photoKfaEstimate by vm.bodyFatPhotoEstimate.collectAsState()
    val isLoading by vm.isLoadingExternal.collectAsState()

    var progressPhotos by remember { mutableStateOf(loadProgressPhotos(context)) }
    var currentKfa by remember(healthSummary.bodyFatPercent) {
        mutableFloatStateOf(healthSummary.bodyFatPercent ?: prefs.getFloat("current_kfa", if (profile.isMale) 16f else 24f))
    }

    var activity by remember(profile) { mutableFloatStateOf(profile.activityMultiplier) }
    var phase by remember(profile) { mutableStateOf(profile.goalPhase) }
    var waterStr by remember(profile) { mutableStateOf(profile.waterGoalMl.toString()) }

    val activeWeightKg = healthSummary.latestWeightKg ?: weightLogs.firstOrNull()?.weightKg ?: profile.weightKg
    val activeHeightCm = profile.heightCm

    val kfaCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) vm.estimateBodyFatFromPhoto(bmp, profile.isMale, activeWeightKg, activeHeightCm)
    }

    val progressPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            saveProgressPhoto(context, bmp)
            progressPhotos = loadProgressPhotos(context)
        }
    }

    val calc = remember(activeWeightKg, profile.heightCm, profile.age, profile.isMale, activity, phase, healthSummary.leanBodyMassKg, healthSummary.bodyFatPercent, currentKfa) {
        NutritionCalculator.calculate(
            weightKg = activeWeightKg,
            heightCm = profile.heightCm,
            age = profile.age,
            isMale = profile.isMale,
            activityMultiplier = activity,
            goalPhase = phase,
            leanBodyMassKg = healthSummary.leanBodyMassKg,
            bodyFatPercent = healthSummary.bodyFatPercent ?: currentKfa
        )
    }

    val last7Dates = remember { (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) } }
    val shortDayLabels = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    val dayNumLabels = last7Dates.map { it.dayOfMonth.toString() }
    val kcal7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.calories }.toFloat() }
    val prot7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.protein.toDouble() }.toFloat() }
    val carbs7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.carbs.toDouble() }.toFloat() }
    val fat7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.fat.toDouble() }.toFloat() }

    photoKfaEstimate?.let { est ->
        AlertDialog(
            onDismissRequest = { vm.clearBodyFatPhotoEstimate() },
            containerColor = CardBg,
            shape = RoundedCornerShape(22.dp),
            title = { Text("KI-Foto-KFA") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${"%.1f".format(est.estimatedKfaPercent)} %", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, color = AccentGreen, style = MaterialTheme.typography.titleLarge)
                    Text(est.confidenceNote, style = MaterialTheme.typography.bodySmall, color = MutedText)
                }
            },
            confirmButton = {
                Button(onClick = {
                    currentKfa = est.estimatedKfaPercent
                    prefs.edit().putFloat("current_kfa", currentKfa).apply()
                    vm.clearBodyFatPhotoEstimate()
                }) { Text("Übernehmen") }
            },
            dismissButton = { TextButton(onClick = { vm.clearBodyFatPhotoEstimate() }) { Text("Verwerfen") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            McCard(borderColor = AccentGreen.copy(alpha = 0.6f)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Körperdaten (Health Connect)", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                            Text("Automatisch von Fitdays synchronisiert", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        FilledTonalButton(onClick = { kfaCameraLauncher.launch(null) }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("KI-Foto-KFA", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("GEWICHT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text("${"%.1f".format(activeWeightKg)} kg", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("KÖRPERFETT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text("${"%.1f".format(currentKfa)} %", style = MaterialTheme.typography.titleMedium, color = AccentGreen)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("MUSKEL-/MAGERMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(healthSummary.leanBodyMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                            }
                        }
                        McSlot(modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(10.dp)) {
                                Text("KNOCHENMASSE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                Text(healthSummary.boneMassKg?.let { "${"%.1f".format(it)} kg" } ?: "–", style = MaterialTheme.typography.titleSmall, color = AccentAmber)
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
                        Column(Modifier.weight(1f)) {
                            Text("Progress-Fotos", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
                            Text("Halte deinen Fortschritt fest", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        Button(onClick = { progressPhotoLauncher.launch(null) }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Foto", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (progressPhotos.isEmpty()) {
                        McSlot(modifier = Modifier.fillMaxWidth()) {
                            Text("Noch keine Progress-Fotos gespeichert. Tippe auf Foto, um dein erstes Check-in-Bild aufzunehmen.", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(progressPhotos, key = { it.file.name }) { item ->
                                val bmp = remember(item.file.path) { BitmapFactory.decodeFile(item.file.path) }
                                McSlot(modifier = Modifier.width(120.dp)) {
                                    Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Progress",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                        Text(item.dateLabel, style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Automatische Katch-McArdle Kalorien-Karte (ohne manuelle Gewicht-/Geschlecht-/Alter-Felder!)
        item {
            val activityPresets = listOf(
                1.35f to "Sitzend",
                1.50f to "Normal + Gym",
                1.65f to "Aktiv",
                1.80f to "Sehr aktiv"
            )
            val activePreset = activityPresets.minByOrNull { abs(it.first - activity) }?.first ?: 1.50f

            McCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Kalorienziel & Berechnung", style = MaterialTheme.typography.titleMedium)
                        Text(calc.formulaUsed, style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                    }
                    Text(
                        "Automatisch aus Health Connect (${"%.1f".format(activeWeightKg)} kg): Grundumsatz ${calc.bmr} kcal × Aktivität ${"%.2f".format(activity)} = ${calc.tdee} kcal. Proteine 2,0 g/kg, Fette 0,8 g/kg, Rest Kohlenhydrate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )

                    Text("PHASE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = phase == "ADAPTIVE", onClick = { phase = "ADAPTIVE" }, label = { Text("Adaptiv") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = phase == "LEAN_BULK", onClick = { phase = "LEAN_BULK" }, label = { Text("Aufbau") }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = phase == "MAINTAIN", onClick = { phase = "MAINTAIN" }, label = { Text("Halten") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = phase == "CUT", onClick = { phase = "CUT" }, label = { Text("Cut") }, modifier = Modifier.weight(1f))
                        }
                    }

                    Text("ALLTAGSAKTIVITÄT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = activePreset == 1.35f, onClick = { activity = 1.35f }, label = { Text("Sitzend (1,35)") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = activePreset == 1.50f, onClick = { activity = 1.50f }, label = { Text("Normal (1,50)") }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = activePreset == 1.65f, onClick = { activity = 1.65f }, label = { Text("Aktiv (1,65)") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = activePreset == 1.80f, onClick = { activity = 1.80f }, label = { Text("Sehr aktiv (1,80)") }, modifier = Modifier.weight(1f))
                        }
                    }

                    OutlinedTextField(value = waterStr, onValueChange = { waterStr = it }, label = { Text("Wasserziel (ml)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${calc.targetCalories} kcal • ${calc.proteinGrams} g Proteine • ${calc.carbsGrams} g Kohlenhydrate • ${calc.fatGrams} g Fette",
                            modifier = Modifier.padding(12.dp),
                            fontWeight = FontWeight.Bold,
                            color = AccentGreen,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Button(
                        onClick = {
                            vm.updateProfileGoals(
                                profile.copy(
                                    weightKg = activeWeightKg,
                                    activityMultiplier = activity,
                                    goalPhase = phase,
                                    targetCalories = calc.targetCalories,
                                    targetProtein = calc.proteinGrams,
                                    targetCarbs = calc.carbsGrams,
                                    targetFat = calc.fatGrams,
                                    waterGoalMl = waterStr.toIntOrNull() ?: profile.waterGoalMl
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Ziele übernehmen") }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("STATISTIKEN · LETZTE 7 TAGE", style = MaterialTheme.typography.labelMedium, color = MutedText)
                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kalorien", style = MaterialTheme.typography.titleMedium)
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, kcal7d, AccentBlue)
                    }
                }
                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Proteine", style = MaterialTheme.typography.titleMedium)
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, prot7d, AccentAmber)
                    }
                }
                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kohlenhydrate", style = MaterialTheme.typography.titleMedium)
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, carbs7d, AccentGreen)
                    }
                }
                McCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Fette", style = MaterialTheme.typography.titleMedium)
                        MciSevenDayBarChart(shortDayLabels, dayNumLabels, fat7d, AccentBlue)
                    }
                }
            }
        }
    }
}
