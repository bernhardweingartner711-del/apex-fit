package com.apexfit.app.domain

import com.apexfit.app.data.*
import java.time.LocalDate
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

data class OverloadAdvice(
    val actionTitle: String,
    val detail: String,
    val suggestedWeight: Float,
    val suggestedReps: Int,
    val unit: String,
    val statusColorHex: Long
)

object ProgressiveOverloadEngine {
    private const val KG_TO_LBS = 2.20462f

    fun convertWeight(value: Float, fromUnit: String, toUnit: String): Float {
        if (fromUnit == toUnit) return value
        return if (fromUnit == "kg" && toUnit == "lbs") {
            ((value * KG_TO_LBS) / 2.5f).roundToInt() * 2.5f
        } else {
            ((value / KG_TO_LBS) / 1.25f).roundToInt() * 1.25f
        }
    }

    fun estimate1RM(weight: Float, reps: Int): Float {
        if (weight <= 0f || reps <= 0) return 0f
        if (reps == 1) return weight
        return weight * (1f + reps / 30f)
    }

    fun evaluate(
        template: WorkoutTemplateEntity,
        historyForExercise: List<WorkoutSetEntity>
    ): OverloadAdvice {
        val unit = template.unit
        val step = template.weightStep

        if (historyForExercise.isEmpty()) {
            val starter = if (unit == "lbs") 45f else 20f
            return OverloadAdvice(
                actionTitle = "BASISWERT SETZEN",
                detail = "Erstes Logging: Wähle ein Gewicht für ${template.repMin}–${template.repMax} Wdh. mit 1–2 RIR.",
                suggestedWeight = starter,
                suggestedReps = template.repMax,
                unit = unit,
                statusColorHex = 0xFF38BDF8
            )
        }

        val lastDate = historyForExercise.first().date
        val lastSessionSets = historyForExercise.filter { it.date == lastDate }
        val topWeight = lastSessionSets.maxOf { convertWeight(it.weight, it.unit, unit) }
        val minReps = lastSessionSets.minOf { it.reps }
        val avgRir = lastSessionSets.map { it.rir }.average()

        val distinctDates = historyForExercise.map { it.date }.distinct().take(3)
        val isPlateau = distinctDates.size == 3 && distinctDates.all { d ->
            val sets = historyForExercise.filter { it.date == d }
            val maxW = sets.maxOf { convertWeight(it.weight, it.unit, unit) }
            maxW == topWeight && sets.minOf { it.reps } <= minReps
        }

        return when {
            minReps >= template.repMax && avgRir >= 1.0 -> {
                val nextWeight = topWeight + step
                OverloadAdvice(
                    actionTitle = "GEWICHT STEIGERN (+$step $unit)",
                    detail = "Zuletzt: ${lastSessionSets.size}x$minReps @ $topWeight $unit (Ø RIR ${"%.1f".format(avgRir)}). Bereit für $nextWeight $unit x ${template.repMin}+ Wdh.",
                    suggestedWeight = nextWeight,
                    suggestedReps = template.repMin,
                    unit = unit,
                    statusColorHex = 0xFF22C55E
                )
            }
            minReps >= template.repMax && avgRir < 1.0 -> {
                OverloadAdvice(
                    actionTitle = "GEWICHT HALTEN & FESTIGEN",
                    detail = "$topWeight $unit x $minReps war am Limit (0 RIR). Festige heute bei 1–2 RIR vor dem nächsten Sprung.",
                    suggestedWeight = topWeight,
                    suggestedReps = template.repMax,
                    unit = unit,
                    statusColorHex = 0xFF38BDF8
                )
            }
            isPlateau -> {
                val roundingStep = if (unit == "lbs") 5f else 2.5f
                val resetWeight = ((topWeight * 0.9f) / roundingStep).roundToInt() * roundingStep
                OverloadAdvice(
                    actionTitle = "PLATEAU ERKANNT: -10% RESET",
                    detail = "3 Sessions ohne Progression bei $topWeight $unit. Heute Reset auf $resetWeight $unit für frischen Reiz.",
                    suggestedWeight = resetWeight,
                    suggestedReps = template.repMax,
                    unit = unit,
                    statusColorHex = 0xFFF59E0B
                )
            }
            minReps >= template.repMin -> {
                val targetReps = (minReps + 1).coerceAtMost(template.repMax)
                OverloadAdvice(
                    actionTitle = "WIEDERHOLUNGEN STEIGERN (+1 Wdh.)",
                    detail = "Bleibe bei $topWeight $unit und schlage die letzten $minReps Wdh. (Ziel: $targetReps Wdh. bei ≥1 RIR).",
                    suggestedWeight = topWeight,
                    suggestedReps = targetReps,
                    unit = unit,
                    statusColorHex = 0xFF22C55E
                )
            }
            else -> {
                val reduced = (topWeight - step).coerceAtLeast(0f)
                OverloadAdvice(
                    actionTitle = "GEWICHT REDUZIEREN (-$step $unit)",
                    detail = "Zuletzt nur $minReps Wdh. (unter Ziel ${template.repMin}). Gehe auf $reduced $unit zurück.",
                    suggestedWeight = reduced,
                    suggestedReps = template.repMin,
                    unit = unit,
                    statusColorHex = 0xFFEF4444
                )
            }
        }
    }
}

data class AiTrainingCoachPlan(
    val summaryHeadline: String,
    val analysisText: String,
    val focusMuscles: List<String>,
    val deprioritizedMuscles: List<String>,
    val proposedChanges: List<String>
)

object AiTrainingCoachEngine {
    private val backGroups = setOf("Latissimus", "Oberer Rücken", "Hintere Schulter")
    private val quadGroups = setOf("Quads")
    private val tricepsGroups = setOf("Trizeps")

    fun analyzeSplit(
        splitTemplates: List<WorkoutTemplateEntity>,
        focusPrompt: String
    ): AiTrainingCoachPlan {
        val lower = focusPrompt.lowercase()
        val wantsBack = lower.contains("rücken") || lower.contains("ruecken") || lower.contains("lat") || lower.contains("back") || lower.isBlank()
        val wantsTriceps = lower.contains("trizeps") || lower.contains("triceps") || lower.contains("arm") || lower.isBlank()
        val wantsForearms = lower.contains("unterarm") || lower.contains("griff") || lower.contains("grip")
        val wantsBiceps = lower.contains("bizeps") || lower.contains("biceps")
        val wantsShoulders = lower.contains("schulter") || lower.contains("seitheben") || lower.contains("delt")
        val wantsChest = lower.contains("brust") || lower.contains("chest")
        val cutQuads = lower.contains("weniger quad") || lower.contains("weniger bein") || lower.contains("quads") || lower.isBlank()

        val focusGroups = buildSet {
            if (wantsBack) addAll(backGroups)
            if (wantsTriceps) addAll(tricepsGroups)
            if (wantsForearms) add("Unterarm & Griffkraft")
            if (wantsBiceps) add("Bizeps")
            if (wantsShoulders) {
                add("Seitliche Schulter")
                add("Vordere Schulter")
            }
            if (wantsChest) {
                add("Brust")
                add("Obere Brust")
            }
        }

        val deprioritizedGroups = buildSet {
            if (cutQuads) addAll(quadGroups)
            if (lower.contains("weniger brust") && !wantsChest) add("Brust")
        }

        val quadSets = splitTemplates.filter { it.muscleGroup in quadGroups }.sumOf { it.targetSets }
        val backSets = splitTemplates.filter { it.muscleGroup in backGroups }.sumOf { it.targetSets }
        val tricepsSets = splitTemplates.filter { it.muscleGroup in tricepsGroups }.sumOf { it.targetSets }

        val changes = mutableListOf<String>()
        for (tmpl in splitTemplates) {
            when {
                tmpl.muscleGroup in deprioritizedGroups && tmpl.targetSets > 1 -> {
                    changes.add("• ${tmpl.exerciseName} (${tmpl.muscleGroup}): Sätze ${tmpl.targetSets} → ${tmpl.targetSets - 1}")
                }
                tmpl.muscleGroup in focusGroups && tmpl.targetSets < 3 -> {
                    changes.add("• ${tmpl.exerciseName} (${tmpl.muscleGroup}): Sätze ${tmpl.targetSets} → ${tmpl.targetSets + 1}")
                }
            }
        }

        if (wantsTriceps && tricepsSets < 4) {
            changes.add("• Extra Trizeps-Isolationssatz (2 Sätze) in den Plan einfügen")
        }

        val headline = "Fokus: ${focusGroups.joinToString(", ").ifBlank { "Rücken & Trizeps" }}"
        val analysis = "Aktuell: $quadSets Quad-Sätze, $backSets Rückensätze und $tricepsSets Trizeps-Sätze."

        return AiTrainingCoachPlan(
            summaryHeadline = headline,
            analysisText = analysis,
            focusMuscles = focusGroups.toList(),
            deprioritizedMuscles = deprioritizedGroups.toList(),
            proposedChanges = if (changes.isEmpty()) listOf("• Plan ist bereits passend ausgerichtet.") else changes
        )
    }
}

data class WarmupSet(val label: String, val weight: Float, val reps: Int, val unit: String)

object WarmupCalculator {
    fun generate(workingWeight: Float, unit: String): List<WarmupSet> {
        if (workingWeight <= 0f) return emptyList()
        val roundStep = if (unit == "lbs") 5f else 2.5f
        fun round(v: Float): Float = ((v / roundStep).roundToInt() * roundStep).coerceAtLeast(roundStep)

        val sets = mutableListOf(
            WarmupSet("Aufwärmsatz 1 (50%)", round(workingWeight * 0.50f), 6, unit),
            WarmupSet("Aufwärmsatz 2 (75%)", round(workingWeight * 0.75f), 3, unit)
        )
        val heavyThreshold = if (unit == "lbs") 90f else 40f
        if (workingWeight >= heavyThreshold) {
            sets.add(WarmupSet("Potenzierung (88%)", round(workingWeight * 0.88f), 1, unit))
        }
        return sets
    }
}

data class ExerciseProgressPoint(val date: String, val estimated1RM: Float, val topWeight: Float)

object ProgressAnalytics {
    fun exercise1RMHistory(sets: List<WorkoutSetEntity>, targetUnit: String): List<ExerciseProgressPoint> {
        return sets
            .groupBy { it.date }
            .entries
            .sortedBy { it.key }
            .map { (date, daySets) ->
                val best1RM = daySets.maxOf { s ->
                    val w = ProgressiveOverloadEngine.convertWeight(s.weight, s.unit, targetUnit)
                    ProgressiveOverloadEngine.estimate1RM(w, s.reps)
                }
                val topW = daySets.maxOf { s ->
                    ProgressiveOverloadEngine.convertWeight(s.weight, s.unit, targetUnit)
                }
                ExerciseProgressPoint(date, best1RM, topW)
            }
    }

    fun isCurrentPR(allSetsForExercise: List<WorkoutSetEntity>, todayStr: String, targetUnit: String): Boolean {
        val todaySets = allSetsForExercise.filter { it.date == todayStr }
        val olderSets = allSetsForExercise.filter { it.date < todayStr }
        if (todaySets.isEmpty() || olderSets.isEmpty()) return false
        val todayBest = todaySets.maxOf {
            ProgressiveOverloadEngine.estimate1RM(ProgressiveOverloadEngine.convertWeight(it.weight, it.unit, targetUnit), it.reps)
        }
        val oldBest = olderSets.maxOf {
            ProgressiveOverloadEngine.estimate1RM(ProgressiveOverloadEngine.convertWeight(it.weight, it.unit, targetUnit), it.reps)
        }
        return todayBest > oldBest + 0.25f
    }

    fun weeklyVolumeByMuscle(templatesForActiveSplit: List<WorkoutTemplateEntity>): List<Pair<String, Int>> {
        return templatesForActiveSplit
            .groupBy { it.muscleGroup }
            .map { (muscle, list) -> muscle to list.sumOf { it.targetSets } }
            .sortedByDescending { it.second }
    }

    fun overallStrengthTrendPercent(allSets: List<WorkoutSetEntity>): Float? {
        val byExercise = allSets.groupBy { it.exerciseName }
        val deltas = mutableListOf<Float>()
        for ((_, exSets) in byExercise) {
            val byDate = exSets.groupBy { it.date }.entries.sortedBy { it.key }
            if (byDate.size >= 2) {
                val firstBest = byDate.first().value.maxOf { ProgressiveOverloadEngine.estimate1RM(it.weight, it.reps) }
                val latestBest = byDate.last().value.maxOf { ProgressiveOverloadEngine.estimate1RM(it.weight, it.reps) }
                if (firstBest > 1f) {
                    deltas.add(((latestBest - firstBest) / firstBest) * 100f)
                }
            }
        }
        return if (deltas.isEmpty()) null else deltas.average().toFloat()
    }
}

data class ForgeStreakSummary(
    val streakDays: Int,
    val tierName: String,
    val tierBadge: String,
    val nextTierDays: Int,
    val shieldedDaysCount: Int,
    val activeToday: Boolean,
    val todayExcused: Boolean
)

data class DayActivityCell(
    val date: LocalDate,
    val hasStrength: Boolean,
    val hasCardio: Boolean,
    val hasNutrition: Boolean,
    val exceptionType: String?
)

object HabitStreakEngine {
    fun buildLast30Days(
        sets: List<WorkoutSetEntity>,
        cardio: List<CardioLogEntity>,
        foods: List<FoodLogEntity>,
        exceptions: List<DayExceptionEntity>
    ): List<DayActivityCell> {
        val today = LocalDate.now()
        val strengthDates = sets.map { it.date }.toSet()
        val cardioDates = cardio.map { it.date }.toSet()
        val foodDates = foods.map { it.date }.toSet()
        val exMap = exceptions.associateBy { it.date }

        return (29 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val ds = d.toString()
            DayActivityCell(
                date = d,
                hasStrength = ds in strengthDates,
                hasCardio = ds in cardioDates,
                hasNutrition = ds in foodDates,
                exceptionType = exMap[ds]?.type
            )
        }
    }

    fun calculateForgeStreak(
        sets: List<WorkoutSetEntity>,
        cardio: List<CardioLogEntity>,
        foods: List<FoodLogEntity>,
        waters: List<WaterLogEntity>,
        exceptions: List<DayExceptionEntity>
    ): ForgeStreakSummary {
        val activeDates = buildSet {
            sets.forEach { add(it.date) }
            cardio.forEach { add(it.date) }
            foods.forEach { add(it.date) }
            waters.forEach { add(it.date) }
        }
        val exDates = exceptions.map { it.date }.toSet()
        val today = LocalDate.now()
        val todayStr = today.toString()

        val activeToday = todayStr in activeDates
        val todayExcused = todayStr in exDates

        var streak = 0
        var shielded = 0
        var cursor = if (activeToday || todayExcused) today else today.minusDays(1)

        for (i in 0 until 365) {
            val ds = cursor.toString()
            when {
                ds in activeDates -> {
                    streak++
                    cursor = cursor.minusDays(1)
                }
                ds in exDates -> {
                    shielded++
                    cursor = cursor.minusDays(1)
                }
                else -> break
            }
        }

        val (tierName, tierBadge, nextTier) = when {
            streak >= 60 -> Triple("Sonnenkern", "TIER V", 100)
            streak >= 30 -> Triple("Magmakern", "TIER IV", 60)
            streak >= 14 -> Triple("Schmiedefeuer", "TIER III", 30)
            streak >= 5 -> Triple("Glühender Amboss", "TIER II", 14)
            streak >= 1 -> Triple("Erster Funke", "TIER I", 5)
            else -> Triple("Kaltstart", "START", 1)
        }

        return ForgeStreakSummary(
            streakDays = streak,
            tierName = tierName,
            tierBadge = tierBadge,
            nextTierDays = nextTier,
            shieldedDaysCount = shielded,
            activeToday = activeToday,
            todayExcused = todayExcused
        )
    }
}

object NavyBodyFatCalculator {
    fun calculate(isMale: Boolean, heightCm: Float, waistCm: Float, neckCm: Float, hipCm: Float = 95f): Float? {
        if (heightCm < 120f || neckCm < 20f || waistCm <= neckCm) return null
        return try {
            val kfa = if (isMale) {
                495.0 / (1.0324 - 0.19077 * log10((waistCm - neckCm).toDouble()) + 0.15456 * log10(heightCm.toDouble())) - 450.0
            } else {
                val sum = (waistCm + hipCm - neckCm).toDouble()
                if (sum <= 1.0) return null
                495.0 / (1.29579 - 0.35004 * log10(sum) + 0.22100 * log10(heightCm.toDouble())) - 450.0
            }
            kfa.toFloat().coerceIn(5f, 48f)
        } catch (e: Exception) {
            null
        }
    }
}

data class CaffeineDecaySummary(
    val beforeNoonMg: Int,
    val afterNoonMg: Int,
    val totalMg: Int,
    val remainingAtBedtimeMg: Int,
    val sleepStatusLabel: String,
    val sleepStatusColorHex: Long
)

object CaffeineDecayCalculator {
    private const val HALF_LIFE_HOURS = 5.0

    fun evaluate(logs: List<CaffeineLogEntity>, bedtimeHour: Int, bedtimeMinute: Int): CaffeineDecaySummary {
        val before12 = logs.filter { it.hourOfDay < 12 }.sumOf { it.amountMg }
        val after12 = logs.filter { it.hourOfDay >= 12 }.sumOf { it.amountMg }
        val total = before12 + after12

        val bedtimeHoursDecimal = bedtimeHour + (bedtimeMinute / 60.0)
        var remaining = 0.0

        for (entry in logs) {
            val intakeDecimal = entry.hourOfDay + (entry.minuteOfDay / 60.0)
            var hoursUntilBed = bedtimeHoursDecimal - intakeDecimal
            if (hoursUntilBed < 0) hoursUntilBed += 24.0
            remaining += entry.amountMg * 0.5.pow(hoursUntilBed / HALF_LIFE_HOURS)
        }

        val remainingInt = remaining.roundToInt()
        val (status, color) = when {
            remainingInt <= 45 -> "Schlaf-freundlich (< 50 mg aktiv)" to 0xFF22C55E
            remainingInt <= 95 -> "Mäßig aktiv (Einschlafen evtl. verzögert)" to 0xFFF59E0B
            else -> "Hoch (> 95 mg zur Schlafenszeit – Tiefschlaf-Risiko)" to 0xFFEF4444
        }

        return CaffeineDecaySummary(
            beforeNoonMg = before12,
            afterNoonMg = after12,
            totalMg = total,
            remainingAtBedtimeMg = remainingInt,
            sleepStatusLabel = status,
            sleepStatusColorHex = color
        )
    }
}

data class WeeklyCheckInAdvice(
    val currentAvgWeight: Float?,
    val previousAvgWeight: Float?,
    val deltaKg: Float?,
    val suggestedCalorieChange: Int,
    val headline: String,
    val explanation: String
)

object AdaptiveCheckInEngine {
    fun evaluate(
        weightLogs: List<WeightLogEntity>,
        profile: UserProfileEntity,
        strengthTrendPercent: Float? = null,
        hasActiveException: Boolean = false
    ): WeeklyCheckInAdvice {
        if (hasActiveException) {
            return WeeklyCheckInAdvice(
                currentAvgWeight = weightLogs.firstOrNull()?.weightKg,
                previousAvgWeight = null,
                deltaKg = null,
                suggestedCalorieChange = 0,
                headline = "Ausnahme aktiv (Krank / Urlaub)",
                explanation = "Auto-Kalorien sind pausiert."
            )
        }

        if (weightLogs.size < 2) {
            return WeeklyCheckInAdvice(
                currentAvgWeight = weightLogs.firstOrNull()?.weightKg,
                previousAvgWeight = null,
                deltaKg = null,
                suggestedCalorieChange = 0,
                headline = "Warte auf weitere Wiege-Daten",
                explanation = "Trage mindestens 2 Gewichte ein für den Verlauf."
            )
        }

        val sorted = weightLogs.sortedByDescending { it.date }
        val recent7 = sorted.take(7)
        val prev7 = sorted.drop(7).take(7).ifEmpty { listOf(sorted.last()) }

        val currentAvg = recent7.map { it.weightKg }.average().toFloat()
        val prevAvg = prev7.map { it.weightKg }.average().toFloat()
        val delta = currentAvg - prevAvg

        return WeeklyCheckInAdvice(
            currentAvgWeight = currentAvg,
            previousAvgWeight = prevAvg,
            deltaKg = delta,
            suggestedCalorieChange = 0,
            headline = "7-Tage-Trend: ${"%+.2f".format(delta)} kg",
            explanation = "Durchschnitt aktuell: ${"%.1f".format(currentAvg)} kg."
        )
    }
}

data class MacroCalculationResult(
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val formulaUsed: String = "Mifflin-St Jeor"
)

object NutritionCalculator {
    fun calculate(
        weightKg: Float,
        heightCm: Int,
        age: Int,
        isMale: Boolean,
        activityMultiplier: Float,
        goalPhase: String,
        performanceOffsetKcal: Int = 0,
        leanBodyMassKg: Float? = null,
        bodyFatPercent: Float? = null
    ): MacroCalculationResult {
        val effectiveLeanMass = leanBodyMassKg?.takeIf { it > 25f }
            ?: bodyFatPercent?.takeIf { it in 4f..55f }?.let { weightKg * (1f - it / 100f) }

        val (bmr, formulaUsed) = if (effectiveLeanMass != null && effectiveLeanMass > 25f) {
            (370f + 21.6f * effectiveLeanMass).roundToInt() to "Katch-McArdle"
        } else {
            val mifflin = if (isMale) {
                (10f * weightKg + 6.25f * heightCm - 5f * age + 5f).roundToInt()
            } else {
                (10f * weightKg + 6.25f * heightCm - 5f * age - 161f).roundToInt()
            }
            mifflin to "Mifflin-St Jeor"
        }

        val tdee = (bmr * activityMultiplier).roundToInt()

        val baseTarget = when (goalPhase) {
            "LEAN_BULK" -> tdee + 250
            "CUT" -> (tdee - 450).coerceAtLeast(1500)
            "ADAPTIVE" -> tdee + performanceOffsetKcal
            else -> tdee
        }
        val targetCalories = baseTarget.coerceAtLeast(1450)

        val proteinGrams = (weightKg * 2.0f).roundToInt()
        val fatGrams = (weightKg * 0.8f).roundToInt()

        val usedCalories = (proteinGrams * 4) + (fatGrams * 9)
        val carbsGrams = ((targetCalories - usedCalories).coerceAtLeast(80) / 4f).roundToInt()

        return MacroCalculationResult(
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            formulaUsed = formulaUsed
        )
    }
}
