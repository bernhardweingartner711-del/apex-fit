package com.apexfit.app.domain

import com.apexfit.app.data.*
import java.time.LocalDate

object WorkoutRules {
    fun goalForDay(profile: UserProfileEntity, days: Set<Int>, date: LocalDate): UserProfileEntity {
        val training = (1..7).filter { it in days }
        if (profile.workoutBonus <= 0 || training.isEmpty() || training.size == 7) return profile
        val rest = (1..7).filterNot { it in days }
        val available = minOf(profile.targetCalories - 1500, 4 * (profile.targetCarbs - 60)).coerceAtLeast(0)
        val total = minOf(profile.workoutBonus * training.size, available * rest.size)
        val day = date.dayOfWeek.value
        val group = if (day in training) training else rest
        // Distribute indivisible units in weekday order, so both weekly totals stay exact.
        fun share(amount: Int): Int {
            val extra = if (group.indexOf(day) < amount % group.size) 1 else 0
            val n = amount / group.size + extra
            return if (day in training) n else -n
        }
        return profile.copy(targetCalories = profile.targetCalories + share(total),
            targetCarbs = profile.targetCarbs + share(total / 4))
    }

    fun adaptive(profile: UserProfileEntity, weights: List<WeightLogEntity>, food: List<FoodLogEntity>,
                 exceptions: List<DayExceptionEntity>, today: LocalDate = LocalDate.now()): Int {
        val delta = AdaptiveCheckInEngine.evaluate(weights,profile,hasActiveException=exceptions.any { it.date==today.toString() }, today=today).deltaKg ?: return 0
        val daily=food.groupBy { it.date }
        val completed=(1L..14L).mapNotNull { n ->
            val rows=daily[today.minusDays(n).toString()] ?: return@mapNotNull null
            val kcal=rows.sumOf { it.calories }
            if (rows.map { it.mealCategory }.distinct().size<2 || kcal !in (profile.targetCalories*.65).toInt()..(profile.targetCalories*1.5).toInt()) null
            else n to kcal
        }
        if (completed.count { it.first<=7 }<5 || completed.count { it.first>7 }<5) return 0
        val baseline=NutritionCalculator.calculate(profile.weightKg,profile.heightCm,profile.age,profile.isMale,profile.activityMultiplier,"MAINTAIN").targetCalories
        val observed=completed.map { it.second }.average() - delta.coerceIn(-1f,1f)*1100
        return (((observed-baseline)/50).toInt()*25).coerceIn(-150,150)
    }

    fun partner(plan: List<WorkoutTemplateEntity>, ex: WorkoutTemplateEntity): WorkoutTemplateEntity? =
        plan.firstOrNull { it.id != ex.id && it.id == ex.partnerId && it.partnerId == ex.id }

    fun next(plan: List<WorkoutTemplateEntity>, index: Int, logged: List<WorkoutSetEntity>): Pair<Int, Boolean> {
        val ex = plan[index]
        val mate = partner(plan, ex)
        fun count(item: WorkoutTemplateEntity) = logged.count { it.templateId == item.id }
        fun open(item: WorkoutTemplateEntity) = count(item) < item.targetSets
        if (mate != null && open(mate)) return plan.indexOf(mate) to (count(mate) >= count(ex))
        if (open(ex)) return index to true
        for (i in 1 until plan.size) {
            val at = (index + i) % plan.size
            if (open(plan[at])) return at to true
        }
        return index to false
    }

    fun pair(plan: List<WorkoutTemplateEntity>, id: Long, other: Long): List<WorkoutTemplateEntity> =
        plan.map { item ->
            when {
                item.id == id -> item.copy(partnerId = other)
                other != 0L && item.id == other -> item.copy(partnerId = id)
                item.partnerId == id || item.partnerId == other -> item.copy(partnerId = 0)
                else -> item
            }
        }

    fun weekVolume(templates: List<WorkoutTemplateEntity>, sets: List<WorkoutSetEntity>,
                   catalog: List<ExerciseCatalogEntity>, date: LocalDate): Map<String,Int> {
        val names = catalog.associate { it.name to it.muscleGroup } + templates.associate { it.exerciseName to it.muscleGroup }
        val start = date.minusDays(date.dayOfWeek.value - 1L).toString()
        return sets.filter { it.date in start..date.toString() }
            .groupingBy { it.muscle.ifBlank { names[it.exerciseName] ?: "Sonstige" } }.eachCount()
    }

    fun focus(templates: List<WorkoutTemplateEntity>, prompt: String): List<WorkoutTemplateEntity> {
        val changes = mutableMapOf<String,Int>()
        val terms = mapOf(
            "rücken|ruecken|back" to listOf("Latissimus","Oberer Rücken","Hintere Schulter"),
            "lat|latissimus" to listOf("Latissimus"),
            "schulter[n]?|seitheben|delts?" to listOf("Seitliche Schulter","Vordere Schulter"),
            "brust|chest" to listOf("Brust","Obere Brust"),
            "arme?" to listOf("Bizeps","Trizeps"), "trizeps|triceps" to listOf("Trizeps"),
            "bizeps|biceps" to listOf("Bizeps"), "unterarme?|griffkraft|grip" to listOf("Unterarm & Griffkraft"),
            "beine?|legs" to listOf("Quads","Hamstrings","Waden","Glutes / Unterer Rücken"),
            "quads?|quadrizeps" to listOf("Quads"), "waden" to listOf("Waden"),
            "bauch" to listOf("Bauch"), "hamstrings|beinbeuger" to listOf("Hamstrings")
        )
        var sign = 1
        for (token in Regex("[a-zäöüß]+").findAll(prompt.lowercase()).map { it.value }) {
            if (token in listOf("weniger","reduzieren","less")) sign = -1
            if (token in listOf("mehr","fokus","more")) sign = 1
            terms.entries.firstOrNull { token.matches(Regex(it.key)) }?.value?.forEach { changes[it] = sign }
        }
        return templates.map { t -> t.copy(targetSets = (t.targetSets + (changes[t.muscleGroup] ?: 0)).coerceIn(1,8)) }
    }
}
