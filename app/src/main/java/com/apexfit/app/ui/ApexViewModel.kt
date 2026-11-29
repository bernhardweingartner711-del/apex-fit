package com.apexfit.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexfit.app.data.*
import com.apexfit.app.domain.HabitStreakEngine
import com.apexfit.app.health.HealthConnectManager
import com.apexfit.app.health.HealthSummary
import com.apexfit.app.network.BodyFatPhotoEstimate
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

    private val _bodyFatPhotoEstimate = MutableStateFlow<BodyFatPhotoEstimate?>(null)
    val bodyFatPhotoEstimate: StateFlow<BodyFatPhotoEstimate?> = _bodyFatPhotoEstimate.asStateFlow()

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
        if (dao.countCatalog() == 0) {
            dao.upsertProfile(UserProfileEntity())
            dao.insertExercises(SeedData.defaultExerciseCatalog())
        } else {
            val existing = dao.getCatalogOnce()
            existing.filter { it.instructions.isBlank() }.forEach { ex ->
                dao.updateExercise(
                    ex.copy(
                        instructions = SeedData.defaultInstructionsFor(ex.name, ex.muscleGroup),
                        visualType = SeedData.visualTypeForMuscle(ex.muscleGroup)
                    )
                )
            }
            // Neue "Unterarm & Griffkraft"-Übungen ergänzen, falls noch nicht vorhanden
            val existingNames = existing.map { it.name }.toSet()
            val newForearmExercises = SeedData.defaultExerciseCatalog().filter {
                it.muscleGroup == "Unterarm & Griffkraft" && it.name !in existingNames
            }
            if (newForearmExercises.isNotEmpty()) {
                dao.insertExercises(newForearmExercises)
            }
        }
        if (dao.countTemplates() == 0) {
            dao.insertTemplates(SeedData.defaultWorkoutTemplates())
        }
        val existingRecipes = dao.getRecipesOnce()
        if (existingRecipes.isEmpty()) {
            dao.insertRecipes(SeedData.defaultRecipes())
            SeedData.defaultSavedFoods().forEach { dao.insertSavedFood(it) }
            SeedData.defaultComboMeals().forEach { dao.insertComboMeal(it) }
        } else {
            val existingTitles = existingRecipes.map { it.title }.toSet()
            val missing = SeedData.defaultRecipes().filter { it.title !in existingTitles }
            if (missing.isNotEmpty()) {
                dao.insertRecipes(missing)
            }
        }
        if (dao.countSupplements() == 0) {
            dao.insertSupplements(SeedData.defaultSupplements())
        }
    }

    fun clearBanner() { _statusBanner.value = null }

    fun shiftNutritionDate(days: Long) {
        _selectedNutritionDate.value = _selectedNutritionDate.value.plusDays(days)
    }

    fun resetNutritionDateToToday() {
        _selectedNutritionDate.value = LocalDate.now()
    }

    fun refreshHealthConnect() {
        viewModelScope.launch {
            val summary = healthManager.readTodaySummary()
            _healthSummary.value = summary
            summary.latestWeightKg?.let { w ->
                val alreadyLoggedToday = weightLogs.value.any { it.date == todayStr }
                if (!alreadyLoggedToday && w > 30f) {
                    dao.insertWeightLog(WeightLogEntity(date = todayStr, weightKg = w))
                }
            }
        }
    }

    fun startRestTimer(seconds: Int, exerciseName: String) {
        timerJob?.cancel()
        _restTimer.value = RestTimerState(
            isRunning = true,
            remainingSeconds = seconds,
            totalSeconds = seconds,
            exerciseName = exerciseName
        )
        timerJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                _restTimer.value = _restTimer.value.copy(isRunning = true, remainingSeconds = left)
                timerNotifier.showRunning(left, exerciseName)
                delay(1000L)
                left--
            }
            _restTimer.value = RestTimerState(isRunning = false, remainingSeconds = 0, totalSeconds = seconds, exerciseName = exerciseName)
            timerNotifier.showFinished(exerciseName)
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimer.value
        if (!current.isRunning) return
        val newLeft = (current.remainingSeconds + deltaSeconds).coerceAtLeast(5)
        startRestTimer(newLeft, current.exerciseName)
    }

    fun stopRestTimer() {
        timerJob?.cancel()
        _restTimer.value = RestTimerState()
        timerNotifier.cancel()
    }

    fun setActiveSplit(splitType: String) {
        viewModelScope.launch { dao.upsertProfile(profile.value.copy(activeSplit = splitType)) }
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
            dao.updateTemplate(
                template.copy(
                    targetSets = sets.coerceIn(1, 8),
                    repMin = repMin.coerceIn(1, 30),
                    repMax = repMax.coerceAtLeast(repMin).coerceIn(1, 35)
                )
            )
            _statusBanner.value = "Ziel angepasst: ${sets}x $repMin–$repMax Wdh."
        }
    }

    fun applyAiTrainingCoachPlan(focusPrompt: String) {
        viewModelScope.launch {
            val activeSplit = profile.value.activeSplit
            val currentSplitTemplates = workoutTemplates.value.filter { it.splitType == activeSplit }
            if (currentSplitTemplates.isEmpty()) return@launch

            val lower = focusPrompt.lowercase()
            val wantsBack = lower.contains("rücken") || lower.contains("ruecken") || lower.contains("lat") || lower.contains("back") || lower.isBlank()
            val wantsTriceps = lower.contains("trizeps") || lower.contains("triceps") || lower.contains("arm") || lower.isBlank()
            val wantsForearms = lower.contains("unterarm") || lower.contains("griff") || lower.contains("grip")
            val wantsBiceps = lower.contains("bizeps") || lower.contains("biceps")
            val wantsShoulders = lower.contains("schulter") || lower.contains("seitheben") || lower.contains("delt")
            val wantsChest = lower.contains("brust") || lower.contains("chest")
            val cutQuads = lower.contains("weniger quad") || lower.contains("weniger bein") || lower.contains("quads") || lower.isBlank()

            val focusGroups = buildSet {
                if (wantsBack) addAll(listOf("Latissimus", "Oberer Rücken", "Hintere Schulter"))
                if (wantsTriceps) add("Trizeps")
                if (wantsForearms) add("Unterarm & Griffkraft")
                if (wantsBiceps) add("Bizeps")
                if (wantsShoulders) {
                    add("Seitliche Schulter")
                    add("Vordere Schulter")
                }
                if (wantsChest) addAll(listOf("Brust", "Obere Brust"))
            }
            val reduceGroups = buildSet {
                if (cutQuads) add("Quads")
                if (lower.contains("weniger brust") && !wantsChest) add("Brust")
            }

            currentSplitTemplates.forEach { tmpl ->
                when {
                    tmpl.muscleGroup in reduceGroups && tmpl.targetSets > 1 -> {
                        dao.updateTemplate(tmpl.copy(targetSets = tmpl.targetSets - 1))
                    }
                    tmpl.muscleGroup in focusGroups && tmpl.targetSets < 3 -> {
                        dao.updateTemplate(tmpl.copy(targetSets = tmpl.targetSets + 1))
                    }
                }
            }

            val updatedSplit = workoutTemplates.value.filter { it.splitType == activeSplit }
            val currentTrizepsSets = updatedSplit.filter { it.muscleGroup == "Trizeps" }.sumOf { it.targetSets }
            if (wantsTriceps && currentTrizepsSets < 4) {
                val trizepsEx = exerciseCatalog.value.firstOrNull { it.muscleGroup == "Trizeps" }
                val firstDay = currentSplitTemplates.firstOrNull()
                if (trizepsEx != null && firstDay != null) {
                    val alreadyInDay = updatedSplit.any { it.dayCode == firstDay.dayCode && it.exerciseName == trizepsEx.name }
                    if (!alreadyInDay) {
                        dao.insertTemplate(
                            WorkoutTemplateEntity(
                                splitType = activeSplit,
                                dayCode = firstDay.dayCode,
                                dayTitle = firstDay.dayTitle,
                                exerciseName = trizepsEx.name,
                                muscleGroup = trizepsEx.muscleGroup,
                                targetSets = 2,
                                repMin = 8,
                                repMax = 12,
                                unit = trizepsEx.defaultUnit,
                                weightStep = trizepsEx.defaultWeightStep,
                                setupNote = trizepsEx.setupNote,
                                orderIndex = updatedSplit.count { it.dayCode == firstDay.dayCode } + 1
                            )
                        )
                    }
                }
            }

            _statusBanner.value = "KI-Trainingsplan für deinen Fokus aktualisiert!"
        }
    }

    fun swapExerciseInTemplate(template: WorkoutTemplateEntity, replacement: ExerciseCatalogEntity) {
        viewModelScope.launch {
            dao.updateTemplate(
                template.copy(
                    exerciseName = replacement.name,
                    muscleGroup = replacement.muscleGroup,
                    unit = replacement.defaultUnit,
                    weightStep = replacement.defaultWeightStep,
                    setupNote = replacement.setupNote.ifBlank { template.setupNote }
                )
            )
            _statusBanner.value = "Getauscht auf: ${replacement.name}"
        }
    }

    fun addExerciseToSplitDay(
        splitType: String,
        dayCode: String,
        dayTitle: String,
        exercise: ExerciseCatalogEntity,
        sets: Int = 2,
        repMin: Int = 6,
        repMax: Int = 10
    ) {
        viewModelScope.launch {
            val nextIdx = workoutTemplates.value.count { it.splitType == splitType && it.dayCode == dayCode } + 1
            dao.insertTemplate(
                WorkoutTemplateEntity(
                    splitType = splitType,
                    dayCode = dayCode,
                    dayTitle = dayTitle,
                    exerciseName = exercise.name,
                    muscleGroup = exercise.muscleGroup,
                    targetSets = sets,
                    repMin = repMin,
                    repMax = repMax,
                    unit = exercise.defaultUnit,
                    weightStep = exercise.defaultWeightStep,
                    setupNote = exercise.setupNote,
                    orderIndex = nextIdx
                )
            )
            _statusBanner.value = "${exercise.name} zu $dayTitle hinzugefügt"
        }
    }

    fun removeTemplateExercise(template: WorkoutTemplateEntity) {
        viewModelScope.launch { dao.deleteTemplate(template) }
    }

    fun createCustomExercise(
        name: String,
        muscleGroup: String,
        equipment: String,
        unit: String,
        setupNote: String,
        instructions: String,
        alsoAddToSplitDay: Triple<String, String, String>? = null
    ) {
        viewModelScope.launch {
            val step = if (unit == "lbs") 5.0f else 2.5f
            val ex = ExerciseCatalogEntity(
                name = name.trim(),
                muscleGroup = muscleGroup,
                equipment = equipment.trim().ifBlank { "Frei" },
                defaultUnit = unit,
                defaultWeightStep = step,
                setupNote = setupNote.trim(),
                isCustom = true,
                instructions = instructions.trim().ifBlank { SeedData.defaultInstructionsFor(name, muscleGroup) },
                visualType = SeedData.visualTypeForMuscle(muscleGroup)
            )
            dao.insertExercise(ex)
            alsoAddToSplitDay?.let { (split, dayCode, dayTitle) ->
                addExerciseToSplitDay(split, dayCode, dayTitle, ex)
            }
            _statusBanner.value = "Übung '${ex.name}' gespeichert"
        }
    }

    fun logWorkoutSet(
        template: WorkoutTemplateEntity,
        setNumber: Int,
        weight: Float,
        reps: Int,
        rir: Int,
        autoStartRestSeconds: Int = 120
    ) {
        viewModelScope.launch {
            dao.insertWorkoutSet(
                WorkoutSetEntity(
                    date = todayStr,
                    splitType = template.splitType,
                    dayCode = template.dayCode,
                    exerciseName = template.exerciseName,
                    setNumber = setNumber,
                    weight = weight,
                    unit = template.unit,
                    reps = reps,
                    rir = rir
                )
            )
            healthManager.writeWorkoutSession("APEX FIT – ${template.dayTitle} (${template.exerciseName})")
            startRestTimer(autoStartRestSeconds, template.exerciseName)
        }
    }

    fun updateWorkoutSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            dao.updateWorkoutSet(set)
            _statusBanner.value = "Satz aktualisiert"
        }
    }

    fun deleteWorkoutSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            dao.deleteWorkoutSet(set)
            _statusBanner.value = "Satz gelöscht"
        }
    }

    fun logCardio(
        activityType: String,
        durationMinutes: Int,
        distanceKm: Float,
        caloriesBurned: Int,
        avgHeartRate: Int,
        notes: String
    ) {
        viewModelScope.launch {
            dao.insertCardioLog(
                CardioLogEntity(
                    date = todayStr,
                    activityType = activityType,
                    durationMinutes = durationMinutes,
                    distanceKm = distanceKm,
                    caloriesBurned = caloriesBurned,
                    avgHeartRate = avgHeartRate,
                    notes = notes.trim()
                )
            )
            healthManager.writeWorkoutSession("APEX FIT Cardio – $activityType", durationMinutes.toLong(), isCardio = true)
            _statusBanner.value = "Cardio '$activityType' ($durationMinutes Min.) gespeichert"
        }
    }

    fun deleteCardio(log: CardioLogEntity) {
        viewModelScope.launch { dao.deleteCardioLog(log) }
    }

    fun setExceptionForDays(startDate: LocalDate, daysCount: Int, type: String, note: String) {
        viewModelScope.launch {
            val safeDays = daysCount.coerceIn(1, 30)
            for (i in 0 until safeDays) {
                val d = startDate.plusDays(i.toLong()).toString()
                dao.upsertDayException(DayExceptionEntity(date = d, type = type, note = note.trim()))
            }
            val label = if (type == "SICK") "Krankheit" else "Urlaub"
            _statusBanner.value = "$label für $safeDays Tag(e) eingetragen – Serie geschützt!"
        }
    }

    fun removeException(date: String) {
        viewModelScope.launch {
            dao.deleteDayExceptionByDate(date)
            _statusBanner.value = "Ausnahme entfernt"
        }
    }

    fun addWater(amountMl: Int, date: String = _selectedNutritionDate.value.toString()) {
        viewModelScope.launch {
            dao.insertWater(WaterLogEntity(date = date, amountMl = amountMl))
            if (date == todayStr) healthManager.writeHydrationMl(amountMl)
        }
    }

    fun addCaffeine(
        label: String,
        amountMg: Int,
        isBeforeNoon: Boolean,
        date: String = _selectedNutritionDate.value.toString(),
        customHour: Int? = null
    ) {
        val now = LocalTime.now()
        val hour = customHour ?: if (isBeforeNoon) {
            if (now.hour < 12) now.hour else 9
        } else {
            if (now.hour >= 12) now.hour else 14
        }
        val minute = if (customHour != null) 0 else now.minute
        viewModelScope.launch {
            dao.insertCaffeine(
                CaffeineLogEntity(
                    date = date,
                    label = label,
                    amountMg = amountMg,
                    hourOfDay = hour,
                    minuteOfDay = minute
                )
            )
        }
    }

    fun deleteCaffeine(log: CaffeineLogEntity) {
        viewModelScope.launch { dao.deleteCaffeine(log) }
    }

    fun toggleSupplementCheck(
        supplementId: Long,
        currentlyChecked: Boolean,
        date: String = _selectedNutritionDate.value.toString()
    ) {
        viewModelScope.launch {
            if (currentlyChecked) {
                dao.removeSupplementCheck(date, supplementId)
            } else {
                dao.insertSupplementCheck(SupplementCheckEntity(date = date, supplementId = supplementId))
            }
        }
    }

    fun addSupplement(name: String, dosage: String) {
        viewModelScope.launch {
            dao.insertSupplement(SupplementItemEntity(name = name.trim(), dosage = dosage.trim()))
        }
    }

    fun deleteSupplement(item: SupplementItemEntity) {
        viewModelScope.launch { dao.deleteSupplement(item) }
    }

    fun logWeight(weightKg: Float) {
        viewModelScope.launch {
            dao.insertWeightLog(WeightLogEntity(date = todayStr, weightKg = weightKg))
            dao.upsertProfile(profile.value.copy(weightKg = weightKg))
            healthManager.writeWeightKg(weightKg)
            _statusBanner.value = "Gewicht ${"%.1f".format(weightKg)} kg gespeichert & synchronisiert"
        }
    }

    fun applyCalorieDelta(deltaKcal: Int) {
        if (deltaKcal == 0) return
        viewModelScope.launch {
            val p = profile.value
            val newKcal = (p.targetCalories + deltaKcal).coerceAtLeast(1400)
            val newCarbs = (p.targetCarbs + (deltaKcal / 4)).coerceAtLeast(60)
            dao.upsertProfile(p.copy(targetCalories = newKcal, targetCarbs = newCarbs))
            _statusBanner.value = "Kalorienziel angepasst auf $newKcal kcal"
        }
    }

    fun logFood(
        name: String,
        grams: Float,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        source: String,
        mealCategory: String = "SNACK",
        date: String = _selectedNutritionDate.value.toString(),
        alsoSaveToLibrary: Boolean = false
    ) {
        viewModelScope.launch {
            dao.insertFoodLog(
                FoodLogEntity(
                    date = date,
                    name = name,
                    grams = grams,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    source = source,
                    mealCategory = mealCategory
                )
            )
            if (alsoSaveToLibrary && grams > 0f) {
                val f = 100f / grams
                dao.insertSavedFood(
                    SavedFoodEntity(
                        name = name,
                        kcalPer100g = calories * f,
                        proteinPer100g = protein * f,
                        carbsPer100g = carbs * f,
                        fatPer100g = fat * f,
                        defaultPortionGrams = grams,
                        isPinned = true
                    )
                )
            }
            if (date == todayStr) {
                healthManager.writeNutrition(name, calories, protein, carbs, fat)
            }
        }
    }

    fun copyPreviousDayFoodLogs() {
        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val prevDateStr = targetDate.minusDays(1).toString()
            val prevLogs = dao.getFoodLogsByDateOnce(prevDateStr)
            if (prevLogs.isEmpty()) {
                _statusBanner.value = "Am Vortag ($prevDateStr) sind keine Mahlzeiten gespeichert."
            } else {
                val copies = prevLogs.map { it.copy(id = 0, date = targetDate.toString(), source = "COPY") }
                dao.insertFoodLogs(copies)
                _statusBanner.value = "${copies.size} Einträge vom Vortag kopiert!"
            }
        }
    }

    fun saveSelectedDayAsComboMeal(comboName: String) {
        val logs = selectedDateFoodLogs.value
        if (logs.isEmpty() || comboName.isBlank()) return
        viewModelScope.launch {
            dao.insertComboMeal(
                ComboMealEntity(
                    name = comboName.trim(),
                    ingredientsSummary = logs.joinToString(", ") { it.name },
                    totalGrams = logs.sumOf { it.grams.toDouble() }.toFloat(),
                    calories = logs.sumOf { it.calories },
                    protein = logs.sumOf { it.protein.toDouble() }.toFloat(),
                    carbs = logs.sumOf { it.carbs.toDouble() }.toFloat(),
                    fat = logs.sumOf { it.fat.toDouble() }.toFloat()
                )
            )
            _statusBanner.value = "Kombi-Mahlzeit '$comboName' gespeichert"
        }
    }

    fun toggleSavedFoodPin(food: SavedFoodEntity) {
        viewModelScope.launch {
            dao.updateSavedFood(food.copy(isPinned = !food.isPinned))
        }
    }

    fun deleteFoodLog(log: FoodLogEntity) {
        viewModelScope.launch { dao.deleteFoodLog(log) }
    }

    fun saveCustomFood(food: SavedFoodEntity) {
        viewModelScope.launch { dao.insertSavedFood(food) }
    }

    fun deleteSavedFood(food: SavedFoodEntity) {
        viewModelScope.launch { dao.deleteSavedFood(food) }
    }

    fun addCustomRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            dao.insertRecipe(recipe)
            _statusBanner.value = "Rezept '${recipe.title}' gespeichert"
        }
    }

    fun importChefkochUrl(url: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            val res = NutritionAiService.importRecipeFromUrl(url)
            _isLoadingExternal.value = false
            if (res == null) {
                _statusBanner.value = "Rezept konnte nicht automatisch ausgelesen werden – prüfe den Link."
            } else {
                _importedRecipe.value = res
            }
        }
    }

    fun clearImportedRecipe() { _importedRecipe.value = null }

    fun addRecipeToShoppingList(recipe: RecipeEntity) {
        viewModelScope.launch {
            val items = recipe.ingredientsList().map { ing ->
                ShoppingItemEntity(ingredient = ing, sourceRecipe = recipe.title, isChecked = false)
            }
            dao.insertShoppingItems(items)
            _statusBanner.value = "${items.size} Zutaten zur Einkaufsliste hinzugefügt"
        }
    }

    fun toggleShoppingItem(item: ShoppingItemEntity) {
        viewModelScope.launch { dao.updateShoppingItem(item.copy(isChecked = !item.isChecked)) }
    }

    fun clearCheckedShoppingItems() {
        viewModelScope.launch { dao.clearCheckedShoppingItems() }
    }

    fun addManualShoppingItem(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            dao.insertShoppingItems(listOf(ShoppingItemEntity(ingredient = text.trim(), sourceRecipe = "Manuell")))
        }
    }

    fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            val found = NutritionAiService.fetchProductByBarcode(barcode)
            _scannedProduct.value = found
            _isLoadingExternal.value = false
            if (found == null) _statusBanner.value = "Barcode '$barcode' nicht bei Open Food Facts gefunden."
        }
    }

    fun scanNutritionLabelFromPhoto(bitmap: Bitmap, hint: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            val found = NutritionAiService.scanNutritionLabelPhoto(bitmap, hint)
            _scannedProduct.value = found
            _isLoadingExternal.value = false
        }
    }

    fun estimateBodyFatFromPhoto(bitmap: Bitmap, isMale: Boolean, weightKg: Float, heightCm: Int) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _bodyFatPhotoEstimate.value = NutritionAiService.estimateBodyFatFromPhoto(bitmap, isMale, weightKg, heightCm)
            _isLoadingExternal.value = false
        }
    }

    fun clearBodyFatPhotoEstimate() { _bodyFatPhotoEstimate.value = null }

    fun searchOnlineProducts(query: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _onlineSearchResults.value = NutritionAiService.searchOpenFoodFacts(query)
            _isLoadingExternal.value = false
        }
    }

    fun clearOnlineSearch() { _onlineSearchResults.value = emptyList() }
    fun clearScannedProduct() { _scannedProduct.value = null }

    fun selectScannedProduct(prod: ScannedProductResult) {
        _scannedProduct.value = prod
    }

    fun analyzeFoodPhoto(bitmap: Bitmap, hint: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _photoEstimate.value = NutritionAiService.analyzeMealPhoto(bitmap, hint)
            _isLoadingExternal.value = false
        }
    }

    fun clearPhotoEstimate() { _photoEstimate.value = null }

    fun updateProfileGoals(updated: UserProfileEntity) {
        viewModelScope.launch {
            dao.upsertProfile(updated)
            _statusBanner.value = "Ziele gespeichert"
        }
    }
}
