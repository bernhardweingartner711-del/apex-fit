package com.apexfit.app.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HealthSummary(
    val isAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val todaySteps: Long = 0L,
    val activeCaloriesKcal: Int = 0,
    val latestWeightKg: Float? = null,
    val bodyFatPercent: Float? = null,
    val leanBodyMassKg: Float? = null,
    val boneMassKg: Float? = null,
    val basalMetabolicRateKcal: Int? = null,
    val fitdaysLastSyncDate: String? = null,
    val statusMessage: String = "Nicht verbunden"
)

class HealthConnectManager(private val context: Context) {

    val requiredPermissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(LeanBodyMassRecord::class),
        HealthPermission.getReadPermission(BoneMassRecord::class),
        HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    )

    fun isSdkAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (isSdkAvailable()) HealthConnectClient.getOrCreate(context) else null
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(requiredPermissions)
    }

    suspend fun readTodaySummary(): HealthSummary {
        val client = getClientOrNull()
            ?: return HealthSummary(isAvailable = false, statusMessage = "Health Connect auf diesem Gerät nicht verfügbar")

        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(requiredPermissions)) {
            return HealthSummary(
                isAvailable = true,
                hasPermissions = false,
                statusMessage = "Berechtigungen fehlen – tippe auf Verbinden"
            )
        }

        return try {
            val zone = ZoneId.systemDefault()
            val startOfDay = LocalDate.now().atStartOfDay(zone).toInstant()
            val now = Instant.now()
            val lookback30d = now.minusSeconds(30L * 24 * 3600)

            val agg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        WeightRecord.WEIGHT_AVG
                    ),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )

            val steps = agg[StepsRecord.COUNT_TOTAL] ?: 0L
            val activeKcal = agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.toInt() ?: 0
            val todayAvgWeight = agg[WeightRecord.WEIGHT_AVG]?.inKilograms?.toFloat()

            val latestBodyFat: Float? = runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BodyFatRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback30d, now),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                resp.records.firstOrNull()?.percentage?.value?.toFloat()
            }.getOrNull()

            val latestLeanMass: Float? = runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = LeanBodyMassRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback30d, now),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                resp.records.firstOrNull()?.mass?.inKilograms?.toFloat()
            }.getOrNull()

            val latestBoneMass: Float? = runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BoneMassRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback30d, now),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                resp.records.firstOrNull()?.mass?.inKilograms?.toFloat()
            }.getOrNull()

            val latestBmrKcal: Int? = runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BasalMetabolicRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback30d, now),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                resp.records.firstOrNull()?.basalMetabolicRate?.inKilocaloriesPerDay?.toInt()
            }.getOrNull()

            val latestWeightRecord: WeightRecord? = runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback30d, now),
                        ascendingOrder = false,
                        pageSize = 1
                    )
                )
                resp.records.firstOrNull()
            }.getOrNull()

            val resolvedWeight = todayAvgWeight ?: latestWeightRecord?.weight?.inKilograms?.toFloat()
            val lastSyncDateStr = latestWeightRecord?.time?.atZone(zone)?.toLocalDate()?.toString()

            HealthSummary(
                isAvailable = true,
                hasPermissions = true,
                todaySteps = steps,
                activeCaloriesKcal = activeKcal,
                latestWeightKg = resolvedWeight,
                bodyFatPercent = latestBodyFat,
                leanBodyMassKg = latestLeanMass,
                boneMassKg = latestBoneMass,
                basalMetabolicRateKcal = latestBmrKcal,
                fitdaysLastSyncDate = lastSyncDateStr,
                statusMessage = "Fitdays & Health Connect synchronisiert"
            )
        } catch (e: Exception) {
            HealthSummary(
                isAvailable = true,
                hasPermissions = true,
                statusMessage = "Sync-Fehler: ${e.localizedMessage}"
            )
        }
    }

    suspend fun writeWeightKg(weightKg: Float) {
        val client = getClientOrNull() ?: return
        if (!hasAllPermissions()) return
        runCatching {
            client.insertRecords(
                listOf(
                    WeightRecord(
                        time = Instant.now(),
                        zoneOffset = null,
                        weight = Mass.kilograms(weightKg.toDouble())
                    )
                )
            )
        }
    }

    suspend fun writeHydrationMl(amountMl: Int) {
        val client = getClientOrNull() ?: return
        if (!hasAllPermissions()) return
        val now = Instant.now()
        runCatching {
            client.insertRecords(
                listOf(
                    HydrationRecord(
                        startTime = now.minusSeconds(60),
                        startZoneOffset = null,
                        endTime = now,
                        endZoneOffset = null,
                        volume = Volume.milliliters(amountMl.toDouble())
                    )
                )
            )
        }
    }

    suspend fun writeNutrition(name: String, calories: Int, protein: Float, carbs: Float, fat: Float) {
        val client = getClientOrNull() ?: return
        if (!hasAllPermissions()) return
        val now = Instant.now()
        runCatching {
            client.insertRecords(
                listOf(
                    NutritionRecord(
                        startTime = now.minusSeconds(60),
                        startZoneOffset = null,
                        endTime = now,
                        endZoneOffset = null,
                        name = name,
                        energy = Energy.kilocalories(calories.toDouble()),
                        protein = Mass.grams(protein.toDouble()),
                        totalCarbohydrate = Mass.grams(carbs.toDouble()),
                        totalFat = Mass.grams(fat.toDouble())
                    )
                )
            )
        }
    }

    suspend fun writeWorkoutSession(title: String, durationMinutes: Long = 55L, isCardio: Boolean = false) {
        val client = getClientOrNull() ?: return
        if (!hasAllPermissions()) return
        val end = Instant.now()
        val start = end.minusSeconds(durationMinutes.coerceAtLeast(1L) * 60)
        runCatching {
            client.insertRecords(
                listOf(
                    ExerciseSessionRecord(
                        startTime = start,
                        startZoneOffset = null,
                        endTime = end,
                        endZoneOffset = null,
                        exerciseType = if (isCardio) {
                            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
                        } else {
                            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING
                        },
                        title = title
                    )
                )
            )
        }
    }
}
