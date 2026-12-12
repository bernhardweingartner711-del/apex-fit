package com.apexfit.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ApexDao {
    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // Exercise Catalog
    @Query("SELECT * FROM exercise_catalog ORDER BY muscleGroup ASC, name ASC")
    fun observeExerciseCatalog(): Flow<List<ExerciseCatalogEntity>>

    @Query("SELECT * FROM exercise_catalog")
    suspend fun getCatalogOnce(): List<ExerciseCatalogEntity>

    @Query("SELECT COUNT(*) FROM exercise_catalog")
    suspend fun countCatalog(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(list: List<ExerciseCatalogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(ex: ExerciseCatalogEntity)

    @Update
    suspend fun updateExercise(ex: ExerciseCatalogEntity)

    // Workout Templates
    @Query("SELECT * FROM workout_templates ORDER BY splitType ASC, dayCode ASC, orderIndex ASC")
    fun observeTemplates(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT COUNT(*) FROM workout_templates")
    suspend fun countTemplates(): Int

    @Insert
    suspend fun insertTemplates(templates: List<WorkoutTemplateEntity>)

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplateEntity)

    @Update
    suspend fun updateTemplate(template: WorkoutTemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplateEntity)

    // Workout Sets
    @Query("SELECT * FROM workout_sets ORDER BY timestampMillis DESC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Insert
    suspend fun insertWorkoutSet(set: WorkoutSetEntity)

    @Update
    suspend fun updateWorkoutSet(set: WorkoutSetEntity)

    @Delete
    suspend fun deleteWorkoutSet(set: WorkoutSetEntity)

    @Query("SELECT * FROM workout_sets WHERE sessionId != :id")
    suspend fun historicalSets(id: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun currentProfile(): UserProfileEntity?

    @Query("SELECT * FROM workout_templates")
    suspend fun currentTemplates(): List<WorkoutTemplateEntity>

    @Query("SELECT * FROM sessions WHERE ended=0 LIMIT 1")
    fun observeActive(): Flow<Session?>

    @Query("SELECT * FROM sessions WHERE ended=0 LIMIT 1")
    suspend fun activeNow(): Session?

    @Query("SELECT * FROM workout_sets WHERE sessionId=:id")
    suspend fun sessionSets(id: String): List<WorkoutSetEntity>

    @Insert
    suspend fun start(session: Session)

    @Update
    suspend fun save(session: Session)

    @Delete
    suspend fun drop(session: Session)

    @Update
    suspend fun updateTemplates(rows: List<WorkoutTemplateEntity>)

    @Update
    suspend fun updateWeight(log: WeightLogEntity)

    // Food Logs
    @Query("SELECT * FROM food_logs WHERE date = :date ORDER BY id DESC")
    fun observeFoodLogsByDate(date: String): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_logs WHERE date = :date")
    suspend fun getFoodLogsByDateOnce(date: String): List<FoodLogEntity>

    @Query("SELECT * FROM food_logs WHERE date >= date('now','localtime','-365 days') ORDER BY date DESC, id DESC")
    fun observeRecentFoodLogs(): Flow<List<FoodLogEntity>>

    @Insert
    suspend fun insertFoodLog(log: FoodLogEntity)

    @Insert
    suspend fun insertFoodLogs(logs: List<FoodLogEntity>)

    @Delete
    suspend fun deleteFoodLog(log: FoodLogEntity)

    // Saved Foods (Pinned first!)
    @Query("SELECT * FROM saved_foods ORDER BY isPinned DESC, name ASC")
    fun observeSavedFoods(): Flow<List<SavedFoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedFood(food: SavedFoodEntity)

    @Update
    suspend fun updateSavedFood(food: SavedFoodEntity)

    @Delete
    suspend fun deleteSavedFood(food: SavedFoodEntity)

    // Combo Meals
    @Query("SELECT * FROM combo_meals ORDER BY name ASC")
    fun observeComboMeals(): Flow<List<ComboMealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComboMeal(meal: ComboMealEntity)

    @Delete
    suspend fun deleteComboMeal(meal: ComboMealEntity)

    // Recipes
    @Query("SELECT * FROM recipes ORDER BY id ASC")
    fun observeRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes")
    suspend fun getRecipesOnce(): List<RecipeEntity>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun countRecipes(): Int

    @Insert
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Insert
    suspend fun insertRecipe(recipe: RecipeEntity)

    @Delete
    suspend fun deleteRecipe(recipe: RecipeEntity)

    // Shopping List
    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, id DESC")
    fun observeShoppingList(): Flow<List<ShoppingItemEntity>>

    @Insert
    suspend fun insertShoppingItems(items: List<ShoppingItemEntity>)

    @Update
    suspend fun updateShoppingItem(item: ShoppingItemEntity)

    @Delete
    suspend fun deleteShoppingItem(item: ShoppingItemEntity)

    @Query("DELETE FROM shopping_items WHERE isChecked = 1")
    suspend fun clearCheckedShoppingItems()

    // Water
    @Query("SELECT * FROM water_logs WHERE date = :date ORDER BY timestampMillis DESC")
    fun observeWaterByDate(date: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE date = :date")
    suspend fun getWaterByDateOnce(date: String): List<WaterLogEntity>

    @Insert
    suspend fun insertWater(log: WaterLogEntity)

    @Delete
    suspend fun deleteWater(log: WaterLogEntity)

    // Caffeine
    @Query("SELECT * FROM caffeine_logs WHERE date = :date ORDER BY timestampMillis DESC")
    fun observeCaffeineByDate(date: String): Flow<List<CaffeineLogEntity>>

    @Insert
    suspend fun insertCaffeine(log: CaffeineLogEntity)

    @Delete
    suspend fun deleteCaffeine(log: CaffeineLogEntity)

    // Weight Logs
    @Query("SELECT * FROM weight_logs ORDER BY date DESC, timestampMillis DESC")
    fun observeWeightLogs(): Flow<List<WeightLogEntity>>

    @Insert
    suspend fun insertWeightLog(log: WeightLogEntity)

    @Delete
    suspend fun deleteWeightLog(log: WeightLogEntity)

    // Supplements
    @Query("SELECT * FROM supplement_items ORDER BY id ASC")
    fun observeSupplements(): Flow<List<SupplementItemEntity>>

    @Query("SELECT COUNT(*) FROM supplement_items")
    suspend fun countSupplements(): Int

    @Insert
    suspend fun insertSupplements(items: List<SupplementItemEntity>)

    @Insert
    suspend fun insertSupplement(item: SupplementItemEntity)

    @Delete
    suspend fun deleteSupplement(item: SupplementItemEntity)

    @Query("SELECT * FROM supplement_checks WHERE date = :date")
    fun observeSupplementChecksByDate(date: String): Flow<List<SupplementCheckEntity>>

    @Insert
    suspend fun insertSupplementCheck(check: SupplementCheckEntity)

    @Query("DELETE FROM supplement_checks WHERE date = :date AND supplementId = :supplementId")
    suspend fun removeSupplementCheck(date: String, supplementId: Long)

    // Cardio Logs
    @Query("SELECT * FROM cardio_logs ORDER BY date DESC, timestampMillis DESC")
    fun observeCardioLogs(): Flow<List<CardioLogEntity>>

    @Insert
    suspend fun insertCardioLog(log: CardioLogEntity)

    @Delete
    suspend fun deleteCardioLog(log: CardioLogEntity)

    // Day Exceptions (Sick / Vacation / Shield)
    @Query("SELECT * FROM day_exceptions ORDER BY date DESC")
    fun observeDayExceptions(): Flow<List<DayExceptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayException(ex: DayExceptionEntity)

    @Query("DELETE FROM day_exceptions WHERE date = :date")
    suspend fun deleteDayExceptionByDate(date: String)
}
