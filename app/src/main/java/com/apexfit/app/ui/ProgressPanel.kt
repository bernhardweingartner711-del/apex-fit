package com.apexfit.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexfit.app.data.*
import com.apexfit.app.domain.*
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun ProgressPanel(vm:ApexViewModel,profile:UserProfileEntity,all:List<WorkoutSetEntity>,weights:List<WeightLogEntity>) {
    val today by vm.today.collectAsState()
    val templates by vm.workoutTemplates.collectAsState()
    val catalog by vm.exerciseCatalog.collectAsState()
    val schedule by WorkoutScheduleManager.scheduleState.collectAsState()
    val split=templates.filter { it.splitType==profile.activeSplit }
    val start=today.minusDays(today.dayOfWeek.value-1L).toString()
    val days=all.filter {it.date in start..today.toString()}.map { it.date }.distinct().size
    val goal=split.sumOf { it.targetSets }
    val done=remember(templates,all,catalog,today){ WorkoutRules.weekVolume(templates,all,catalog,today) }
    val targets=ProgressAnalytics.weeklyVolumeByMuscle(split).toMap()
    val names=all.map { it.exerciseName }.distinct()
    var exercise by remember(names) { mutableStateOf(names.firstOrNull().orEmpty()) }
    var choose by remember { mutableStateOf(false) }
    var period by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    val interval=listOf(3L,6L,12L)[period]
    val since=today.minusMonths(interval).toString()
    val values=all.filter { it.exerciseName==exercise && it.date>=since }
    val points=ProgressAnalytics.exercise1RMHistory(values,"kg")
    val weekWeights=weights.distinctBy { it.date }.filter { it.date in today.minusDays(6).toString()..today.toString() }.sortedBy { it.date }
    if(choose) AlertDialog(onDismissRequest={choose=false},title={Text("Übung auswählen")},text={
        LazyColumn(Modifier.heightIn(max=380.dp)) {
            items(names) { name -> Text(name,Modifier.fillMaxWidth().clickable { exercise=name;choose=false }.padding(vertical=14.dp)) }
        }
    },confirmButton={TextButton(onClick={choose=false}){Text("Schließen")}})
    McCard {
        Column(Modifier.fillMaxWidth().padding(17.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Kicker("Diese Woche  ·  $days/${schedule.trainingDays.size} Trainingstage",AccentGreen)
            Text("${done.values.sum()} / $goal Sätze",fontWeight=FontWeight.Bold,fontSize=26.sp)
            McXpBar(done.values.sum().toFloat()/goal.coerceAtLeast(1),AccentGreen,height=8.dp,segments=10)
            val groups=(targets.keys+done.keys).toList()
            groups.take(if(expanded) groups.size else 5).forEach { group ->
                val n=done[group] ?: 0
                val max=targets[group] ?: 0
                val pct=(n.toFloat()/max.coerceAtLeast(1)).coerceIn(0f,1f)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(group,Modifier.weight(1.35f),style=MaterialTheme.typography.bodyMedium)
                    Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                        repeat(8) { i ->
                            Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(3.dp))
                                .background(if(i<(8*pct).roundToInt()) (if(n>=max) AccentGreen else AccentBlue) else SurfaceAlt))
                        }
                    }
                    Text("$n/$max",Modifier.width(56.dp),textAlign=androidx.compose.ui.text.style.TextAlign.End,
                        style=MaterialTheme.typography.labelLarge)
                }
            }
            if(groups.size>5) TextButton(onClick={expanded=!expanded}) { Text(if(expanded) "Weniger anzeigen" else "Alle Muskelgruppen") }
        }
    }
    Spacer(Modifier.height(14.dp))
    McCard {
        Column(Modifier.fillMaxWidth().padding(17.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Kicker("Kraftentwicklung",AccentGreen)
            if(names.isEmpty()) Text("Nach dem ersten Satz siehst du hier deine Bestwerte.")
            else {
                TextButton(onClick={choose=true}) { Text("$exercise  ▾",style=MaterialTheme.typography.titleMedium) }
                ApexSegmentedControl(listOf("3 Monate","6 Monate","1 Jahr"),period,{period=it})
                if(points.isEmpty()) Text("Keine Sätze in diesem Zeitraum.")
                else {
                    Text("Geschätztes 1RM · kg",style=MaterialTheme.typography.bodyMedium,color=MutedText)
                    ApexLineChart(values=points.map { it.estimated1RM },labels=points.map { it.date.takeLast(5) },
                        lineColor=AccentGreen,unitSuffix="kg")
                    val volume=values.groupBy { it.sessionId.ifBlank { it.date } }.values.maxOf { sets ->
                        sets.sumOf { ProgressiveOverloadEngine.convertWeight(it.weight,it.unit,"kg").toDouble()*it.reps }
                    }
                    Text("Rekorde im Zeitraum",fontWeight=FontWeight.Bold)
                    Text("${compact(points.maxOf { it.topWeight })} kg  ·  ${values.maxOf { it.reps }} Wdh.  ·  ${volume.roundToInt()} kg Volumen")
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    McCard {
        Column(Modifier.fillMaxWidth().padding(17.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Kicker("Körpergewicht  ·  7 Tage",AccentBlue)
            if(weekWeights.isEmpty()) Text("Trage unter Heute dein Gewicht ein.")
            else {
                Text("Ø %.1f kg".format(weekWeights.map { it.weightKg }.average()),style=MaterialTheme.typography.titleLarge)
                ApexLineChart(values=weekWeights.map { it.weightKg },labels=weekWeights.map { it.date.takeLast(5) },lineColor=AccentBlue,unitSuffix="kg")
            }
        }
    }
}
