package com.apexfit.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexfit.app.data.*
import com.apexfit.app.domain.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

@Composable
fun ApexMark() {
    Canvas(Modifier.size(29.dp)) {
        val w = size.width
        val h = size.height
        drawPath(Path().apply {
            moveTo(0f,h*.86f); lineTo(w*.43f,h*.11f); lineTo(w*.62f,h*.11f)
            lineTo(w*.21f,h*.86f); close()
        },AccentGreen)
        drawPath(Path().apply {
            moveTo(w*.39f,h*.86f); lineTo(w*.68f,h*.33f); lineTo(w,h*.86f)
            lineTo(w*.78f,h*.86f); lineTo(w*.68f,h*.69f); lineTo(w*.59f,h*.86f); close()
        },AccentGreen)
    }
}

@Composable
fun Kicker(text: String, color: Color = MutedText) {
    Text(text.uppercase(Locale.GERMAN), fontWeight = FontWeight.Bold,
        fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 1.3.sp, color = color)
}

@Composable
fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Kicker(subtitle, AccentGreen)
        Text(title, fontSize = 31.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
    }
}

@Composable
fun SessionBanner(tag: String, title: String, description: String, action: String, onClick: () -> Unit) {
    val ink = Color(0xFF101511)
    val color = AccentGreen
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Brush.linearGradient(listOf(color, lerp(color, Color.White, .2f), color)))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // A contour map made from the same twin peaks as the wordmark.
            repeat(25) { i ->
                val x = w * (.50f + i*.019f)
                val y = h * (.02f + i*.025f)
                val ridge = Path().apply {
                    moveTo(x-w*.18f, h*1.1f)
                    cubicTo(x-w*.1f,y+h*.68f,x+w*.12f,y+h*.63f,x+w*.17f,y+h*.32f)
                    cubicTo(x+w*.24f,y-h*.09f,x+w*.30f,y+h*.35f,x+w*.43f,y-h*.16f)
                    lineTo(w*1.35f,-h*.2f)
                }
                drawPath(ridge, ink.copy(alpha=.14f),style=Stroke(width=1.dp.toPx()))
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Kicker(tag, ink.copy(alpha=.76f))
            Text(title.substringAfter(" – "), fontSize=30.sp, lineHeight=34.sp,
                fontWeight=FontWeight.Black, color=ink, letterSpacing=(-1).sp)
            Text(description, color=ink.copy(alpha=.82f), style=MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(7.dp))
            Button(onClick=onClick, colors=ButtonDefaults.buttonColors(containerColor=ink, contentColor=Color.White),
                modifier=Modifier.heightIn(min=50.dp), contentPadding=PaddingValues(horizontal=18.dp)) {
                Icon(Icons.Default.PlayArrow,null,Modifier.size(21.dp))
                Spacer(Modifier.width(6.dp))
                Text(action, fontWeight=FontWeight.Bold, fontSize=15.sp)
            }
        }
    }
}

@Composable
fun DayStrip(today: LocalDate, days: Set<Int>, recorded: Set<String>, onCalendar: () -> Unit) {
    val monday = today.minusDays(today.dayOfWeek.value - 1L)
    Row(Modifier.fillMaxWidth().clickable(onClick = onCalendar),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        repeat(7) { i ->
            val day = monday.plusDays(i.toLong())
            val current = today == day
            val done = day.toString() in recorded
            Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                .background(if (current) SurfaceAlt else Color.Transparent).padding(vertical=7.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(listOf("Mo","Di","Mi","Do","Fr","Sa","So")[i],color=if(current) AccentGreen else MutedText,style=MaterialTheme.typography.bodySmall)
                Text(day.dayOfMonth.toString(),fontWeight=FontWeight.Bold, color=if(current) AccentGreen else OnBgColor)
                if (done) Icon(Icons.Default.Check,"Trainiert",Modifier.size(12.dp),tint=AccentGreen)
                else Box(Modifier.height(12.dp), contentAlignment=Alignment.Center) {
                    Box(Modifier.size(5.dp).background(if(i+1 in days) AccentBlue else Color.Transparent,CircleShape))
                }
            }
        }
    }
}

@Composable
fun MacroPanel(profile: UserProfileEntity, logs: List<FoodLogEntity>, onClick: (() -> Unit)? = null) {
    val calories = logs.sumOf { it.calories }
    val left = profile.targetCalories - calories
    val pct = (calories.toFloat()/profile.targetCalories.coerceAtLeast(1)).coerceIn(0f,1f)
    val protein = logs.sumOf { it.protein.toDouble() }.roundToInt()
    val carbs = logs.sumOf { it.carbs.toDouble() }.roundToInt()
    val fat = logs.sumOf { it.fat.toDouble() }.roundToInt()
    McCard(modifier = Modifier.fillMaxWidth().then(if (onClick!=null) Modifier.clickable { onClick() } else Modifier)) {
        Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(20.dp)) {
            Box(Modifier.size(112.dp),contentAlignment=Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val stroke = Stroke(width=8.dp.toPx(),cap=StrokeCap.Round)
                    drawArc(SurfaceAlt,135f,270f,false,style=stroke)
                    drawArc(if(left<0) AccentAmber else AccentGreen,135f,270f*pct,false,style=stroke)
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(abs(left).toString(),fontWeight=FontWeight.ExtraBold,fontSize=24.sp,letterSpacing=(-.6).sp)
                    Text(if (left<0) "kcal drüber" else "kcal übrig",color=MutedText,style=MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                @Composable fun Macro(name:String,value:Int,goal:Int,tint:Color) {
                    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                            Text(name,style=MaterialTheme.typography.bodySmall,modifier=Modifier.weight(1f))
                            Text("$value / $goal g",style=MaterialTheme.typography.bodySmall,color=MutedText)
                        }
                        McXpBar(value.toFloat()/goal.coerceAtLeast(1), tint, height=5.dp)
                    }
                }
                Macro("Protein", protein,profile.targetProtein,AccentGreen)
                Macro("Carbs",carbs,profile.targetCarbs,AccentBlue)
                Macro("Fett",fat,profile.targetFat,AccentAmber)
            }
        }
        HorizontalDivider(color=CardBorder)
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("$calories von ${profile.targetCalories} kcal", Modifier.weight(1f), style=MaterialTheme.typography.labelLarge)
            if(onClick!=null) Icon(Icons.Default.AddCircle,"Essen eintragen",tint=AccentGreen)
        }
    }
}

@Composable
fun SmallStat(modifier: Modifier,title:String,value:String,caption:String,progress:Float?,onClick:()->Unit) {
    McCard(modifier.clickable(onClick=onClick)) {
        Column(Modifier.fillMaxWidth().padding(15.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Kicker(title)
            Text(value,fontWeight=FontWeight.Bold,fontSize=22.sp,letterSpacing=(-.5).sp)
            Text(caption,color=MutedText,style=MaterialTheme.typography.bodySmall)
            if(progress!=null) McXpBar(progress,AccentBlue,height=4.dp)
        }
    }
}

fun shortDate(date:LocalDate) = date.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM",Locale.GERMAN))
fun compact(value:Float) = if(value % 1f == 0f) value.toInt().toString() else value.toString().replace('.',',')
fun elapsed(seconds:Long) = if(seconds>=3600) "%d:%02d:%02d".format(seconds/3600,seconds/60%60,seconds%60)
    else "%02d:%02d".format(seconds/60,seconds%60)
