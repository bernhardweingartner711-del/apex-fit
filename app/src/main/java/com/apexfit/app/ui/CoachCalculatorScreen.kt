package com.apexfit.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexfit.app.data.DayExceptionEntity
import com.apexfit.app.data.FoodLogEntity
import com.apexfit.app.data.UserProfileEntity
import com.apexfit.app.data.WeightLogEntity
import com.apexfit.app.data.WorkoutSetEntity
import com.apexfit.app.domain.NutritionCalculator
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleManager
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
    healthSummary: HealthSummary = HealthSummary(),
    onConnectHealth: () -> Unit
) {
    val context = LocalContext.current

    var progressPhotos by remember { mutableStateOf(loadProgressPhotos(context)) }
    var activity by remember(profile) { mutableFloatStateOf(profile.activityMultiplier) }
    var phase by remember(profile) { mutableStateOf(profile.goalPhase) }
    var waterStr by remember(profile) { mutableStateOf(profile.waterGoalMl.toString()) }
    var height by remember(profile.heightCm) { mutableStateOf(profile.heightCm.toString()) }
    var age by remember(profile.age) { mutableStateOf(profile.age.toString()) }
    var male by remember(profile.isMale) { mutableStateOf(profile.isMale) }
    var showSplitPicker by remember { mutableStateOf(false) }

    if (showSplitPicker) {
        SplitPickerDialog(
            currentSplitCode = profile.activeSplit,
            onSelectSplit = { code ->
                vm.setActiveSplit(code)
                showSplitPicker = false
            },
            onDismiss = { showSplitPicker = false }
        )
    }

    val activeWeightKg = weightLogs.firstOrNull()?.weightKg ?: healthSummary.latestWeightKg ?: profile.weightKg
    val today by vm.today.collectAsState()
    var compare by remember { mutableStateOf(emptyList<ProgressPhotoEntry>()) }
    var panel by remember { mutableIntStateOf(0) }
    var bonus by remember(profile.workoutBonus) { mutableIntStateOf(profile.workoutBonus) }
    val adjustment=vm.calorieOffset(profile,weightLogs,recentFoodLogs,dayExceptions)

    val progressPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp: Bitmap? ->
        if (bmp != null) {
            saveProgressPhoto(context, bmp)
            progressPhotos = loadProgressPhotos(context)
        }
    }

    val calc = remember(activeWeightKg, height, age, male, activity, phase, healthSummary,adjustment) {
        NutritionCalculator.calculate(
            weightKg = activeWeightKg,
            heightCm = height.toIntOrNull()?.coerceIn(100,240) ?: profile.heightCm,
            age = age.toIntOrNull()?.coerceIn(14,100) ?: profile.age,
            isMale = male,
            activityMultiplier = activity,
            goalPhase = phase, performanceOffsetKcal = adjustment,
            leanBodyMassKg = healthSummary.leanBodyMassKg,
            bodyFatPercent = healthSummary.bodyFatPercent
        )
    }

    val last7Dates = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val shortDayLabels = last7Dates.map { WorkoutScheduleManager.dayShortName(it.dayOfWeek.value) }
    val dayNumLabels = last7Dates.map { it.dayOfMonth.toString() }
    val kcal7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.calories }.toFloat() }
    val prot7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.protein.toDouble() }.toFloat() }
    val carbs7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.carbs.toDouble() }.toFloat() }
    val fat7d = last7Dates.map { d -> recentFoodLogs.filter { it.date == d.toString() }.sumOf { it.fat.toDouble() }.toFloat() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionTitle("Fortschritt",shortDate(today))
            Spacer(Modifier.height(12.dp))
            ApexSegmentedControl(listOf("Training","Körper","Ziele"),panel,{panel=it})
        }
        if(panel==0) item { Column { ProgressPanel(vm,profile,allSets,weightLogs) } }
        if(panel==1) {
            item { BodyMeasurements(vm,healthSummary,onConnectHealth) }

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
                        Text("Tippe zwei Fotos zum Vergleichen an.",color=MutedText)
                        if (compare.size==2) Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            compare.sortedBy { it.file.name }.forEach { pic ->
                                Column(Modifier.weight(1f)) {
                                    val image=remember(pic.file){BitmapFactory.decodeFile(pic.file.path)}
                                    if(image!=null) Image(image.asImageBitmap(),"Vergleich",modifier=Modifier.fillMaxWidth().height(210.dp),contentScale=ContentScale.Fit)
                                    Text(pic.dateLabel)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(progressPhotos, key = { it.file.name }) { item ->
                                val bmp = remember(item.file.path) { BitmapFactory.decodeFile(item.file.path) }
                                McSlot(modifier = Modifier.width(120.dp).clickable {
                                    compare=if(item in compare) compare-item else (compare+item).takeLast(2)
                                }, borderColor=if(item in compare) AccentGreen else MutedText) {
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
        }
        if(panel==2) {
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
                        "${"%.1f".format(activeWeightKg)} kg · Grundumsatz ${calc.bmr} kcal × ${"%.2f".format(activity)} = ${calc.tdee} kcal. " +
                            if (phase=="ADAPTIVE") "Trendkorrektur $adjustment kcal. Benötigt je 3 Wiegetage und 5 vollständige Esstage in zwei Wochen." else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText
                    )

                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(height,{height=it.filter(Char::isDigit).take(3)},modifier=Modifier.weight(1f),label={Text("Größe (cm)")},singleLine=true)
                        OutlinedTextField(age,{age=it.filter(Char::isDigit).take(3)},modifier=Modifier.weight(1f),label={Text("Alter")},singleLine=true)
                    }
                    ApexSegmentedControl(listOf("Männlich","Weiblich"),if(male)0 else 1,{male=it==0})
                    Text("PHASE", style = MaterialTheme.typography.labelSmall, color = MutedText)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApexPillChip(label = "Adaptiv", selected = phase == "ADAPTIVE", onClick = { phase = "ADAPTIVE" }, modifier = Modifier.weight(1f))
                            ApexPillChip(label = "Aufbau", selected = phase == "LEAN_BULK", onClick = { phase = "LEAN_BULK" }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApexPillChip(label = "Halten", selected = phase == "MAINTAIN", onClick = { phase = "MAINTAIN" }, modifier = Modifier.weight(1f))
                            ApexPillChip(label = "Cut", selected = phase == "CUT", onClick = { phase = "CUT" }, modifier = Modifier.weight(1f))
                        }
                    }

                    Text("ALLTAGSAKTIVITÄT", style = MaterialTheme.typography.labelSmall, color = MutedText)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApexPillChip(label = "Sitzend (1,35)", selected = activePreset == 1.35f, onClick = { activity = 1.35f }, modifier = Modifier.weight(1f))
                            ApexPillChip(label = "Normal (1,50)", selected = activePreset == 1.50f, onClick = { activity = 1.50f }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ApexPillChip(label = "Aktiv (1,65)", selected = activePreset == 1.65f, onClick = { activity = 1.65f }, modifier = Modifier.weight(1f))
                            ApexPillChip(label = "Sehr aktiv (1,80)", selected = activePreset == 1.80f, onClick = { activity = 1.80f }, modifier = Modifier.weight(1f))
                        }
                    }

                    Kicker("Kalorien an Trainingstagen")
                    Text("Bis zu 100 kcal pro Trainingstag aus den Ruhetagen übernehmen. Das Wochenziel bleibt gleich.",style=MaterialTheme.typography.bodySmall,color=MutedText)
                    ApexSegmentedControl(listOf("Gleich","+ 50","+ 100"),listOf(0,50,100).indexOf(bonus),{bonus=listOf(0,50,100)[it]})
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
                                    age = age.toIntOrNull()?.coerceIn(14,100) ?: profile.age,
                                    heightCm = height.toIntOrNull()?.coerceIn(100,240) ?: profile.heightCm,
                                    isMale = male,
                                    activityMultiplier = activity,
                                    goalPhase = phase,
                                    adaptiveOffset = if(phase=="ADAPTIVE") adjustment else 0,
                                    workoutBonus = bonus,
                                    targetCalories = calc.targetCalories,
                                    targetProtein = calc.proteinGrams,
                                    targetCarbs = calc.carbsGrams,
                                    targetFat = calc.fatGrams,
                                    waterGoalMl = waterStr.toIntOrNull() ?: profile.waterGoalMl
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = (height.toIntOrNull() ?: 0) in 100..240 && (age.toIntOrNull() ?: 0) in 14..100 &&
                            (waterStr.toIntOrNull() ?: 0) > 0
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
}
