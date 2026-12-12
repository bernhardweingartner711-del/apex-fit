package com.apexfit.app

import com.apexfit.app.data.*
import com.apexfit.app.domain.*
import java.time.LocalDate
import org.junit.Test

class TrainingTest {
    private val today=LocalDate.now()
    private val plan=SplitPresetCatalog.templatesForSplit("UL_4X").mapIndexed { i,t -> t.copy(id=i+1L) }
    private val press=plan.first { it.exerciseName.startsWith("Brustpresse") }
    private fun set(day:Int,n:Int,id:Long=press.id,i:Int=1)=WorkoutSetEntity(
        date=today.minusDays(day.toLong()).toString(),splitType="UL_4X",dayCode="3",exerciseName=press.exerciseName,
        setNumber=i,weight=50f,reps=n,rir=1,templateId=id,timestampMillis=1000000L-1000*day+i)
    private fun history(vararg counts:Int)=counts.flatMapIndexed { d,n -> listOf(set(d+1,n),set(d+1,n,i=2)) }

    @Test fun progressIsNotPlateau() {
        val advice=ProgressiveOverloadEngine.evaluate(press,history(10,9,8))
        check(advice.suggestedWeight==50f && advice.suggestedReps==11)
    }
    @Test fun plateauOnlyAfterThreeCompleteDays() {
        check(ProgressiveOverloadEngine.evaluate(press,history(10,10,10)).suggestedWeight==45f)
        check(ProgressiveOverloadEngine.evaluate(press,history(10,10)).suggestedWeight==50f)
    }
    @Test fun todayDoesNotChangePrescription() {
        val last=history(9,8)
        check(ProgressiveOverloadEngine.evaluate(press,last)==ProgressiveOverloadEngine.evaluate(press,listOf(set(0,12))+last))
    }
    @Test fun focusRespectsDirection() {
        fun quadCount(rows:List<WorkoutTemplateEntity>)=rows.filter { it.muscleGroup=="Quads" }.sumOf { it.targetSets }
        check(quadCount(plan)==8)
        check(quadCount(WorkoutRules.focus(plan,"Mehr Beine"))==11)
        check(quadCount(WorkoutRules.focus(plan,"Mehr Rücken"))==8)
        check(quadCount(WorkoutRules.focus(plan,"Mehr Schultern, weniger Quads"))==5)
        check(WorkoutRules.focus(plan,"Weniger Brust").first().targetSets==2)
    }
    @Test fun pairAlternatesWithRestAfterRound() {
        val pair=WorkoutRules.pair(plan.take(2),1L,2L)
        val a=listOf(set(0,10,1L))
        check(WorkoutRules.next(pair,0,a)==(1 to false))
        check(WorkoutRules.next(pair,1,a+set(0,10,2L))==(0 to true))
        check(WorkoutRules.partner(WorkoutRules.pair(pair,1L,0L),plan.first())==null)
    }
    @Test fun countOnlyCurrentWeek() {
        val mon=LocalDate.of(2026,12,7)
        val logs=listOf(set(0,8).copy(date=mon.toString()),set(1,8).copy(date=mon.minusDays(1).toString()))
        check(WorkoutRules.weekVolume(plan,logs,emptyList(),mon)==mapOf("Brust" to 1))
    }
    @Test fun bonusPreservesWeeklyTotalsAndFloors() {
        for (n in 0..7) for (bonus in listOf(50,100)) for (kcal in listOf(1500,1551,2700)) {
            val p = UserProfileEntity(workoutBonus=bonus, targetCalories=kcal, targetCarbs=86)
            val days = (1..n).toSet()
            val week = (0L..6L).map { WorkoutRules.goalForDay(p, days, today.plusDays(it)) }
            check(week.sumOf { it.targetCalories } == 7 * kcal)
            check(week.sumOf { it.targetCarbs } == 7 * p.targetCarbs)
            check(week.all { it.targetCalories >= 1500 && it.targetCarbs >= 60 })
        }
    }
    @Test fun energyAndDateBoundaries() {
        val p=UserProfileEntity(workoutBonus=100)
        check(WorkoutRules.goalForDay(p,setOf(1,3,5),LocalDate.of(2026,12,7)).targetCalories==p.targetCalories+100)
        check(WorkoutRules.adaptive(p,emptyList(),emptyList(),emptyList())==0)
        val weights=(0..13).map { WeightLogEntity(date=today.minusDays(it.toLong()).toString(),weightKg=if(it<7) 81f else 80f) }
        val logs=(1..14).flatMap { day -> listOf("LUNCH","DINNER").map {
            FoodLogEntity(date=today.minusDays(day.toLong()).toString(),name="Meal",grams=100f,calories=1325,protein=50f,carbs=100f,fat=10f,mealCategory=it)
        } }
        check(WorkoutRules.adaptive(p,weights,logs,emptyList())<0)
        check(WorkoutRules.adaptive(p,weights,logs,listOf(DayExceptionEntity(today.toString(),"SICK")))==0)
    }
}