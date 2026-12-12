package com.apexfit.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexfit.app.data.*
import com.apexfit.app.domain.HabitStreakEngine
import com.apexfit.app.domain.NutritionCalculator
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.health.HealthConnectManager
import com.apexfit.app.health.HealthSummary
import com.apexfit.app.network.ImportedRecipeResult
import com.apexfit.app.network.NutritionAiService
import com.apexfit.app.network.PhotoMealEstimate
import com.apexfit.app.network.ScannedProductResult
import com.apexfit.app.timer.RestTimerNotifier
import com.apexfit.app.widget.ApexWidgetProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

data class RestTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 120,
    val exerciseName: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class ApexViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val dao = ApexDatabase.getInstance(application).dao()
    val healthManager = HealthConnectManager(application)
    private val timerNotifier = RestTimerNotifier(application)

    private val todayStr: String get() = LocalDate.now().toString()

    private val _selectedNutritionDate = MutableStateFlow(LocalDate.now())
    val selectedNutritionDate: StateFlow<LocalDate> = _selectedNutritionDate.asStateFlow()

    val profile: StateFlow<UserProfileEntity> = dao.observeProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val exerciseCatalog: StateFlow<List<ExerciseCatalogEntity>> = dao.observeExerciseCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutTemplates: StateFlow<List<WorkoutTemplateEntity>> = dao.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkoutSets: StateFlow<List<WorkoutSetEntity>> = dao.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentFoodLogs: StateFlow<List<FoodLogEntity>> = dao.observeRecentFoodLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayFoodLogs: StateFlow<List<FoodLogEntity>> = dao.observeFoodLogsByDate(todayStr)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateFoodLogs: StateFlow<List<FoodLogEntity>> = _selectedNutritionDate
        .flatMapLatest { d -> dao.observeFoodLogsByDate(d.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateWaterLogs: StateFlow<List<WaterLogEntity>> = _selectedNutritionDate
        .flatMapLatest { d -> dao.observeWaterByDate(d.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateCaffeineLogs: StateFlow<List<CaffeineLogEntity>> = _selectedNutritionDate
        .flatMapLatest { d -> dao.observeCaffeineByDate(d.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateSupplementChecks: StateFlow<List<SupplementCheckEntity>> = _selectedNutritionDate
        .flatMapLatest { d -> dao.observeSupplementChecksByDate(d.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedFoods: StateFlow<List<SavedFoodEntity>> = dao.observeSavedFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val comboMeals: StateFlow<List<ComboMealEntity>> = dao.observeComboMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recipes: StateFlow<List<RecipeEntity>> = dao.observeRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shoppingList: StateFlow<List<ShoppingItemEntity>> = dao.observeShoppingList()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWaterLogs: StateFlow<List<WaterLogEntity>> = dao.observeWaterByDate(todayStr)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayCaffeineLogs: StateFlow<List<CaffeineLogEntity>> = dao.observeCaffeineByDate(todayStr)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weightLogs: StateFlow<List<WeightLogEntity>> = dao.observeWeightLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supplements: StateFlow<List<SupplementItemEntity>> = dao.observeSupplements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySupplementChecks: StateFlow<List<SupplementCheckEntity>> = dao.observeSupplementChecksByDate(todayStr)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cardioLogs: StateFlow<List<CardioLogEntity>> = dao.observeCardioLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dayExceptions: StateFlow<List<DayExceptionEntity>> = dao.observeDayExceptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _healthSummary = MutableStateFlow(HealthSummary())
    val healthSummary: StateFlow<HealthSummary> = _healthSummary.asStateFlow()

    private val _scannedProduct = MutableStateFlow<ScannedProductResult?>(null)
    val scannedProduct: StateFlow<ScannedProductResult?> = _scannedProduct.asStateFlow()

    private val _onlineSearchResults = MutableStateFlow<List<ScannedProductResult>>(emptyList())
    val onlineSearchResults: StateFlow<List<ScannedProductResult>> = _onlineSearchResults.asStateFlow()

    private val _importedRecipe = MutableStateFlow<ImportedRecipeResult?>(null)
    val importedRecipe: StateFlow<ImportedRecipeResult?> = _importedRecipe.asStateFlow()

    private val _photoEstimate = MutableStateFlow<PhotoMealEstimate?>(null)
    val photoEstimate: StateFlow<PhotoMealEstimate?> = _photoEstimate.asStateFlow()

    private val _isLoadingExternal = MutableStateFlow(false)
    val isLoadingExternal: StateFlow<Boolean> = _isLoadingExternal.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            seedAndUpgradeIfNeeded()
            refreshHealthConnect()
        }
        viewModelScope.launch {
            combine(
                profile,
                todayFoodLogs,
                todayWaterLogs,
                allWorkoutSets,
                cardioLogs
            ) { prof, foods, waters, sets, cardio ->
                val kcalLeft = prof.targetCalories - foods.sumOf { it.calories }
                val protLeft = prof.targetProtein - foods.sumOf { it.protein.toDouble() }.roundToInt()
                val waterMl = waters.sumOf { it.amountMl }
                val streak = HabitStreakEngine.calculateForgeStreak(
                    sets = sets,
                    cardio = cardio,
                    foods = recentFoodLogs.value,
                    waters = waters,
                    exceptions = dayExceptions.value
                ).streakDays
                ApexWidgetProvider.saveSnapshotAndRefresh(
                    context = appContext,
                    kcalLeft = kcalLeft,
                    proteinLeft = protLeft,
                    waterMl = waterMl,
                    waterGoalMl = prof.waterGoalMl,
                    streakDays = streak
                )
            }.collect()
        }
    }

    private suspend fun seedAndUpgradeIfNeeded() {
        val seedCatalog = SeedData.defaultExerciseCatalog()
        if (dao.countCatalog() == 0) {
            dao.upsertProfile(UserProfileEntity())
            dao.insertExercises(seedCatalog)
        } else {
            val existing = dao.getCatalogOnce()
            val seedByName = seedCatalog.associateBy { it.name.lowercase() }
            existing.forEach { ex ->
                val match = seedByName[ex.name.lowercase()]
                if (match != null) {
                    dao.updateExercise(ex.copy(instructions = match.instructions, visualType = match.visualType))
                }
            }
            val existingNames = existing.map { it.name.lowercase() }.toSet()
            val missingExercises = seedCatalog.filter { it.name.lowercase() !in existingNames }
            if (missingExercises.isNotEmpty()) dao.insertExercises(missingExercises)
        }
        if (dao.countTemplates() == 0) dao.insertTemplates(SeedData.defaultWorkoutTemplates())
        // Extra V-Taper Uebungen fuer den Katalog sicherstellen
        val currentCatalog = dao.getCatalogOnce()
        val existingCatNames = currentCatalog.map { it.name.lowercase() }.toSet()
        val extraVTaperCatalog = listOf(
            ExerciseCatalogEntity(
                name = "Kabel-Pullover / Überzüge (Kabelzug)",
                muscleGroup = "Latissimus",
                equipment = "Kabelzug",
                defaultUnit = "kg",
                defaultWeightStep = 2.5f,
                setupNote = "Seil oder gerade Stange oben, leicht nach vorne lehnen",
                instructions = "1. Arme fast gestreckt halten (minimale Beugung im Ellenbogen).\n2. Stange/Seil in einem Bogen bis vor die Oberschenkel ziehen.\n3. Unten kurz den Latissimus anspannen, kontrolliert in volle Dehnung zurück.",
                visualType = "PULL_VERT"
            ),
            ExerciseCatalogEntity(
                name = "Enges Kabelrudern (Tief zur Hüfte)",
                muscleGroup = "Latissimus",
                equipment = "Kabelzug",
                defaultUnit = "kg",
                defaultWeightStep = 2.5f,
                setupNote = "Enger Parallelgriff, Ellenbogen nah am Körper zur Hüfte",
                instructions = "1. Aufrecht sitzen, Brust leicht raus, Schultern tief.\n2. Ellenbogen eng am Körper entlang tief Richtung Hüfte ziehen (nicht zur Brust).\n3. Kontrolliert vorlassen und den Lat voll dehnen.",
                visualType = "ROW"
            ),
            ExerciseCatalogEntity(
                name = "Brustgestütztes Rudern (Breit, Maschine)",
                muscleGroup = "Oberer Rücken",
                equipment = "Maschine",
                defaultUnit = "kg",
                defaultWeightStep = 2.5f,
                setupNote = "Brust fest am Polster, weiter Obergriff",
                instructions = "1. Brust dauerhaft am Polster halten, kein Schwung aus dem unteren Rücken.\n2. Ellenbogen leicht ausgestellt nach hinten ziehen und Schulterblätter zusammenführen.\n3. Langsam und kontrolliert zurückführen.",
                visualType = "ROW"
            ),
            ExerciseCatalogEntity(
                name = "Cable Crunches (Kabelzug)",
                muscleGroup = "Bauch",
                equipment = "Kabelzug",
                defaultUnit = "kg",
                defaultWeightStep = 2.5f,
                setupNote = "Seil am oberen Kabelzug, kniend",
                instructions = "1. Seil seitlich am Kopf/Nacken fixieren, Hüfte bleibt ruhig.\n2. Wirbelsäule aktiv einrollen (Rippen Richtung Becken ziehen), nicht aus der Hüfte kippen.\n3. Oben kontrolliert in leichte Streckung zurückgehen.",
                visualType = "CORE"
            )
        ).filter { it.name.lowercase() !in existingCatNames }
        if (extraVTaperCatalog.isNotEmpty()) dao.insertExercises(extraVTaperCatalog)

        val existingTemplates = dao.observeTemplates().first()
        val existingSplitTypes = existingTemplates.map { it.splitType }.toSet()
        val missingExtraTemplates = SplitPresetCatalog.extraSplitTemplates()
            .filter { it.splitType !in existingSplitTypes }
        if (missingExtraTemplates.isNotEmpty()) {
            dao.insertTemplates(missingExtraTemplates)
        }

        // Einmalige Migration: altes 68-Saetze-UL_4X-Preset durch neuen V-Taper-Plan (58 Saetze) ersetzen
        val migPrefs = appContext.getSharedPreferences("apex_split_migrations", Context.MODE_PRIVATE)
        if (!migPrefs.getBoolean("ul4x_vtaper_v415_done", false)) {
            val oldUl4x = dao.observeTemplates().first().filter { it.splitType == "UL_4X" }
            oldUl4x.forEach { dao.deleteTemplate(it) }
            dao.insertTemplates(SplitPresetCatalog.templatesForSplit("UL_4X"))
            migPrefs.edit().putBoolean("ul4x_vtaper_v414_done", true).apply()
        }
        val existingRecipes = dao.getRecipesOnce()
        if (existingRecipes.isEmpty()) {
            dao.insertRecipes(SeedData.defaultRecipes())
            SeedData.defaultSavedFoods().forEach { dao.insertSavedFood(it) }
            SeedData.defaultComboMeals().forEach { dao.insertComboMeal(it) }
        } else {
            val existingTitles = existingRecipes.map { it.title }.toSet()
            val missing = SeedData.defaultRecipes().filter { it.title !in existingTitles }
            if (missing.isNotEmpty()) dao.insertRecipes(missing)
        }
        if (dao.countSupplements() == 0) dao.insertSupplements(SeedData.defaultSupplements())
    }

    fun clearBanner() { _statusBanner.value = null }
    fun shiftNutritionDate(days: Long) { _selectedNutritionDate.value = _selectedNutritionDate.value.plusDays(days) }
    fun resetNutritionDateToToday() { _selectedNutritionDate.value = LocalDate.now() }

    /**
     * Liest Fitdays-Werte aus Health Connect aus und passt Kalorien & Makros
     * automatisch per Katch-McArdle (Magermasse / KFA) an, sobald neue Werte vorliegen.
     */
    fun refreshHealthConnect(showFeedbackBanner: Boolean = false) {
        viewModelScope.launch {
            val summary = healthManager.readTodaySummary()
            _healthSummary.value = summary

            val currentProf = dao.observeProfile().first() ?: profile.value
            val latestWeight = summary.latestWeightKg?.takeIf { it > 30f } ?: currentProf.weightKg
            val hasNewWeight = summary.latestWeightKg != null && summary.latestWeightKg > 30f
            val syncedHeight = summary.heightCm?.takeIf { it in 100..240 } ?: currentProf.heightCm

            val existingWeights = dao.observeWeightLogs().first()
            val existingDates = existingWeights.map { it.date }.toMutableSet()

            for (sample in summary.recentExternalWeights) {
                if (sample.weightKg <= 30f) continue
                if (sample.dateStr == todayStr) {
                    val todayEntry = existingWeights.firstOrNull { it.date == todayStr }
                    if (todayEntry == null) {
                        dao.insertWeightLog(WeightLogEntity(date = todayStr, weightKg = sample.weightKg))
                        existingDates.add(todayStr)
                    } else if (abs(todayEntry.weightKg - sample.weightKg) >= 0.05f) {
                        dao.insertWeightLog(todayEntry.copy(weightKg = sample.weightKg))
                    }
                } else if (sample.dateStr !in existingDates) {
                    dao.insertWeightLog(WeightLogEntity(date = sample.dateStr, weightKg = sample.weightKg))
                    existingDates.add(sample.dateStr)
                }
            }

            if (hasNewWeight && todayStr !in existingDates) {
                dao.insertWeightLog(WeightLogEntity(date = todayStr, weightKg = latestWeight))
            }

            if (summary.leanBodyMassKg != null || summary.bodyFatPercent != null || hasNewWeight || syncedHeight != currentProf.heightCm) {
                val autoCalc = NutritionCalculator.calculate(
                    weightKg = latestWeight,
                    heightCm = syncedHeight,
                    age = currentProf.age,
                    isMale = currentProf.isMale,
                    activityMultiplier = currentProf.activityMultiplier,
                    goalPhase = currentProf.goalPhase,
                    leanBodyMassKg = summary.leanBodyMassKg,
                    bodyFatPercent = summary.bodyFatPercent
                )
                val changed = abs(currentProf.weightKg - latestWeight) >= 0.05f ||
                    currentProf.heightCm != syncedHeight ||
                    currentProf.targetCalories != autoCalc.targetCalories ||
                    currentProf.targetProtein != autoCalc.proteinGrams ||
                    currentProf.targetCarbs != autoCalc.carbsGrams ||
                    currentProf.targetFat != autoCalc.fatGrams

                if (changed) {
                    dao.upsertProfile(
                        currentProf.copy(
                            weightKg = latestWeight,
                            heightCm = syncedHeight,
                            targetCalories = autoCalc.targetCalories,
                            targetProtein = autoCalc.proteinGrams,
                            targetCarbs = autoCalc.carbsGrams,
                            targetFat = autoCalc.fatGrams
                        )
                    )
                }
            }

            if (showFeedbackBanner) {
                _statusBanner.value = if (summary.hasPermissions) {
                    val wInfo = summary.latestWeightKg?.let { "${"%.1f".format(it)} kg" } ?: "keine Waage"
                    val kfaInfo = summary.bodyFatPercent?.let { " · ${"%.1f".format(it)}% KFA" }.orEmpty()
                    "Health Connect sync: $wInfo$kfaInfo (${summary.todaySteps} Schritte)"
                } else {
                    summary.statusMessage
                }
            }
        }
    }

    fun startRestTimer(seconds: Int, exerciseName: String) {
        timerJob?.cancel()
        _restTimer.value = RestTimerState(true, seconds, seconds, exerciseName)
        timerJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                _restTimer.value = _restTimer.value.copy(isRunning = true, remainingSeconds = left)
                timerNotifier.showRunning(left, exerciseName)
                delay(1000L)
                left--
            }
            _restTimer.value = RestTimerState(false, 0, seconds, exerciseName)
            timerNotifier.showFinished(exerciseName)
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimer.value
        if (!current.isRunning) return
        startRestTimer((current.remainingSeconds + deltaSeconds).coerceAtLeast(5), current.exerciseName)
    }

    fun stopRestTimer() {
        timerJob?.cancel()
        _restTimer.value = RestTimerState()
        timerNotifier.cancel()
    }

    fun setActiveSplit(splitType: String) {
        viewModelScope.launch {
            val hasSplitTemplates = dao.observeTemplates().first().any { it.splitType == splitType }
            if (!hasSplitTemplates) {
                val extra = SplitPresetCatalog.templatesForSplit(splitType)
                if (extra.isNotEmpty()) dao.insertTemplates(extra)
            }
            dao.upsertProfile(profile.value.copy(activeSplit = splitType))
            _statusBanner.value = "Split gewechselt: ${SplitPresetCatalog.displayNameFor(splitType)}"
        }
    }

    fun toggleExerciseUnit(template: WorkoutTemplateEntity) {
        val nextUnit = if (template.unit == "kg") "lbs" else "kg"
        val nextStep = if (nextUnit == "lbs") 5.0f else 2.5f
        viewModelScope.launch { dao.updateTemplate(template.copy(unit = nextUnit, weightStep = nextStep)) }
    }

    fun updateExerciseSetupNote(template: WorkoutTemplateEntity, note: String) {
        viewModelScope.launch { dao.updateTemplate(template.copy(setupNote = note.trim())) }
    }

    fun updateTemplateTargets(template: WorkoutTemplateEntity, sets: Int, repMin: Int, repMax: Int) {
        viewModelScope.launch {
            dao.updateTemplate(template.copy(targetSets = sets.coerceIn(1, 8), repMin = repMin.coerceIn(1, 30), repMax = repMax.coerceAtLeast(repMin).coerceIn(1, 35)))
            _statusBanner.value = "Ziel angepasst"
        }
    }

    fun applyAiTrainingCoachPlan(focusPrompt: String) {
        viewModelScope.launch {
            val activeSplit = profile.value.activeSplit
            val currentSplitTemplates = workoutTemplates.value.filter { it.splitType == activeSplit }
            if (currentSplitTemplates.isEmpty()) return@launch
            val lower = focusPrompt.lowercase()
            val focusGroups = buildSet {
                if (lower.contains("rücken") || lower.contains("ruecken") || lower.contains("lat") || lower.isBlank()) addAll(listOf("Latissimus", "Oberer Rücken", "Hintere Schulter"))
                if (lower.contains("trizeps") || lower.contains("arm") || lower.isBlank()) add("Trizeps")
                if (lower.contains("unterarm") || lower.contains("griff")) add("Unterarm & Griffkraft")
                if (lower.contains("bizeps")) add("Bizeps")
                if (lower.contains("schulter")) addAll(listOf("Seitliche Schulter", "Vordere Schulter"))
                if (lower.contains("brust")) addAll(listOf("Brust", "Obere Brust"))
            }
            val reduceGroups = buildSet {
                if (lower.contains("weniger quad") || lower.contains("quads") || lower.isBlank()) add("Quads")
            }
            currentSplitTemplates.forEach { tmpl ->
                when {
                    tmpl.muscleGroup in reduceGroups && tmpl.targetSets > 1 -> dao.updateTemplate(tmpl.copy(targetSets = tmpl.targetSets - 1))
                    tmpl.muscleGroup in focusGroups && tmpl.targetSets < 3 -> dao.updateTemplate(tmpl.copy(targetSets = tmpl.targetSets + 1))
                }
            }
            _statusBanner.value = "Satzvolumen angepasst"
        }
    }

    fun swapExerciseInTemplate(template: WorkoutTemplateEntity, replacement: ExerciseCatalogEntity) {
        viewModelScope.launch {
            dao.updateTemplate(template.copy(exerciseName = replacement.name, muscleGroup = replacement.muscleGroup, unit = replacement.defaultUnit, weightStep = replacement.defaultWeightStep, setupNote = replacement.setupNote.ifBlank { template.setupNote }))
            _statusBanner.value = "Geändert zu: ${replacement.name}"
        }
    }

    fun addExerciseToSplitDay(splitType: String, dayCode: String, dayTitle: String, exercise: ExerciseCatalogEntity, sets: Int = 2, repMin: Int = 6, repMax: Int = 10) {
        viewModelScope.launch {
            val nextIdx = workoutTemplates.value.count { it.splitType == splitType && it.dayCode == dayCode } + 1
            dao.insertTemplate(WorkoutTemplateEntity(splitType = splitType, dayCode = dayCode, dayTitle = dayTitle, exerciseName = exercise.name, muscleGroup = exercise.muscleGroup, targetSets = sets, repMin = repMin, repMax = repMax, unit = exercise.defaultUnit, weightStep = exercise.defaultWeightStep, setupNote = exercise.setupNote, orderIndex = nextIdx))
            _statusBanner.value = "${exercise.name} hinzugefügt"
        }
    }

    fun removeTemplateExercise(template: WorkoutTemplateEntity) { viewModelScope.launch { dao.deleteTemplate(template) } }

    fun createCustomExercise(name: String, muscleGroup: String, equipment: String, unit: String, setupNote: String, instructions: String, alsoAddToSplitDay: Triple<String, String, String>? = null) {
        viewModelScope.launch {
            val step = if (unit == "lbs") 5.0f else 2.5f
            val ex = ExerciseCatalogEntity(name = name.trim(), muscleGroup = muscleGroup, equipment = equipment.trim().ifBlank { "Frei" }, defaultUnit = unit, defaultWeightStep = step, setupNote = setupNote.trim(), isCustom = true, instructions = instructions.trim().ifBlank { SeedData.defaultInstructionsFor(name, muscleGroup) }, visualType = SeedData.visualTypeForMuscle(muscleGroup))
            dao.insertExercise(ex)
            alsoAddToSplitDay?.let { (split, dayCode, dayTitle) -> addExerciseToSplitDay(split, dayCode, dayTitle, ex) }
            _statusBanner.value = "Übung gespeichert"
        }
    }

    fun logWorkoutSet(template: WorkoutTemplateEntity, setNumber: Int, weight: Float, reps: Int, rir: Int, autoStartRestSeconds: Int = 120) {
        viewModelScope.launch {
            dao.insertWorkoutSet(WorkoutSetEntity(date = todayStr, splitType = template.splitType, dayCode = template.dayCode, exerciseName = template.exerciseName, setNumber = setNumber, weight = weight, unit = template.unit, reps = reps, rir = rir))
            healthManager.writeWorkoutSession("APEX FIT – ${template.dayTitle} (${template.exerciseName})")
            startRestTimer(autoStartRestSeconds, template.exerciseName)
        }
    }

    fun updateWorkoutSet(set: WorkoutSetEntity) { viewModelScope.launch { dao.updateWorkoutSet(set) } }
    fun deleteWorkoutSet(set: WorkoutSetEntity) { viewModelScope.launch { dao.deleteWorkoutSet(set) } }

    fun logCardio(activityType: String, durationMinutes: Int, distanceKm: Float, caloriesBurned: Int, avgHeartRate: Int, notes: String) {
        viewModelScope.launch {
            dao.insertCardioLog(CardioLogEntity(date = todayStr, activityType = activityType, durationMinutes = durationMinutes, distanceKm = distanceKm, caloriesBurned = caloriesBurned, avgHeartRate = avgHeartRate, notes = notes.trim()))
            healthManager.writeWorkoutSession("APEX FIT Cardio – $activityType", durationMinutes.toLong(), isCardio = true)
            _statusBanner.value = "Cardio gespeichert"
        }
    }

    fun deleteCardio(log: CardioLogEntity) { viewModelScope.launch { dao.deleteCardioLog(log) } }

    fun setExceptionForDays(startDate: LocalDate, daysCount: Int, type: String, note: String) {
        viewModelScope.launch {
            val safeDays = daysCount.coerceIn(1, 30)
            for (i in 0 until safeDays) {
                dao.upsertDayException(DayExceptionEntity(date = startDate.plusDays(i.toLong()).toString(), type = type, note = note.trim()))
            }
            _statusBanner.value = "Ausnahme eingetragen"
        }
    }

    fun removeException(date: String) { viewModelScope.launch { dao.deleteDayExceptionByDate(date) } }

    fun addWater(amountMl: Int, date: String = _selectedNutritionDate.value.toString()) {
        viewModelScope.launch {
            dao.insertWater(WaterLogEntity(date = date, amountMl = amountMl))
            if (date == todayStr) healthManager.writeHydrationMl(amountMl)
        }
    }

    fun addCaffeine(label: String, amountMg: Int, isBeforeNoon: Boolean, date: String = _selectedNutritionDate.value.toString(), customHour: Int? = null) {
        val now = LocalTime.now()
        val hour = customHour ?: if (isBeforeNoon) (if (now.hour < 12) now.hour else 9) else (if (now.hour >= 12) now.hour else 14)
        val minute = if (customHour != null) 0 else now.minute
        viewModelScope.launch { dao.insertCaffeine(CaffeineLogEntity(date = date, label = label, amountMg = amountMg, hourOfDay = hour, minuteOfDay = minute)) }
    }

    fun deleteCaffeine(log: CaffeineLogEntity) { viewModelScope.launch { dao.deleteCaffeine(log) } }

    fun toggleSupplementCheck(supplementId: Long, currentlyChecked: Boolean, date: String = _selectedNutritionDate.value.toString()) {
        viewModelScope.launch {
            if (currentlyChecked) dao.removeSupplementCheck(date, supplementId)
            else dao.insertSupplementCheck(SupplementCheckEntity(date = date, supplementId = supplementId))
        }
    }

    fun addSupplement(name: String, dosage: String) { viewModelScope.launch { dao.insertSupplement(SupplementItemEntity(name = name.trim(), dosage = dosage.trim())) } }
    fun deleteSupplement(item: SupplementItemEntity) { viewModelScope.launch { dao.deleteSupplement(item) } }

    fun logWeight(weightKg: Float) {
        viewModelScope.launch {
            dao.insertWeightLog(WeightLogEntity(date = todayStr, weightKg = weightKg))
            val prof = profile.value
            val summary = _healthSummary.value
            val recalc = NutritionCalculator.calculate(
                weightKg = weightKg,
                heightCm = prof.heightCm,
                age = prof.age,
                isMale = prof.isMale,
                activityMultiplier = prof.activityMultiplier,
                goalPhase = prof.goalPhase,
                leanBodyMassKg = summary.leanBodyMassKg,
                bodyFatPercent = summary.bodyFatPercent
            )
            dao.upsertProfile(
                prof.copy(
                    weightKg = weightKg,
                    targetCalories = recalc.targetCalories,
                    targetProtein = recalc.proteinGrams,
                    targetCarbs = recalc.carbsGrams,
                    targetFat = recalc.fatGrams
                )
            )
            healthManager.writeWeightKg(weightKg)
            _statusBanner.value = "Gewicht gespeichert (${recalc.formulaUsed})"
        }
    }

    fun applyCalorieDelta(deltaKcal: Int) {
        if (deltaKcal == 0) return
        viewModelScope.launch {
            val p = profile.value
            val newKcal = (p.targetCalories + deltaKcal).coerceAtLeast(1400)
            val newCarbs = (p.targetCarbs + (deltaKcal / 4)).coerceAtLeast(60)
            dao.upsertProfile(p.copy(targetCalories = newKcal, targetCarbs = newCarbs))
        }
    }

    fun logFood(name: String, grams: Float, calories: Int, protein: Float, carbs: Float, fat: Float, source: String, mealCategory: String = "SNACK", date: String = _selectedNutritionDate.value.toString(), alsoSaveToLibrary: Boolean = false) {
        viewModelScope.launch {
            dao.insertFoodLog(FoodLogEntity(date = date, name = name, grams = grams, calories = calories, protein = protein, carbs = carbs, fat = fat, source = source, mealCategory = mealCategory))
            if (alsoSaveToLibrary && grams > 0f) {
                val f = 100f / grams
                dao.insertSavedFood(SavedFoodEntity(name = name, kcalPer100g = calories * f, proteinPer100g = protein * f, carbsPer100g = carbs * f, fatPer100g = fat * f, defaultPortionGrams = grams, isPinned = true))
            }
            if (date == todayStr) healthManager.writeNutrition(name, calories, protein, carbs, fat)
        }
    }

    fun copyMealFromPreviousDay(mealCategory: String) {
        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val prevDateStr = targetDate.minusDays(1).toString()
            val prevMealLogs = dao.getFoodLogsByDateOnce(prevDateStr).filter { it.mealCategory == mealCategory }
            if (prevMealLogs.isEmpty()) {
                _statusBanner.value = "Am Vortag gibt es für diese Mahlzeit keinen Eintrag"
            } else {
                val copies = prevMealLogs.map { it.copy(id = 0, date = targetDate.toString(), source = "COPY") }
                dao.insertFoodLogs(copies)
                _statusBanner.value = "${copies.size} Einträge vom Vortag übernommen"
            }
        }
    }

    fun toggleSavedFoodPin(food: SavedFoodEntity) { viewModelScope.launch { dao.updateSavedFood(food.copy(isPinned = !food.isPinned)) } }
    fun deleteFoodLog(log: FoodLogEntity) { viewModelScope.launch { dao.deleteFoodLog(log) } }
    fun saveCustomFood(food: SavedFoodEntity) { viewModelScope.launch { dao.insertSavedFood(food) } }
    fun deleteSavedFood(food: SavedFoodEntity) { viewModelScope.launch { dao.deleteSavedFood(food) } }
    fun addCustomRecipe(recipe: RecipeEntity) { viewModelScope.launch { dao.insertRecipe(recipe) } }

    fun importChefkochUrl(url: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            val res = NutritionAiService.importRecipeFromUrl(url)
            _isLoadingExternal.value = false
            if (res == null) _statusBanner.value = "Rezept konnte nicht ausgelesen werden"
            else _importedRecipe.value = res
        }
    }

    fun clearImportedRecipe() { _importedRecipe.value = null }
    fun addRecipeToShoppingList(recipe: RecipeEntity) { }
    fun toggleShoppingItem(item: ShoppingItemEntity) { viewModelScope.launch { dao.updateShoppingItem(item.copy(isChecked = !item.isChecked)) } }
    fun clearCheckedShoppingItems() { viewModelScope.launch { dao.clearCheckedShoppingItems() } }
    fun addManualShoppingItem(text: String) { }

    fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            val found = NutritionAiService.fetchProductByBarcode(barcode)
            _scannedProduct.value = found
            _isLoadingExternal.value = false
            if (found == null) _statusBanner.value = "Barcode '$barcode' nicht gefunden"
        }
    }

    fun searchOnlineProducts(query: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _onlineSearchResults.value = NutritionAiService.searchOpenFoodFacts(query)
            _isLoadingExternal.value = false
        }
    }

    fun clearOnlineSearch() { _onlineSearchResults.value = emptyList() }
    fun clearScannedProduct() { _scannedProduct.value = null }
    fun selectScannedProduct(prod: ScannedProductResult) { _scannedProduct.value = prod }

    fun analyzeFoodPhoto(bitmap: Bitmap, hint: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _photoEstimate.value = NutritionAiService.analyzeMealPhoto(bitmap, hint)
            _isLoadingExternal.value = false
        }
    }

    fun clearPhotoEstimate() { _photoEstimate.value = null }
    fun updateProfileGoals(updated: UserProfileEntity) { viewModelScope.launch { dao.upsertProfile(updated); _statusBanner.value = "Gespeichert" } }
}
