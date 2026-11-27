package com.apexfit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        SupplementCheckEntity::class,
        CardioLogEntity::class,
        DayExceptionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ApexDatabase : RoomDatabase() {
    abstract fun dao(): ApexDao

    companion object {
        @Volatile
        private var INSTANCE: ApexDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_logs ADD COLUMN mealCategory TEXT NOT NULL DEFAULT 'SNACK'")
                db.execSQL("ALTER TABLE saved_foods ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE exercise_catalog ADD COLUMN instructions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exercise_catalog ADD COLUMN visualType TEXT NOT NULL DEFAULT 'PRESS'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cardio_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date TEXT NOT NULL,
                        activityType TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        distanceKm REAL NOT NULL,
                        caloriesBurned INTEGER NOT NULL,
                        avgHeartRate INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS day_exceptions (
                        date TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ApexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexDatabase::class.java,
                    "apex_fit_v2_db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
