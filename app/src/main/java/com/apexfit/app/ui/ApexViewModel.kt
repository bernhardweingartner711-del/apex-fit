package com.apexfit.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.room.withTransaction
import com.apexfit.app.domain.WorkoutRules
import com.apexfit.app.domain.WorkoutScheduleManager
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
    private val db = ApexDatabase.getInstance(application)
    private val dao = db.dao()
    val healthManager = HealthConnectManager(application)
    private val timerNotifier = RestTimerNotifier(application)

    private val _today = MutableStateFlow(LocalDate.now())
    val today = _today.asStateFlow()
    private val todayStr: String get() = LocalDate.now().toString()
    fun checkDate() {
        val old = _today.value
        val now = LocalDate.now()
        if (old != now) {
            _today.value = now
            if (_selectedNutritionDate.value == old) _selectedNutritionDate.value = now
        }
    }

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

    val todayFoodLogs: StateFlow<List<FoodLogEntity>> = _today.flatMapLatest { dao.observeFoodLogsByDate(it.toString()) }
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

    val todayWaterLogs: StateFlow<List<WaterLogEntity>> = _today.flatMapLatest { dao.observeWaterByDate(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayCaffeineLogs: StateFlow<List<CaffeineLogEntity>> = _today.flatMapLatest { dao.observeCaffeineByDate(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weightLogs: StateFlow<List<WeightLogEntity>> = dao.observeWeightLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supplements: StateFlow<List<SupplementItemEntity>> = dao.observeSupplements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySupplementChecks: StateFlow<List<SupplementCheckEntity>> = _today.flatMapLatest { dao.observeSupplementChecksByDate(it.toString()) }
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
    val training = WorkoutStore(db, viewModelScope, healthManager, ::runTimer) { _statusBanner.value = it }
    private var beforeFocus: Pair<String,List<WorkoutTemplateEntity>>? = null
    val hasUndo = MutableStateFlow(false)
    private var syncing = false
    private var seeded = false
    override fun onCleared() {
        RestTimerNotifier.onCancelRequested = null
        super.onCleared()
    }

    init {
        RestTimerNotifier.onCancelRequested = { stopRestTimer() }
        viewModelScope.launch {
            while (true) {
                checkDate()
                delay(30_000)
            }
        }
        viewModelScope.launch {
            seedAndUpgradeIfNeeded()
            seeded = true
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
                val kcalLeft = WorkoutRules.goalForDay(prof, WorkoutScheduleManager.scheduleState.value.trainingDays, date = LocalDate.now()).targetCalories - foods.sumOf { it.calories }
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

        val existingTemplates = dao.currentTemplates()
        val existingSplitTypes = existingTemplates.map { it.splitType }.toSet()
        val missingExtraTemplates = SplitPresetCatalog.extraSplitTemplates()
            .filter { it.splitType !in existingSplitTypes }
        if (missingExtraTemplates.isNotEmpty()) {
            dao.insertTemplates(missingExtraTemplates)
        }

        // Never replace an existing plan on startup. New presets are seeded above.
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
        checkDate()
        if (syncing || !seeded) return
        syncing = true
        viewModelScope.launch {
            try {
            val summary = healthManager.readTodaySummary()
            _healthSummary.value = summary

            val currentProf = dao.currentProfile() ?: profile.value
            val latestSample = summary.recentExternalWeights.maxByOrNull { it.timestampMillis }
            val local = dao.observeWeightLogs().first().firstOrNull()
            val latestWeight = if (latestSample != null && latestSample.weightKg > 30f &&
                latestSample.timestampMillis > (local?.timestampMillis ?: 0L))
                latestSample.weightKg else local?.weightKg ?: currentProf.weightKg
            val hasNewWeight = latestWeight != currentProf.weightKg
            val syncedHeight = summary.heightCm?.takeIf { it in 100..240 } ?: currentProf.heightCm

            val existingWeights = dao.observeWeightLogs().first()
            for (sample in summary.recentExternalWeights) {
                if (sample.weightKg <= 30f) continue
                val entry = existingWeights.firstOrNull { it.date == sample.dateStr }
                if (entry == null) {
                    dao.insertWeightLog(WeightLogEntity(date = sample.dateStr, weightKg = sample.weightKg, timestampMillis = sample.timestampMillis))
                } else if (sample.timestampMillis > entry.timestampMillis && abs(entry.weightKg - sample.weightKg) >= 0.05f) {
                    dao.updateWeight(entry.copy(weightKg = sample.weightKg, timestampMillis = sample.timestampMillis))
                }
            }
            if (summary.leanBodyMassKg != null || summary.bodyFatPercent != null || hasNewWeight || syncedHeight != currentProf.heightCm) {
                val autoCalc = NutritionCalculator.calculate(
                    weightKg = latestWeight,
                    heightCm = syncedHeight,
                    age = currentProf.age,
                    isMale = currentProf.isMale,
                    activityMultiplier = currentProf.activityMultiplier,
                    goalPhase = currentProf.goalPhase, performanceOffsetKcal = currentProf.adaptiveOffset,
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
                        (dao.currentProfile() ?: currentProf).copy(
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
            } finally { syncing = false }
        }
    }

    private fun runTimer(until: Long, exerciseName: String) {
        timerJob?.cancel()
        if (until <= System.currentTimeMillis()) {
            _restTimer.value = RestTimerState()
            timerNotifier.cancel()
            return
        }
        timerJob = viewModelScope.launch {
            fun left() = ((until - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtLeast(0)
            val total = left()
            while (left() > 0) {
                val remaining = left()
                _restTimer.value = RestTimerState(true, remaining, total, exerciseName)
                timerNotifier.showRunning(remaining, exerciseName)
                delay(1000)
            }
            _restTimer.value = RestTimerState()
            timerNotifier.showFinished(exerciseName)
        }
    }
    fun startRestTimer(seconds: Int, exerciseName: String) {
        val end = System.currentTimeMillis() + 1000L * seconds
        runTimer(end, exerciseName)
        training.setDeadline(end)
    }
    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimer.value
        if (current.isRunning) startRestTimer((current.remainingSeconds + deltaSeconds).coerceIn(5,600),current.exerciseName)
    }
    fun stopRestTimer() {
        runTimer(0,"")
        training.setDeadline(0)
    }

    fun setActiveSplit(splitType: String) = applyPlan(splitType, "")

    fun applyPlan(splitType: String, prompt: String) {
        viewModelScope.launch {
            val current = dao.currentProfile() ?: profile.value
            val rows = dao.currentTemplates().filter { it.splitType == splitType }
            if (rows.isEmpty()) { _statusBanner.value = "Kein Trainingstag verfügbar"; return@launch }
            val changed = WorkoutRules.focus(rows, prompt)
            if (current.activeSplit == splitType && changed == rows) {
                _statusBanner.value = "Plan unverändert"
                return@launch
            }
            db.withTransaction {
                if (changed != rows) dao.updateTemplates(changed)
                if (current.activeSplit != splitType) dao.upsertProfile(current.copy(activeSplit = splitType))
            }
            beforeFocus = current.activeSplit to rows
            hasUndo.value = true
            val cfg = WorkoutScheduleManager.scheduleState.value
            val days = SplitPresetCatalog.findByCode(splitType).daysPerWeek
            if (cfg.trainingDays.size != days) {
                _statusBanner.value = "Split gespeichert · Wähle $days Trainingstage unter Einstellungen"
            } else _statusBanner.value = "Trainingsplan gespeichert"
        }
    }

    fun undoPlan() {
        val (split, rows) = beforeFocus ?: return
        viewModelScope.launch {
            db.withTransaction {
                val prior = rows.associateBy { it.id }
                val matching = dao.currentTemplates().filter { it.id in prior }.map {
                    it.copy(targetSets = prior.getValue(it.id).targetSets)
                }
                dao.updateTemplates(matching)
                dao.currentProfile()?.let { dao.upsertProfile(it.copy(activeSplit = split)) }
            }
            beforeFocus = null
            hasUndo.value = false
            _statusBanner.value = "Planänderung rückgängig gemacht"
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

    fun applyAiTrainingCoachPlan(focusPrompt: String) = applyPlan(profile.value.activeSplit, focusPrompt)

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


    fun updateWorkoutSet(set: WorkoutSetEntity) { viewModelScope.launch { dao.updateWorkoutSet(set) } }
    fun deleteWorkoutSet(set: WorkoutSetEntity) { viewModelScope.launch { dao.deleteWorkoutSet(set) } }

    fun logCardio(activityType: String, durationMinutes: Int, distanceKm: Float, caloriesBurned: Int, avgHeartRate: Int, notes: String) {
        viewModelScope.launch {
            dao.insertCardioLog(CardioLogEntity(date = todayStr, activityType = activityType, durationMinutes = durationMinutes, distanceKm = distanceKm, caloriesBurned = caloriesBurned, avgHeartRate = avgHeartRate, notes = notes.trim()))
            val end = System.currentTimeMillis()
            healthManager.writeWorkoutSession("APEX FIT Cardio – $activityType", end - durationMinutes * 60_000L, end, activityType)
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

    fun calorieOffset(profile:UserProfileEntity,weights:List<WeightLogEntity>,foods:List<FoodLogEntity>,exceptions:List<DayExceptionEntity>) =
        WorkoutRules.adaptive(profile,weights,foods,exceptions)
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
                goalPhase = prof.goalPhase, performanceOffsetKcal = prof.adaptiveOffset,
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
    fun addRecipeToShoppingList(recipe: RecipeEntity) {
        viewModelScope.launch {
            val entries = recipe.ingredientsList().map { ShoppingItemEntity(ingredient = it, sourceRecipe = recipe.title) }
            dao.insertShoppingItems(entries)
            _statusBanner.value = "${entries.size} Zutaten auf der Einkaufsliste"
        }
    }
    fun toggleShoppingItem(item: ShoppingItemEntity) { viewModelScope.launch { dao.updateShoppingItem(item.copy(isChecked = !item.isChecked)) } }
    fun clearCheckedShoppingItems() { viewModelScope.launch { dao.clearCheckedShoppingItems() } }
    fun addManualShoppingItem(text: String) {
        if (text.isNotBlank()) viewModelScope.launch {
            dao.insertShoppingItems(listOf(ShoppingItemEntity(ingredient = text.trim(), sourceRecipe = "Manuell")))
        }
    }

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
