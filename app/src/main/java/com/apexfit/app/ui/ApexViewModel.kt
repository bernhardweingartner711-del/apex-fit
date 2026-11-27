package com.apexfit.app.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apexfit.app.data.*
import com.apexfit.app.health.HealthConnectManager
import com.apexfit.app.health.HealthSummary
import com.apexfit.app.network.NutritionAiService
import com.apexfit.app.network.PhotoMealEstimate
import com.apexfit.app.network.ScannedProductResult
import com.apexfit.app.timer.RestTimerNotifier
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class RestTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 120,
    val exerciseName: String = ""
)

class ApexViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = ApexDatabase.getInstance(application).dao()
    val healthManager = HealthConnectManager(application)
    private val timerNotifier = RestTimerNotifier(application)

    private val todayStr: String get() = LocalDate.now().toString()
    private val yesterdayStr: String get() = LocalDate.now().minusDays(1).toString()

    val profile: StateFlow<UserProfileEntity> = dao.observeProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileEntity())

    val exerciseCatalog: StateFlow<List<ExerciseCatalogEntity>> = dao.observeExerciseCatalog()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutTemplates: StateFlow<List<WorkoutTemplateEntity>> = dao.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkoutSets: StateFlow<List<WorkoutSetEntity>> = dao.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayFoodLogs: StateFlow<List<FoodLogEntity>> = dao.observeFoodLogsByDate(todayStr)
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

    private val _healthSummary = MutableStateFlow(HealthSummary())
    val healthSummary: StateFlow<HealthSummary> = _healthSummary.asStateFlow()

    private val _scannedProduct = MutableStateFlow<ScannedProductResult?>(null)
    val scannedProduct: StateFlow<ScannedProductResult?> = _scannedProduct.asStateFlow()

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
            seedIfNeeded()
            refreshHealthConnect()
        }
    }

    private suspend fun seedIfNeeded() {
        if (dao.countCatalog() == 0) {
            dao.upsertProfile(UserProfileEntity())
            dao.insertExercises(SeedData.defaultExerciseCatalog())
        }
        if (dao.countTemplates() == 0) {
            dao.insertTemplates(SeedData.defaultWorkoutTemplates())
        }
        if (dao.countRecipes() == 0) {
            dao.insertRecipes(SeedData.defaultRecipes())
            SeedData.defaultSavedFoods().forEach { dao.insertSavedFood(it) }
            SeedData.defaultComboMeals().forEach { dao.insertComboMeal(it) }
        }
        if (dao.countSupplements() == 0) {
            dao.insertSupplements(SeedData.defaultSupplements())
        }
    }

    fun clearBanner() { _statusBanner.value = null }

    // --- Health Connect ---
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

    // --- Rest Timer with Lockscreen Notification ---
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

    // --- Splits, Exercises, Units, Notes, Alternatives ---
    fun setActiveSplit(splitType: String) {
        viewModelScope.launch {
            dao.upsertProfile(profile.value.copy(activeSplit = splitType))
        }
    }

    fun toggleExerciseUnit(template: WorkoutTemplateEntity) {
        val nextUnit = if (template.unit == "kg") "lbs" else "kg"
        val nextStep = if (nextUnit == "lbs") 5.0f else 2.5f
        viewModelScope.launch {
            dao.updateTemplate(template.copy(unit = nextUnit, weightStep = nextStep))
        }
    }

    fun updateExerciseSetupNote(template: WorkoutTemplateEntity, note: String) {
        viewModelScope.launch {
            dao.updateTemplate(template.copy(setupNote = note.trim()))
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
                isCustom = true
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

    // --- Water & Caffeine ---
    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            dao.insertWater(WaterLogEntity(date = todayStr, amountMl = amountMl))
            healthManager.writeHydrationMl(amountMl)
        }
    }

    fun addCaffeine(label: String, amountMg: Int, isBeforeNoon: Boolean, customHour: Int? = null) {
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
                    date = todayStr,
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

    // --- Supplements ---
    fun toggleSupplementCheck(supplementId: Long, currentlyChecked: Boolean) {
        viewModelScope.launch {
            if (currentlyChecked) {
                dao.removeSupplementCheck(todayStr, supplementId)
            } else {
                dao.insertSupplementCheck(SupplementCheckEntity(date = todayStr, supplementId = supplementId))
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

    // --- Weight & Adaptive Check-in ---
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

    // --- Nutrition, Copy Yesterday, Combo Meals, Saved Foods ---
    fun logFood(
        name: String,
        grams: Float,
        calories: Int,
        protein: Float,
        carbs: Float,
        fat: Float,
        source: String,
        alsoSaveToLibrary: Boolean = false
    ) {
        viewModelScope.launch {
            dao.insertFoodLog(
                FoodLogEntity(
                    date = todayStr,
                    name = name,
                    grams = grams,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    source = source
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
                        defaultPortionGrams = grams
                    )
                )
            }
            healthManager.writeNutrition(name, calories, protein, carbs, fat)
        }
    }

    fun copyYesterdayFoodLogs() {
        viewModelScope.launch {
            val yLogs = dao.getFoodLogsByDateOnce(yesterdayStr)
            if (yLogs.isEmpty()) {
                _statusBanner.value = "Für gestern sind keine Mahlzeiten gespeichert."
            } else {
                val copies = yLogs.map { it.copy(id = 0, date = todayStr, source = "COPY") }
                dao.insertFoodLogs(copies)
                _statusBanner.value = "${copies.size} Einträge von gestern kopiert!"
            }
        }
    }

    fun saveTodayAsComboMeal(comboName: String) {
        val logs = todayFoodLogs.value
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

    fun createComboMeal(meal: ComboMealEntity) {
        viewModelScope.launch { dao.insertComboMeal(meal) }
    }

    fun deleteComboMeal(meal: ComboMealEntity) {
        viewModelScope.launch { dao.deleteComboMeal(meal) }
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

    // --- Recipes & Shopping List ---
    fun addCustomRecipe(recipe: RecipeEntity) {
        viewModelScope.launch {
            dao.insertRecipe(recipe)
            _statusBanner.value = "Rezept '${recipe.title}' angelegt"
        }
    }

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

    // --- Barcode & AI Photo ---
    fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _isLoadingExternal.value = true
            _scannedProduct.value = NutritionAiService.fetchProductByBarcode(barcode)
            _isLoadingExternal.value = false
        }
    }

    fun clearScannedProduct() { _scannedProduct.value = null }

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
