package com.apexfit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ExerciseCatalogEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutSetEntity::class,
        FoodLogEntity::class,
        SavedFoodEntity::class,
        ComboMealEntity::class,
        RecipeEntity::class,
        ShoppingItemEntity::class,
        WaterLogEntity::class,
        CaffeineLogEntity::class,
        WeightLogEntity::class,
        SupplementItemEntity::class,
        SupplementCheckEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ApexDatabase : RoomDatabase() {
    abstract fun dao(): ApexDao

    companion object {
        @Volatile
        private var INSTANCE: ApexDatabase? = null

        fun getInstance(context: Context): ApexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexDatabase::class.java,
                    "apex_fit_v2_db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
