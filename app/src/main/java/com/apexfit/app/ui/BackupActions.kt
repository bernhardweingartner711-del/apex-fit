package com.apexfit.app.ui

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.apexfit.app.data.ApexDatabase
import com.apexfit.app.domain.WorkoutScheduleManager
import com.apexfit.app.domain.WorkoutScheduleConfig
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private val tables = listOf("user_profile","exercise_catalog","workout_templates","workout_sets","sessions",
    "food_logs","saved_foods","combo_meals","recipes","shopping_items","water_logs","caffeine_logs",
    "weight_logs","supplement_items","supplement_checks","cardio_logs","day_exceptions")

private fun crypt(payload:ByteArray,password:String,write:Boolean):ByteArray {
    val random=SecureRandom()
    val salt=if(write) ByteArray(16).also { random.nextBytes(it) } else payload.copyOfRange(0,16)
    val nonce=if(write) ByteArray(12).also { random.nextBytes(it) } else payload.copyOfRange(16,28)
    val spec=PBEKeySpec(password.toCharArray(),salt,210000,256)
    val key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
    spec.clearPassword()
    val cipher=Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(if(write) Cipher.ENCRYPT_MODE else Cipher.DECRYPT_MODE, SecretKeySpec(key.encoded,"AES"),GCMParameterSpec(128,nonce))
    return if(write) salt+nonce+cipher.doFinal(payload) else cipher.doFinal(payload,28,payload.size-28)
}

private suspend fun transfer(context:Context,uri:Uri,password:String,write:Boolean) = withContext(Dispatchers.IO) {
    val database=ApexDatabase.getInstance(context)
    val resolver=context.contentResolver
    if(write) {
        val root=JSONObject().put("schema","apex-4")
        val cfg=WorkoutScheduleManager.scheduleState.value
        root.put("days",JSONArray(cfg.trainingDays.toList())).put("alarm",cfg.eveningReminderEnabled)
            .put("hour",cfg.reminderHour).put("minute",cfg.reminderMinute)
        database.withTransaction {
            check(database.dao().activeNow()==null)
            val sql=database.openHelper.writableDatabase
            for (name in tables) {
                val rows=JSONArray()
                sql.query("SELECT * FROM $name").use { c ->
                    while(c.moveToNext()) {
                        val row=JSONObject()
                        for (i in 0 until c.columnCount) row.put(c.getColumnName(i), when(c.getType(i)){
                            Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                            Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                            Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                            else -> c.getString(i)
                        })
                        rows.put(row)
                    }
                }
                root.put(name,rows)
            }
        }
        val payload=root.toString().toByteArray()
        require(payload.size<=24_000_000)
        val data=crypt(payload,password,true)
        checkNotNull(resolver.openOutputStream(uri,"wt")).use { it.write(data) }
    } else {
        val bytes=ByteArrayOutputStream()
        checkNotNull(resolver.openInputStream(uri)).use { input ->
            val buf=ByteArray(8192)
            while(true) {
                val n=input.read(buf)
                if(n<0) break
                require(bytes.size()+n<=24_000_044)
                bytes.write(buf,0,n)
            }
        }
        val root=JSONObject(String(crypt(bytes.toByteArray(),password,false),Charsets.UTF_8))
        check(root.getString("schema")=="apex-4" && root.getJSONArray("user_profile").length()==1)
        val days=root.getJSONArray("days")
        val cfg=WorkoutScheduleConfig(List(days.length()) { days.getInt(it) }.toSet(),root.getBoolean("alarm"),
            root.getInt("hour"),root.getInt("minute"))
        database.withTransaction {
            check(database.dao().activeNow()==null)
            val sql=database.openHelper.writableDatabase
            for (name in tables) {
                val cols=sql.query("SELECT * FROM $name LIMIT 0").use { it.columnNames.toList() }
                val rows=root.getJSONArray(name)
                sql.execSQL("DELETE FROM $name")
                repeat(rows.length()) { i ->
                    val row=rows.getJSONObject(i)
                    val content=ContentValues()
                    for (col in cols) {
                        val value=row.get(col)
                        when(value) {
                            JSONObject.NULL -> content.putNull(col)
                            is Int -> content.put(col,value)
                            is Long -> content.put(col,value)
                            is Double -> content.put(col,value)
                            is String -> content.put(col,value)
                            else -> error("Feldtyp")
                        }
                    }
                    check(sql.insert(name,SQLiteDatabase.CONFLICT_ABORT,content)!=-1L)
                }
            }
            check(database.dao().activeNow()==null)
        }
        WorkoutScheduleManager.saveConfig(context,cfg)
    }
}

@Composable
fun BackupActions() {
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    fun run(uri:Uri?,writing:Boolean) {
        if(uri==null) return
        val key=password
        password=""
        mode=0
        busy=true
        scope.launch {
            try {
                transfer(ctx,uri,key,writing)
                note=if(writing) "Sicherung gespeichert" else "Daten wiederhergestellt"
            } catch(_:Exception) {
                note="Fehlgeschlagen. Training beenden, Datei und Passwort prüfen."
            } finally { busy=false }
        }
    }
    val create=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { run(it,true) }
    val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { run(it,false) }
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick={mode=1},enabled=!busy,modifier=Modifier.weight(1f)){Text("Sichern")}
        OutlinedButton(onClick={mode=2},enabled=!busy,modifier=Modifier.weight(1f)){Text("Einspielen")}
    }
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(note.isNotBlank()) Text(note,color=AccentGreen,style=MaterialTheme.typography.bodySmall)
    if(mode!=0) AlertDialog(onDismissRequest={mode=0;password=""},containerColor=CardBg,
        title={Text(if(mode==1) "Verschlüsselt sichern" else "Daten ersetzen?")},
        text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(if(mode==1) "Sichert Profil, Wochenplan, Training und Ernährung. Fotos, App-Schlüssel und Geräteeinstellungen bleiben auf diesem Gerät. Passwort gut aufbewahren."
                else "Die Sicherung ersetzt Profil, Wochenplan und alle lokalen Protokolle. Sichere vorher deine aktuellen Daten.")
            OutlinedTextField(password,{password=it},label={Text("Passwort · mind. 10 Zeichen")},singleLine=true,visualTransformation=PasswordVisualTransformation())
        }},
        confirmButton={ Button(onClick={
            if(mode==1) create.launch("ApexFit-${LocalDate.now()}.apex") else open.launch(arrayOf("*/*"))
        },enabled=password.length>=10) {Text(if(mode==1) "Sichern" else "Datei wählen und ersetzen")} },
        dismissButton={TextButton(onClick={mode=0;password=""}) {Text("Abbrechen")}})
}
