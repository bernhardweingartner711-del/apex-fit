package com.apexfit.app.health

import android.content.Context
import android.content.Intent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class HistoricalWeightSample(
    val dateStr: String,
    val weightKg: Float,
    val timestampMillis: Long,
    val sourcePackage: String
)

data class HealthSummary(
    val isAvailable: Boolean = false,
    val hasPermissions: Boolean = false,
    val grantedCount: Int = 0,
    val totalPermissionCount: Int = 0,
    val todaySteps: Int = 0,
    val activeCaloriesKcal: Int = 0,
    val totalCaloriesKcal: Int = 0,
    val distanceKm: Float = 0f,
    val latestWeightKg: Float? = null,
    val bodyFatPercent: Float? = null,
    val leanBodyMassKg: Float? = null,
    val boneMassKg: Float? = null,
    val bodyWaterMassKg: Float? = null,
    val basalMetabolicRateKcal: Float? = null,
    val heightCm: Int? = null,
    val bmi: Float? = null,
    val latestHeartRateBpm: Int? = null,
    val lastSleepHours: Float? = null,
    val lastBodyMeasurementLabel: String? = null,
    val lastSyncedAtLabel: String? = null,
    val recentExternalWeights: List<HistoricalWeightSample> = emptyList(),
    val statusMessage: String = "Health Connect wird geprüft..."
)

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class),
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(LeanBodyMassRecord::class),
        HealthPermission.getReadPermission(BoneMassRecord::class),
        HealthPermission.getReadPermission(BodyWaterMassRecord::class),
        HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
        HealthPermission.getReadPermission(HeightRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    )

    private fun clientOrNull(): HealthConnectClient? {
        return runCatching {
            if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else null
        }.getOrNull()
    }

    fun openHealthConnectSettings() {
        val launched = runCatching {
            val intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

        if (!launched) {
            runCatching {
                val fallback = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.healthdata")?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (fallback != null) context.startActivity(fallback)
            }
        }
    }

    private fun friendlySourceName(pkg: String): String {
        val low = pkg.lowercase()
        return when {
            low.contains("fitdays") || low.contains("qingniu") || low.contains("yolanda") -> "Fitdays"
            low.contains("shealth") || low.contains("samsung") -> "Samsung Health"
            low.contains("fitbit") -> "Fitbit"
            low.contains("garmin") -> "Garmin"
            low.contains("withings") -> "Withings"
            low.contains("renpho") -> "Renpho"
            low.contains("xiaomi") || low.contains("zepp") -> "Zepp / Mi"
            low.contains("google.android.apps.fitness") -> "Google Fit"
            low == context.packageName.lowercase() -> "APEX FIT"
            pkg.isNotBlank() -> pkg.substringAfterLast(".").replaceFirstChar { it.uppercase() }
            else -> "Health Connect"
        }
    }

    private fun formatInstantLabel(instant: Instant, sourcePkg: String): String {
        val zone = ZoneId.systemDefault()
        val zdt = instant.atZone(zone)
        val today = LocalDate.now(zone)
        val dateStr = when (zdt.toLocalDate()) {
            today -> "Heute"
            today.minusDays(1) -> "Gestern"
            else -> zdt.format(DateTimeFormatter.ofPattern("dd.MM."))
        }
        val timeStr = zdt.format(DateTimeFormatter.ofPattern("HH:mm"))
        return "${friendlySourceName(sourcePkg)} · $dateStr, $timeStr"
    }

    suspend fun readTodaySummary(): HealthSummary {
        val client = clientOrNull() ?: return HealthSummary(
            isAvailable = false,
            hasPermissions = false,
            totalPermissionCount = requiredPermissions.size,
            statusMessage = "Health Connect ist auf diesem Gerät nicht verfügbar."
        )

        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        val hasAnyRead = granted.any { it in requiredPermissions }
        if (!hasAnyRead) {
            return HealthSummary(
                isAvailable = true,
                hasPermissions = false,
                grantedCount = 0,
                totalPermissionCount = requiredPermissions.size,
                statusMessage = "Tippe auf Verbinden, um Fitdays & Health Connect freizugeben."
            )
        }

        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        // +2 Std. Puffer gegen leichte Uhrzeit-Abweichungen zwischen Waage/App und Systemuhr
        val queryEnd = now.plus(2, ChronoUnit.HOURS)
        val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val lookback90d = now.minus(90, ChronoUnit.DAYS)
        val lookback30d = now.minus(30, ChronoUnit.DAYS)
        val lookback36h = now.minus(36, ChronoUnit.HOURS)
        val ownPkg = context.packageName

        // 1. Schritte heute
        val stepsToday: Int = if (HealthPermission.getReadPermission(StepsRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfToday, queryEnd)
                    )
                )
                (agg[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
            }.getOrDefault(0)
        } else 0

        // 2. Aktive Kalorien heute
        val activeKcalToday: Int = if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfToday, queryEnd)
                    )
                )
                (agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).roundToInt()
            }.getOrDefault(0)
        } else 0

        // 3. Gesamtkalorien heute
        val totalKcalToday: Int = if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfToday, queryEnd)
                    )
                )
                (agg[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories ?: 0.0).roundToInt()
            }.getOrDefault(0)
        } else 0

        // 4. Distanz heute (km)
        val distanceKmToday: Float = if (HealthPermission.getReadPermission(DistanceRecord::class) in granted) {
            runCatching {
                val agg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(DistanceRecord.DISTANCE_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(startOfToday, queryEnd)
                    )
                )
                ((agg[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0) / 1000.0).toFloat()
            }.getOrDefault(0f)
        } else 0f

        // Neuesten Record anhand des Zeitstempels wählen (nicht den ersten aufsteigenden!)
        fun <T : Record> pickLatestExternal(records: List<T>, timeSelector: (T) -> Instant): T? {
            val external = records.filter { it.metadata.dataOrigin.packageName != ownPkg }
            val pool = if (external.isNotEmpty()) external else records
            return pool.maxByOrNull(timeSelector)
        }

        var latestBodyTime: Instant? = null
        var latestBodyPkg = ""
        fun trackBodySource(t: Instant, pkg: String) {
            if (latestBodyTime == null || t.isAfter(latestBodyTime)) {
                latestBodyTime = t
                latestBodyPkg = pkg
            }
        }

        // 5. Gewicht (Fitdays / Waage der letzten 90 Tage)
        var latestWeightKg: Float? = null
        val externalWeightSamples = mutableListOf<HistoricalWeightSample>()
        if (HealthPermission.getReadPermission(WeightRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = WeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 100
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    latestWeightKg = latestRec.weight.inKilograms.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
                resp.records
                    .filter { it.metadata.dataOrigin.packageName != ownPkg && it.time.isAfter(lookback30d) }
                    .sortedByDescending { it.time }
                    .forEach { rec ->
                        val dStr = rec.time.atZone(zone).toLocalDate().toString()
                        if (externalWeightSamples.none { it.dateStr == dStr }) {
                            externalWeightSamples.add(
                                HistoricalWeightSample(
                                    dateStr = dStr,
                                    weightKg = rec.weight.inKilograms.toFloat(),
                                    timestampMillis = rec.time.toEpochMilli(),
                                    sourcePackage = rec.metadata.dataOrigin.packageName
                                )
                            )
                        }
                    }
            }
        }

        // 6. Körperfettanteil (%)
        var bodyFatPercent: Float? = null
        if (HealthPermission.getReadPermission(BodyFatRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BodyFatRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    bodyFatPercent = latestRec.percentage.value.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
            }
        }

        // 7. Magermasse / Muskelmasse (kg)
        var leanBodyMassKg: Float? = null
        if (HealthPermission.getReadPermission(LeanBodyMassRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = LeanBodyMassRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    leanBodyMassKg = latestRec.mass.inKilograms.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
            }
        }

        val wVal = latestWeightKg
        if (wVal != null && wVal > 30f) {
            if (bodyFatPercent != null && leanBodyMassKg == null) {
                leanBodyMassKg = wVal * (1f - (bodyFatPercent / 100f))
            } else if (leanBodyMassKg != null && bodyFatPercent == null && leanBodyMassKg < wVal) {
                bodyFatPercent = ((1f - (leanBodyMassKg / wVal)) * 100f).coerceIn(3f, 60f)
            }
        }

        // 8. Knochenmasse (kg)
        var boneMassKg: Float? = null
        if (HealthPermission.getReadPermission(BoneMassRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BoneMassRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    boneMassKg = latestRec.mass.inKilograms.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
            }
        }

        // 9. Körperwasser (kg)
        var bodyWaterKg: Float? = null
        if (HealthPermission.getReadPermission(BodyWaterMassRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BodyWaterMassRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    bodyWaterKg = latestRec.mass.inKilograms.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
            }
        }

        // 10. Grundumsatz (kcal/Tag)
        var bmrKcal: Float? = null
        if (HealthPermission.getReadPermission(BasalMetabolicRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = BasalMetabolicRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d, queryEnd),
                        ascendingOrder = false,
                        pageSize = 50
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    bmrKcal = latestRec.basalMetabolicRate.inKilocaloriesPerDay.toFloat()
                    trackBodySource(latestRec.time, latestRec.metadata.dataOrigin.packageName)
                }
            }
        }

        // 11. Körpergröße (cm) & BMI
        var heightCm: Int? = null
        if (HealthPermission.getReadPermission(HeightRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeightRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback90d.minus(365, ChronoUnit.DAYS), queryEnd),
                        ascendingOrder = false,
                        pageSize = 20
                    )
                )
                val latestRec = pickLatestExternal(resp.records) { it.time }
                if (latestRec != null) {
                    val cm = (latestRec.height.inMeters * 100.0).roundToInt()
                    if (cm in 100..240) heightCm = cm
                }
            }
        }
        val bmiVal: Float? = if (wVal != null && wVal > 30f && heightCm != null && heightCm > 100) {
            val hMeters = heightCm / 100f
            wVal / (hMeters * hMeters)
        } else null

        // 12. Letzter Puls (bpm)
        var latestHr: Int? = null
        if (HealthPermission.getReadPermission(HeartRateRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = HeartRateRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback36h, queryEnd),
                        ascendingOrder = false,
                        pageSize = 20
                    )
                )
                val latestSample = resp.records
                    .flatMap { it.samples }
                    .maxByOrNull { it.time }
                if (latestSample != null) {
                    latestHr = latestSample.beatsPerMinute.toInt()
                }
            }
        }

        // 13. Schlafdauer letzte Nacht (Std.)
        var sleepHours: Float? = null
        if (HealthPermission.getReadPermission(SleepSessionRecord::class) in granted) {
            runCatching {
                val resp = client.readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(lookback36h, queryEnd),
                        ascendingOrder = false,
                        pageSize = 10
                    )
                )
                val totalMinutes = resp.records.sumOf { session ->
                    Duration.between(session.startTime, session.endTime).toMinutes().coerceAtLeast(0L)
                }
                if (totalMinutes > 0L) {
                    sleepHours = totalMinutes / 60f
                }
            }
        }

        val nowFormatted = now.atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))
        val measurementLabel = latestBodyTime?.let { formatInstantLabel(it, latestBodyPkg) }
        val statusText = when {
            measurementLabel != null -> "Letzte Messung: $measurementLabel"
            granted.size < requiredPermissions.size -> "Verbunden (${granted.size}/${requiredPermissions.size} Rechte aktiv)"
            else -> "Health Connect verbunden · Sync $nowFormatted Uhr"
        }

        return HealthSummary(
            isAvailable = true,
            hasPermissions = true,
            grantedCount = granted.size,
            totalPermissionCount = requiredPermissions.size,
            todaySteps = stepsToday,
            activeCaloriesKcal = activeKcalToday,
            totalCaloriesKcal = totalKcalToday,
            distanceKm = distanceKmToday,
            latestWeightKg = latestWeightKg,
            bodyFatPercent = bodyFatPercent,
            leanBodyMassKg = leanBodyMassKg,
            boneMassKg = boneMassKg,
            bodyWaterMassKg = bodyWaterKg,
            basalMetabolicRateKcal = bmrKcal,
            heightCm = heightCm,
            bmi = bmiVal,
            latestHeartRateBpm = latestHr,
            lastSleepHours = sleepHours,
            lastBodyMeasurementLabel = measurementLabel,
            lastSyncedAtLabel = "Sync $nowFormatted Uhr",
            recentExternalWeights = externalWeightSamples,
            statusMessage = statusText
        )
    }

    suspend fun writeWeightKg(weightKg: Float) {
        val client = clientOrNull() ?: return
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        if (HealthPermission.getWritePermission(WeightRecord::class) !in granted) return
        runCatching {
            val now = Instant.now()
            client.insertRecords(
                listOf(
                    WeightRecord(
                        weight = Mass.kilograms(weightKg.toDouble()),
                        time = now,
                        zoneOffset = ZoneId.systemDefault().rules.getOffset(now)
                    )
                )
            )
        }
    }

    suspend fun writeHydrationMl(amountMl: Int) {
        val client = clientOrNull() ?: return
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        if (HealthPermission.getWritePermission(HydrationRecord::class) !in granted) return
        runCatching {
            val now = Instant.now()
            val offset = ZoneId.systemDefault().rules.getOffset(now)
            client.insertRecords(
                listOf(
                    HydrationRecord(
                        volume = Volume.milliliters(amountMl.toDouble()),
                        startTime = now.minusSeconds(60),
                        startZoneOffset = offset,
                        endTime = now,
                        endZoneOffset = offset
                    )
                )
            )
        }
    }

    suspend fun writeNutrition(name: String, calories: Int, proteinG: Float, carbsG: Float, fatG: Float) {
        val client = clientOrNull() ?: return
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        if (HealthPermission.getWritePermission(NutritionRecord::class) !in granted) return
        runCatching {
            val now = Instant.now()
            val offset = ZoneId.systemDefault().rules.getOffset(now)
            client.insertRecords(
                listOf(
                    NutritionRecord(
                        name = name,
                        energy = Energy.kilocalories(calories.toDouble()),
                        protein = Mass.grams(proteinG.toDouble()),
                        totalCarbohydrate = Mass.grams(carbsG.toDouble()),
                        totalFat = Mass.grams(fatG.toDouble()),
                        startTime = now.minusSeconds(300),
                        startZoneOffset = offset,
                        endTime = now,
                        endZoneOffset = offset
                    )
                )
            )
        }
    }

    suspend fun writeWorkoutSession(title: String, start: Long, end: Long, activity: String? = null): Boolean {
        val client = clientOrNull() ?: return false
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        if (HealthPermission.getWritePermission(ExerciseSessionRecord::class) !in granted || end <= start) return false
        return runCatching {
            val now = Instant.ofEpochMilli(end)
            val offset = ZoneId.systemDefault().rules.getOffset(now)
            val exType = when (activity) {
                null -> ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING
                "Radfahren" -> ExerciseSessionRecord.EXERCISE_TYPE_BIKING
                "Incline Walk" -> ExerciseSessionRecord.EXERCISE_TYPE_WALKING
                "Laufen" -> ExerciseSessionRecord.EXERCISE_TYPE_RUNNING
                "Rudergerät" -> ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE
                "Stairmaster" -> ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE
                "HIIT" -> ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING
                else -> ExerciseSessionRecord.EXERCISE_TYPE_OTHER_WORKOUT
            }
            client.insertRecords(
                listOf(
                    ExerciseSessionRecord(
                        title = title,
                        exerciseType = exType,
                        startTime = Instant.ofEpochMilli(start),
                        startZoneOffset = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(start)),
                        endTime = now,
                        endZoneOffset = offset
                    )
                )
            )
        }.isSuccess
    }
}
