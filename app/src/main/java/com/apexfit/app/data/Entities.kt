package com.apexfit.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val weightKg: Float = 80f,
    val heightCm: Int = 180,
    val age: Int = 19,
    val isMale: Boolean = true,
    val activityMultiplier: Float = 1.50f,
    val goalPhase: String = "ADAPTIVE", // LEAN_BULK, CUT, MAINTAIN, ADAPTIVE
    val targetCalories: Int = 2650,
    val targetProtein: Int = 180,
    val targetCarbs: Int = 305,
    val targetFat: Int = 75,
    val waterGoalMl: Int = 3500,
    val caffeineLimitMg: Int = 400,
    val bedtimeHour: Int = 23,
    val bedtimeMinute: Int = 0,
    val adaptiveOffset: Int = 0,
    val workoutBonus: Int = 0,
    val activeSplit: String = "UL_GK" // UL_GK, PPL, PP_GK, GK_3X
)

@Entity(tableName = "exercise_catalog")
data class ExerciseCatalogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val equipment: String = "Maschine",
    val defaultUnit: String = "kg",
    val defaultWeightStep: Float = 2.5f,
    val setupNote: String = "",
    val isCustom: Boolean = false,
    val instructions: String = "",
    val visualType: String = "PRESS" // PRESS, PULL_VERT, ROW, SQUAT, HINGE, CURL, TRICEPS, LATERAL, CALF, HIP
)

@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val splitType: String,
    val dayCode: String,
    val dayTitle: String,
    val exerciseName: String,
    val muscleGroup: String,
    val targetSets: Int = 2,
    val repMin: Int = 6,
    val repMax: Int = 9,
    val unit: String = "kg",
    val weightStep: Float = 2.5f,
    val setupNote: String = "",
    val orderIndex: Int = 0,
    val restSeconds: Int = 60,
    val partnerId: Long = 0
)

@Entity(tableName = "workout_sets")
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val splitType: String,
    val dayCode: String,
    val exerciseName: String,
    val setNumber: Int,
    val weight: Float,
    val unit: String = "kg",
    val reps: Int,
    val rir: Int,
    val sessionId: String = "",
    val templateId: Long = 0,
    val muscle: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey val id: String,
    val started: Long,
    val ended: Long = 0,
    val title: String,
    val plan: String,
    val cursor: Int = 0,
    val restUntil: Long = 0
)

@Entity(tableName = "food_logs")
data class FoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val name: String,
    val grams: Float,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val source: String = "MANUAL",
    val mealCategory: String = "SNACK" // BREAKFAST, LUNCH, DINNER, SNACK, PRE_WORKOUT
)

@Entity(tableName = "saved_foods")
data class SavedFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val kcalPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val defaultPortionGrams: Float = 100f,
    val isPinned: Boolean = false
)

@Entity(tableName = "combo_meals")
data class ComboMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ingredientsSummary: String,
    val totalGrams: Float,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float
)

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val prepMinutes: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val ingredientsText: String,
    val stepsText: String,
    val isCustom: Boolean = false
) {
    val proteinPer100Kcal: Float
        get() = if (calories > 0) (protein / calories) * 100f else 0f

    fun ingredientsList(): List<String> =
        ingredientsText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }

    fun stepsList(): List<String> =
        stepsText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredient: String,
    val sourceRecipe: String,
    val isChecked: Boolean = false
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val amountMl: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "caffeine_logs")
data class CaffeineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val label: String,
    val amountMg: Int,
    val hourOfDay: Int,
    val minuteOfDay: Int = 0,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val weightKg: Float,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplement_items")
data class SupplementItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dosage: String
)

@Entity(tableName = "supplement_checks")
data class SupplementCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val supplementId: Long
)

@Entity(tableName = "cardio_logs")
data class CardioLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val activityType: String,
    val durationMinutes: Int,
    val distanceKm: Float = 0f,
    val caloriesBurned: Int = 0,
    val avgHeartRate: Int = 0,
    val notes: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "day_exceptions")
data class DayExceptionEntity(
    @PrimaryKey val date: String,
    val type: String, // SICK, VACATION, REST_EXCUSED
    val note: String = ""
)
