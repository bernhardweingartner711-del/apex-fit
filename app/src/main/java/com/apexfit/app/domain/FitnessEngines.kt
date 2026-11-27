package com.apexfit.app.domain

import com.apexfit.app.data.*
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
    fun evaluate(weightLogs: List<WeightLogEntity>, profile: UserProfileEntity): WeeklyCheckInAdvice {
        if (weightLogs.size < 2) {
            return WeeklyCheckInAdvice(
                currentAvgWeight = weightLogs.firstOrNull()?.weightKg,
                previousAvgWeight = null,
                deltaKg = null,
                suggestedCalorieChange = 0,
                headline = "Warte auf weitere Wiege-Daten",
                explanation = "Trage mindestens 2–4 Gewichte über zwei Wochen ein (oder synchronisiere Health Connect), damit dein 7-Tage-Trend automatisch Kalorien anpasst."
            )
        }

        val sorted = weightLogs.sortedByDescending { it.date }
        val recent7 = sorted.take(7)
        val prev7 = sorted.drop(7).take(7).ifEmpty { listOf(sorted.last()) }

        val currentAvg = recent7.map { it.weightKg }.average().toFloat()
        val prevAvg = prev7.map { it.weightKg }.average().toFloat()
        val delta = currentAvg - prevAvg

        return when (profile.goalPhase) {
            "LEAN_BULK" -> when {
                delta < 0.10f -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, +150,
                    "Empfehlung: +150 kcal (Bulk stagniert)",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg. Ziel im Lean Bulk sind +0,15 bis +0,35 kg/Woche."
                )
                delta > 0.50f -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, -100,
                    "Empfehlung: -100 kcal (Zunahme zu schnell)",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg. Leicht drosseln, um unnötigen Fettaufbau zu vermeiden."
                )
                else -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, 0,
                    "Perfekt im Lean-Bulk-Korridor",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg – Kalorien (${profile.targetCalories} kcal) genau beibehalten."
                )
            }
            "CUT" -> when {
                delta > -0.15f -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, -150,
                    "Empfehlung: -150 kcal (Cut stagniert)",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg. Für stetigen Fettabbau Kalorien moderat senken."
                )
                delta < -0.85f -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, +150,
                    "Empfehlung: +150 kcal (Abnahme sehr schnell)",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg. Etwas mehr Energie schützt deine Muskelmasse."
                )
                else -> WeeklyCheckInAdvice(
                    currentAvg, prevAvg, delta, 0,
                    "Perfekt im Cut-Korridor",
                    "7-Tage-Trend: ${"%+.2f".format(delta)} kg – ideales Defizit für Muskelerhalt."
                )
            }
            else -> when {
                delta > 0.35f -> WeeklyCheckInAdvice(currentAvg, prevAvg, delta, -150, "Empfehlung: -150 kcal (leichter Überschuss)", "Gewicht steigt leicht (${"%+.2f".format(delta)} kg).")
                delta < -0.35f -> WeeklyCheckInAdvice(currentAvg, prevAvg, delta, +150, "Empfehlung: +150 kcal (leichtes Defizit)", "Gewicht fällt leicht (${"%+.2f".format(delta)} kg).")
                else -> WeeklyCheckInAdvice(currentAvg, prevAvg, delta, 0, "Gewicht stabil auf Erhalt", "7-Tage-Trend: ${"%+.2f".format(delta)} kg – perfekt im Gleichgewicht.")
            }
        }
    }
}

data class MacroCalculationResult(
    val bmr: Int,
    val tdee: Int,
    val targetCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
)

object NutritionCalculator {
    fun calculate(
        weightKg: Float,
        heightCm: Int,
        age: Int,
        isMale: Boolean,
        activityMultiplier: Float,
        goalPhase: String
    ): MacroCalculationResult {
        val bmr = if (isMale) {
            (10f * weightKg + 6.25f * heightCm - 5f * age + 5f).roundToInt()
        } else {
            (10f * weightKg + 6.25f * heightCm - 5f * age - 161f).roundToInt()
        }
        val tdee = (bmr * activityMultiplier).roundToInt()

        val targetCalories = when (goalPhase) {
            "LEAN_BULK" -> tdee + 250
            "CUT" -> (tdee - 450).coerceAtLeast(1500)
            else -> tdee
        }

        val proteinPerKg = if (goalPhase == "CUT") 2.4f else 2.1f
        val proteinGrams = (weightKg * proteinPerKg).roundToInt()
        val fatGrams = (weightKg * 0.85f).roundToInt()

        val usedCalories = (proteinGrams * 4) + (fatGrams * 9)
        val carbsGrams = ((targetCalories - usedCalories).coerceAtLeast(80) / 4f).roundToInt()

        return MacroCalculationResult(
            bmr = bmr,
            tdee = tdee,
            targetCalories = targetCalories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams
        )
    }
}
