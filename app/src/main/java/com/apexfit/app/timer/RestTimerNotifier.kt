package com.apexfit.app.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.apexfit.app.R

class RestTimerNotifier(private val context: Context) {
    private val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        private const val CHANNEL_RUNNING = "apex_rest_timer_running"
        private const val CHANNEL_DONE = "apex_rest_timer_done"
        private const val NOTIF_ID = 4201
    }

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val runningChannel = NotificationChannel(
                CHANNEL_RUNNING,
                "Pausentimer (Aktiv)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Zeigt den laufenden Satz-Pausentimer am Sperrbildschirm an"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            val doneChannel = NotificationChannel(
                CHANNEL_DONE,
                "Pausentimer (Fertig)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Benachrichtigung & Vibration wenn die Pause vorbei ist"
                enableVibration(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notifManager.createNotificationChannel(runningChannel)
            notifManager.createNotificationChannel(doneChannel)
        }
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showRunning(secondsLeft: Int, exerciseName: String) {
        if (!canPostNotifications()) return
        val min = secondsLeft / 60
        val sec = secondsLeft % 60
        val timeText = "%d:%02d".format(min, sec)

        val notif = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_timer_notif)
            .setContentTitle("Pause läuft: $timeText")
            .setContentText("Nächster Satz: $exerciseName")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        notifManager.notify(NOTIF_ID, notif)
    }

    fun showFinished(exerciseName: String) {
        vibrateDone()
        if (!canPostNotifications()) return
        val notif = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_timer_notif)
            .setContentTitle("Pause vorbei! Weiter geht's")
            .setContentText("Bereit für den nächsten Satz: $exerciseName")
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notifManager.notify(NOTIF_ID, notif)
    }

    fun cancel() {
        notifManager.cancel(NOTIF_ID)
    }

    private fun vibrateDone() {
        runCatching {
            val pattern = longArrayOf(0, 220, 120, 220)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        }
    }
}
