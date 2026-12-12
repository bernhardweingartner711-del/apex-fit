package com.apexfit.app.domain

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.apexfit.app.MainActivity
import com.apexfit.app.R
import com.apexfit.app.data.WorkoutTemplateEntity
import com.apexfit.app.timer.WorkoutReminderReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class SplitScheduleSuggestion(
    val id: String,
    val title: String,
    val daysOfWeek: Set<Int>,
    val badge: String,
    val reason: String
)

data class WorkoutScheduleConfig(
    val trainingDays: Set<Int> = setOf(1, 2, 4, 5),
    val eveningReminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0
) {
    fun formattedTime(): String = "%02d:%02d".format(reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))

    fun daysSummary(): String {
        if (trainingDays.isEmpty()) return "Keine Tage gewählt"
        val labels = mapOf(1 to "Mo", 2 to "Di", 3 to "Mi", 4 to "Do", 5 to "Fr", 6 to "Sa", 7 to "So")
        return trainingDays.sorted().mapNotNull { labels[it] }.joinToString(" · ")
    }
}

object WorkoutScheduleManager {
    private const val PREFS_NAME = "apex_workout_schedule_v415"
    private const val KEY_DAYS = "training_days_csv"
    private const val KEY_REMINDER_ENABLED = "evening_reminder_enabled"
    private const val KEY_REMINDER_HOUR = "evening_reminder_hour"
    private const val KEY_REMINDER_MINUTE = "evening_reminder_minute"
    private const val KEY_INITIALIZED = "schedule_initialized"

    const val CHANNEL_ID = "apex_workout_evening_reminders"
    const val ACTION_EVENING_REMINDER = "com.apexfit.app.ACTION_WORKOUT_EVENING_REMINDER"
    private const val ALARM_REQUEST_CODE = 41501
    private const val NOTIF_ID = 41502

    private val _scheduleState = MutableStateFlow(WorkoutScheduleConfig())
    val scheduleState: StateFlow<WorkoutScheduleConfig> = _scheduleState.asStateFlow()

    private val dayLabelsShort = mapOf(1 to "Mo", 2 to "Di", 3 to "Mi", 4 to "Do", 5 to "Fr", 6 to "Sa", 7 to "So")
    private val dayLabelsFull = mapOf(
        1 to "Montag", 2 to "Dienstag", 3 to "Mittwoch",
        4 to "Donnerstag", 5 to "Freitag", 6 to "Samstag", 7 to "Sonntag"
    )

    fun dayShortName(dayOfWeek: Int): String = dayLabelsShort[dayOfWeek] ?: "?"
    fun dayFullName(dayOfWeek: Int): String = dayLabelsFull[dayOfWeek] ?: "Tag"

    fun init(context: Context, defaultSplitCode: String = "UL_4X") {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_INITIALIZED, false)) {
            val defaultDays = suggestedSchedulesForSplit(defaultSplitCode).firstOrNull()?.daysOfWeek ?: setOf(1, 2, 4, 5)
            saveConfig(context, WorkoutScheduleConfig(trainingDays = defaultDays, eveningReminderEnabled = true, reminderHour = 20, reminderMinute = 0))
        } else {
            val loaded = loadFromPrefs(context)
            _scheduleState.value = loaded
            scheduleNextEveningAlarm(context, loaded)
        }
    }

    private fun loadFromPrefs(context: Context): WorkoutScheduleConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val csv = prefs.getString(KEY_DAYS, "1,2,4,5").orEmpty()
        val parsedDays = csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
        return WorkoutScheduleConfig(
            trainingDays = parsedDays,
            eveningReminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 20).coerceIn(0, 23),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59)
        )
    }

    fun saveConfig(context: Context, config: WorkoutScheduleConfig) {
        val clean = config.copy(
            trainingDays = config.trainingDays.filter { it in 1..7 }.toSet(),
            reminderHour = config.reminderHour.coerceIn(0, 23),
            reminderMinute = config.reminderMinute.coerceIn(0, 59)
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_DAYS, clean.trainingDays.sorted().joinToString(","))
            .putBoolean(KEY_REMINDER_ENABLED, clean.eveningReminderEnabled)
            .putInt(KEY_REMINDER_HOUR, clean.reminderHour)
            .putInt(KEY_REMINDER_MINUTE, clean.reminderMinute)
            .apply()

        _scheduleState.value = clean
        scheduleNextEveningAlarm(context, clean)
    }

    fun useSuggestedDays(context: Context, split: String) {
        val recommended = suggestedSchedulesForSplit(split).first()
        saveConfig(context,scheduleState.value.copy(trainingDays=recommended.daysOfWeek))
    }

    fun suggestedSchedulesForSplit(splitCode: String): List<SplitScheduleSuggestion> {
        return when (SplitPresetCatalog.findByCode(splitCode).daysPerWeek) {
            2 -> listOf(
                SplitScheduleSuggestion("2d_mo_do", "Mo · Do", setOf(1, 4), "Empfohlen", "72–96 Std. Regeneration zwischen beiden Ganzkörper-Einheiten."),
                SplitScheduleSuggestion("2d_di_fr", "Di · Fr", setOf(2, 5), "Alternative", "Gleichmäßiger Abstand unter der Woche, Wochenende frei."),
                SplitScheduleSuggestion("2d_mi_sa", "Mi · Sa", setOf(3, 6), "Wochenende", "Ideal bei vollem Wochenstart – zweite Einheit entspannt am Samstag.")
            )
            3 -> listOf(
                SplitScheduleSuggestion("3d_mo_mi_fr", "Mo · Mi · Fr", setOf(1, 3, 5), "Empfohlen", "Klassischer 48h-Rhythmus mit freiem Wochenende."),
                SplitScheduleSuggestion("3d_di_do_sa", "Di · Do · Sa", setOf(2, 4, 6), "Beliebt", "Kein Montags-Trubel im Gym, trotzdem immer 1 Pausentag dazwischen."),
                SplitScheduleSuggestion("3d_mo_do_sa", "Mo · Do · Sa", setOf(1, 4, 6), "Mehr Erholung", "Extra Regeneration nach der ersten schweren Einheit der Woche.")
            )
            4 -> listOf(
                SplitScheduleSuggestion("4d_mo_di_do_fr", "Mo · Di · Do · Fr", setOf(1, 2, 4, 5), "Empfohlen", "Perfekt für Ober/Unter: 2 Tage Training, Mittwoch frei, Wochenende frei."),
                SplitScheduleSuggestion("4d_mo_mi_fr_sa", "Mo · Mi · Fr · Sa", setOf(1, 3, 5, 6), "Max. Erholung", "Fast immer 1 Pausentag zwischen den Einheiten für volle Kraft."),
                SplitScheduleSuggestion("4d_di_mi_fr_sa", "Di · Mi · Fr · Sa", setOf(2, 3, 5, 6), "Ohne Montag", "Umgeht volle Studios am Montag und lässt den Sonntag frei.")
            )
            5 -> listOf(
                SplitScheduleSuggestion("5d_mo_di_mi_fr_sa", "Mo · Di · Mi · Fr · Sa", setOf(1, 2, 3, 5, 6), "Empfohlen", "Erst Push/Pull/Legs, Donnerstag Pause, dann frisch in Ober/Unter."),
                SplitScheduleSuggestion("5d_mo_di_do_fr_sa", "Mo · Di · Do · Fr · Sa", setOf(1, 2, 4, 5, 6), "2× Pause", "Mittwoch & Sonntag frei – verhindert Ermüdung zur Wochenmitte.")
            )
            else -> listOf(
                SplitScheduleSuggestion("6d_mo_sa", "Mo · Di · Mi · Do · Fr · Sa", setOf(1, 2, 3, 4, 5, 6), "Empfohlen", "6 Trainingstage mit festem Rest Day am Sonntag."),
                SplitScheduleSuggestion("6d_di_so", "Di · Mi · Do · Fr · Sa · So", setOf(2, 3, 4, 5, 6, 7), "Montag frei", "Entspannter Start in die Woche mit Pausentag am Montag.")
            )
        }
    }

    fun assignedDayForWeekday(
        weekday: Int,
        config: WorkoutScheduleConfig,
        splitDays: List<Pair<String, String>>
    ): Pair<String, String>? {
        if (weekday !in config.trainingDays || splitDays.isEmpty()) return null
        val slotIndex = config.trainingDays.sorted().indexOf(weekday)
        if (slotIndex < 0) return null
        return splitDays[slotIndex % splitDays.size]
    }

    fun nextScheduledTraining(
        fromDate: LocalDate,
        config: WorkoutScheduleConfig,
        splitDays: List<Pair<String, String>>
    ): Triple<LocalDate, Pair<String, String>, Boolean>? {
        if (config.trainingDays.isEmpty() || splitDays.isEmpty()) return null
        for (offset in 0..7) {
            val candidateDate = fromDate.plusDays(offset.toLong())
            val assigned = assignedDayForWeekday(candidateDate.dayOfWeek.value, config, splitDays)
            if (assigned != null) return Triple(candidateDate, assigned, offset == 0)
        }
        return null
    }

    fun computeNextEveningTrigger(now: LocalDateTime, config: WorkoutScheduleConfig): LocalDateTime? {
        if (!config.eveningReminderEnabled || config.trainingDays.isEmpty()) return null
        var best: LocalDateTime? = null
        for (trainingWd in config.trainingDays) {
            val eveningWd = if (trainingWd == 1) 7 else trainingWd - 1
            val targetDow = DayOfWeek.of(eveningWd)
            var candidateDate = now.toLocalDate()
            while (candidateDate.dayOfWeek != targetDow) {
                candidateDate = candidateDate.plusDays(1)
            }
            var candidateDt = candidateDate.atTime(config.reminderHour, config.reminderMinute, 0)
            if (!candidateDt.isAfter(now.plusSeconds(5))) {
                candidateDt = candidateDt.plusWeeks(1)
            }
            if (best == null || candidateDt.isBefore(best)) best = candidateDt
        }
        return best
    }

    fun scheduleNextEveningAlarm(context: Context, config: WorkoutScheduleConfig = loadFromPrefs(context)) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WorkoutReminderReceiver::class.java).apply { action = ACTION_EVENING_REMINDER }
        val pending = PendingIntent.getBroadcast(
            context, ALARM_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)

        val nextTrigger = computeNextEveningTrigger(LocalDateTime.now(), config) ?: return
        val triggerMillis = nextTrigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            }
        }.onFailure {
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending) }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(CHANNEL_ID, "Trainings-Erinnerung (Abend zuvor)", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Erinnert dich am Vorabend an dein geplantes Training."
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun showEveningReminderNotification(
        context: Context,
        activeSplitCode: String,
        splitTemplates: List<WorkoutTemplateEntity>,
        isTest: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val config = loadFromPrefs(context)
        val splitInfo = SplitPresetCatalog.findByCode(activeSplitCode)
        val days = splitTemplates.filter { it.splitType == activeSplitCode }
            .map { it.dayCode to it.dayTitle }.distinct().sortedBy { it.first }

        val tomorrow = LocalDate.now().plusDays(1)
        val tomorrowWd = tomorrow.dayOfWeek.value
        val tomorrowAssigned = assignedDayForWeekday(tomorrowWd, config, days)

        val (title, body) = if (tomorrowAssigned != null) {
            val dayExercises = splitTemplates.filter { it.splitType == activeSplitCode && it.dayCode == tomorrowAssigned.first }
            val totalSets = dayExercises.sumOf { it.targetSets }
            val firstEx = dayExercises.take(2).joinToString(", ") { it.exerciseName }
            val prefix = if (isTest) "Test · " else ""
            "${prefix}Morgen (${dayFullName(tomorrowWd)}): ${tomorrowAssigned.second}" to
                "${dayExercises.size} Übungen · $totalSets Sätze (${firstEx.ifBlank { splitInfo.title }}). Bereit für morgen!"
        } else {
            val next = nextScheduledTraining(LocalDate.now(), config, days)
            if (next != null) {
                val (nextDate, nextDayPair, isToday) = next
                val whenLabel = if (isToday) "Heute" else dayFullName(nextDate.dayOfWeek.value)
                "Trainings-Erinnerung · ${splitInfo.title}" to
                    "Nächste Einheit am $whenLabel: ${nextDayPair.second} (Erinnerung immer am Vorabend um ${config.formattedTime()} Uhr)."
            } else {
                "Trainings-Erinnerung · APEX FIT" to "Dein Split (${splitInfo.title}) ist aktiv – wähle deine Trainingstage in der App."
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context, 41503, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_apex_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
    }
}
