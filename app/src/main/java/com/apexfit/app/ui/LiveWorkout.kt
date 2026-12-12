package com.apexfit.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexfit.app.data.*
import com.apexfit.app.domain.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ArrangeDialog(rows:List<WorkoutTemplateEntity>, onDismiss:()->Unit, onSave:(List<WorkoutTemplateEntity>)->Unit) {
    var draft by remember { mutableStateOf(rows) }
    var pairing by remember { mutableStateOf<Long?>(null) }
    val height = with(LocalDensity.current) { 68.dp.toPx() }
    var target by remember { mutableIntStateOf(-1) }
    fun move(a:Int,b:Int) {
        if (a in draft.indices && b in draft.indices && a!=b)
            draft = draft.toMutableList().apply { add(b,removeAt(a)) }
    }
    AlertDialog(onDismissRequest=onDismiss,containerColor=CardBg,title={ Text("Reihenfolge & Supersätze") },text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(if(pairing==null) "Griff halten und ziehen. Tippe auf die Kette, um zwei Übungen zu verbinden oder zu trennen."
                else "Zweite Übung auswählen",style=MaterialTheme.typography.bodyMedium,color=AccentGreen)
            LazyColumn(Modifier.heightIn(max=420.dp)) {
                items(draft, key={it.id}) { row ->
                    val idx=draft.indexOf(row)
                    val mate=WorkoutRules.partner(draft,row)
                    Row(Modifier.fillMaxWidth().height(68.dp).background(if(target==idx || pairing==row.id) SurfaceAlt else Color.Transparent),
                        verticalAlignment=Alignment.CenterVertically) {
                        Icon(Icons.Default.DragHandle,"Zum Verschieben halten",
                            Modifier.size(36.dp).pointerInput(row.id,idx,height) {
                                var dy=0f
                                detectDragGesturesAfterLongPress(
                                    onDragStart={ dy=0f; target=idx },
                                    onDragEnd={ move(idx,target); target=-1 },
                                    onDragCancel={ target=-1 },
                                    onDrag={ change, delta ->
                                        change.consume(); dy+=delta.y
                                        target=(idx+(dy/height).roundToInt()).coerceIn(draft.indices)
                                    })
                            },tint=MutedText)
                        Column(Modifier.weight(1f)) {
                            Text(row.exerciseName,maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelLarge)
                            if(mate!=null) Text("Mit Übung ${draft.indexOf(mate)+1}",color=AccentGreen,style=MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick={
                            val start=pairing
                            when {
                                start==row.id -> pairing=null
                                start!=null -> { draft=WorkoutRules.pair(draft,start,row.id); pairing=null }
                                mate!=null -> draft=WorkoutRules.pair(draft,row.id,0L)
                                else -> pairing=row.id
                            }
                        }) { Icon(Icons.Default.Link,"Supersatz",tint=if(mate!=null || pairing!=null) AccentGreen else MutedText) }
                    }
                }
            }
        }
    },confirmButton={ Button(onClick={ onSave(draft.mapIndexed { i,r -> r.copy(orderIndex=i+1) }) }, enabled=pairing==null) { Text("Speichern") } },
        dismissButton={ TextButton(onClick=onDismiss) { Text("Abbrechen") } })
}

@Composable
private fun Counter(label:String, value:String, modifier:Modifier, step:Float, max:Float, update:(String)->Unit) {
    fun adjust(delta:Float) {
        val n=value.replace(',','.').toFloatOrNull() ?: 0f
        update(compact((n+delta).coerceIn(0f,max)))
    }
    Column(modifier,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(value,update,label={Text(label)},singleLine=true,
            textStyle=MaterialTheme.typography.titleLarge.copy(fontSize=19.sp),
            keyboardOptions=KeyboardOptions(keyboardType=if(label=="kg" || label=="lbs") KeyboardType.Decimal else KeyboardType.Number),
            shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            IconButton(onClick={adjust(-step)}, modifier=Modifier.weight(1f)) { Icon(Icons.Default.Remove,"$label reduzieren") }
            IconButton(onClick={adjust(step)}, modifier=Modifier.weight(1f)) { Icon(Icons.Default.Add,"$label erhöhen") }
        }
    }
}

@Composable
fun LiveWorkout(vm:ApexViewModel, session:Session, all:List<WorkoutSetEntity>, catalog:List<ExerciseCatalogEntity>,
                timer:RestTimerState, edit:(WorkoutSetEntity)->Unit, info:(WorkoutTemplateEntity)->Unit,
                warm:(WorkoutTemplateEntity,Float)->Unit) {
    val plan=remember(session.plan) { session.rows() }
    val ex=plan[session.cursor]
    val store=vm.training
    val busy by store.busy.collectAsState()
    val logged=all.filter { it.sessionId==session.id }
    val current=logged.filter { it.templateId==ex.id }.sortedBy { it.setNumber }
    val history=all.filter { it.sessionId!=session.id && it.exerciseName==ex.exerciseName }
    val prev=history.firstOrNull()
    val last=history.filter { if(prev?.sessionId.isNullOrEmpty()) it.date==prev?.date else it.sessionId==prev?.sessionId }.sortedBy { it.setNumber }
    val advice=remember(ex,history) { ProgressiveOverloadEngine.evaluate(ex,history) }
    val goal=plan.sumOf { it.targetSets }
    val paired=WorkoutRules.partner(plan,ex)
    val finished=logged.size>=goal
    val complete=current.size>=ex.targetSets
    val index=current.size
    val previousWeight=last.getOrNull(index)?.let { ProgressiveOverloadEngine.convertWeight(it.weight,it.unit,ex.unit) }
    val suggested=current.lastOrNull()?.weight ?: (if(advice.suggestedWeight>0) advice.suggestedWeight else previousWeight)
    var weight by rememberSaveable(session.id,ex.id,ex.exerciseName,index) { mutableStateOf(suggested?.let { compact(it) }.orEmpty()) }
    var reps by rememberSaveable(session.id,ex.id,ex.exerciseName,index) { mutableStateOf(advice.suggestedReps.toString()) }
    var rir by rememberSaveable(session.id,ex.id,ex.exerciseName,index) { mutableStateOf("1") }
    val w=weight.replace(',','.').toFloatOrNull()
    val r=reps.toIntOrNull()
    val effort=rir.toIntOrNull()
    val valid= w!=null && w.isFinite() && w in 0f..3000f && r!=null && r in 1..999 && effort!=null && effort in 0..10
    var confirm by remember { mutableStateOf(false) }
    var switch by remember { mutableStateOf(false) }
    var arrange by remember { mutableStateOf(false) }
    var showList by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    LaunchedEffect(ex.id) { scroll.scrollTo(0) }
    var seconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(session.id) {
        while(true) { seconds=((System.currentTimeMillis()-session.started)/1000).coerceAtLeast(0L); delay(1000) }
    }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},containerColor=CardBg,
        title={Text(if(logged.isEmpty()) "Leeres Training schließen?" else "Training abschließen?")},
        text={Text("${logged.size} von $goal Sätzen  ·  ${elapsed(seconds)}" +
            if(logged.isEmpty()) "\nEs wird kein Training gespeichert." else "\nDeine Sätze bleiben im Verlauf.")},
        confirmButton={Button(onClick={confirm=false;store.finish(session)},enabled=!busy){Text("Beenden")}},
        dismissButton={TextButton(onClick={confirm=false}){Text("Weitertrainieren")}})
    if(arrange) ArrangeDialog(plan,{arrange=false}) { store.arrange(it,session);arrange=false }
    if(switch) {
        var query by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest={switch=false},containerColor=CardBg,title={Text("Nur heute tauschen")},text={
            Column {
                OutlinedTextField(query,{query=it},label={Text("Übung suchen")},singleLine=true)
                LazyColumn(Modifier.heightIn(max=320.dp)) {
                    items(catalog.filter { if(query.isBlank()) it.muscleGroup==ex.muscleGroup else matchesExerciseSearch(it,query) },key={it.id}) { item ->
                        Row(Modifier.fillMaxWidth().clickable { store.swap(session,ex,item); switch=false }.padding(vertical=8.dp),
                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            ExerciseThumbnail(item.name, Modifier.width(72.dp))
                            Text(item.name,Modifier.weight(1f))
                        }
                    }
                }
            }
        },confirmButton={TextButton(onClick={switch=false}){Text("Schließen")}})
    }
    if(showList) AlertDialog(onDismissRequest={showList=false},containerColor=CardBg,title={Text("Übung wählen")},text={
        LazyColumn(Modifier.heightIn(max=400.dp)) {
            items(plan,key={it.id}) { row ->
                val n=logged.count { it.templateId==row.id }
                Row(Modifier.fillMaxWidth().clickable { store.select(session,plan.indexOf(row));showList=false }.padding(vertical=13.dp)) {
                    Text(row.exerciseName,Modifier.weight(1f),color=if(ex.id==row.id) AccentGreen else OnBgColor)
                    Text("$n/${row.targetSets}",color=MutedText)
                }
            }
        }
    },confirmButton={TextButton(onClick={showList=false;arrange=true}){Text("Sortieren & koppeln")}})
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Kicker(session.title.substringAfter(" – "),AccentGreen)
                Text("${elapsed(seconds)}  ·  ${logged.size}/$goal Sätze", style=MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick={confirm=true}) { Text("Beenden",color=OnBgColor) }
        }
        McXpBar(logged.size.toFloat()/goal.coerceAtLeast(1),AccentGreen,height=6.dp,segments=plan.size)
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(vertical=12.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                TextButton(onClick={showList=true}) {
                    Icon(Icons.Default.List,null); Spacer(Modifier.width(6.dp))
                    Text("Übung ${session.cursor+1} von ${plan.size}")
                }
                Spacer(Modifier.weight(1f))
                if(current.isEmpty()) IconButton(onClick={switch=true}){Icon(Icons.Default.SwapHoriz,"Nur heute tauschen")}
                IconButton(onClick={info(ex)}){Icon(Icons.Default.Info,"Ausführung & Verlauf")}
            }
            Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Ausführung ansehen") { info(ex) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExerciseThumbnail(ex.exerciseName, Modifier.width(90.dp))
                Text(ex.exerciseName, Modifier.weight(1f), fontSize = 23.sp, lineHeight = 27.sp,
                    letterSpacing = (-.5).sp, fontWeight = FontWeight.Bold)
            }
            if(paired!=null) Text("Supersatz mit ${paired.exerciseName}",color=AccentBlue)
            if(ex.setupNote.isNotBlank()) Text(ex.setupNote,color=MutedText,style=MaterialTheme.typography.bodyMedium)
            McCard {
                Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Kicker(if(complete) "Geschafft" else "Satz ${index+1} / ${ex.targetSets}   ·   ${ex.repMin}–${ex.repMax} Wdh.",AccentGreen)
                    if(!complete) {
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            Counter(ex.unit,weight,Modifier.weight(1.2f),ex.weightStep,3000f){weight=it}
                            Counter("Wdh.",reps,Modifier.weight(1f),1f,999f){reps=it}
                            Counter("RIR",rir,Modifier.weight(1f),1f,10f){rir=it}
                        }
                        Text(if(weight.isBlank()) "Gewicht eintragen. Für Körpergewicht 0 wählen." else if(!valid) "Werte prüfen · RIR 0 bis 10" else advice.detail,
                            style=MaterialTheme.typography.bodyMedium,color=MutedText)
                    }
                    HorizontalDivider(color=CardBorder)
                    Row {
                        Text("Satz", Modifier.weight(.6f),color=MutedText)
                        Text("Zuletzt",Modifier.weight(1.35f),color=MutedText)
                        Text("Heute",Modifier.weight(1.35f),color=MutedText)
                    }
                    repeat(ex.targetSets) { i ->
                        val set=current.getOrNull(i)
                        val old=last.getOrNull(i)
                        Row(Modifier.fillMaxWidth().clickable(enabled=set!=null){ set?.let(edit) }.padding(vertical=6.dp)) {
                            Text("${i+1}",Modifier.weight(.6f))
                            Text(old?.let { "${compact(ProgressiveOverloadEngine.convertWeight(it.weight,it.unit,ex.unit))} × ${it.reps}" } ?: "–",Modifier.weight(1.35f),color=MutedText)
                            Text(set?.let { "${compact(it.weight)} × ${it.reps}  ✓" } ?: "–",Modifier.weight(1.35f),color=if(set!=null) AccentGreen else MutedText)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                TextButton(onClick={warm(ex,w ?: 0f)},enabled=(w ?: 0f)>0f) { Text("Aufwärmen") }
                TextButton(onClick={store.undo(session)},enabled=logged.isNotEmpty()&&!busy) { Text("Letzten Satz zurück") }
            }
        }
        if(timer.isRunning) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("Pause  ${elapsed(timer.remainingSeconds.toLong())}",Modifier.weight(1f),fontWeight=FontWeight.Bold,color=AccentBlue)
                TextButton(onClick={vm.adjustRestTimer(-15)}){Text("−15")}
                TextButton(onClick={vm.adjustRestTimer(15)}){Text("+15")}
                IconButton(onClick={vm.stopRestTimer()}) {Icon(Icons.Default.SkipNext,"Pause beenden")}
            }
        }
        Button(onClick={
            when {
                finished -> confirm=true
                complete -> showList=true
                valid -> store.add(session,ex,index,w!!,r!!,effort!!)
            }
        }, enabled=!busy && (complete || valid),modifier=Modifier.fillMaxWidth().padding(vertical=8.dp).heightIn(min=56.dp),shape=RoundedCornerShape(18.dp)) {
            Icon(Icons.Default.Check,null)
            Spacer(Modifier.width(9.dp))
            Text(if(finished) "Training abschließen" else if(complete) "Nächste Übung" else "Satz speichern",fontSize=17.sp,fontWeight=FontWeight.Bold)
        }
    }
}
