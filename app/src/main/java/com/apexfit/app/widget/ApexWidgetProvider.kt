package com.apexfit.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.apexfit.app.MainActivity
import com.apexfit.app.R
import com.apexfit.app.data.ApexDatabase
import com.apexfit.app.data.WaterLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ApexWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_ADD_WATER_250 = "com.apexfit.app.ACTION_ADD_WATER_250"
        private const val PREFS_NAME = "apex_widget_snapshot"

        fun saveSnapshotAndRefresh(
            context: Context,
            kcalLeft: Int,
            proteinLeft: Int,
            waterMl: Int,
            waterGoalMl: Int,
            streakDays: Int
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt("kcal_left", kcalLeft)
                .putInt("protein_left", proteinLeft)
                .putInt("water_ml", waterMl)
                .putInt("water_goal_ml", waterGoalMl)
                .putInt("streak_days", streakDays)
                .apply()

            refreshAll(context)
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ApexWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val kcalLeft = prefs.getInt("kcal_left", 2200)
            val proteinLeft = prefs.getInt("protein_left", 170)
            val waterMl = prefs.getInt("water_ml", 0)
            val waterGoalMl = prefs.getInt("water_goal_ml", 3500)
            val streakDays = prefs.getInt("streak_days", 0)

            for (appWidgetId in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_apex)
                val kcalLabel = if (kcalLeft >= 0) "Offen: $kcalLeft kcal" else "Über Ziel: ${-kcalLeft} kcal"
                val protLabel = if (proteinLeft > 0) "Protein offen: ${proteinLeft} g" else "Protein-Ziel erreicht!"
                val waterText = "Wasser: ${"%.2f".format(waterMl / 1000f)} / ${"%.1f".format(waterGoalMl / 1000f)} L"

                views.setTextViewText(R.id.widget_kcal, kcalLabel)
                views.setTextViewText(R.id.widget_protein, protLabel)
                views.setTextViewText(R.id.widget_water_text, waterText)
                views.setTextViewText(R.id.widget_streak, "Glut: ${streakDays}d")

                val openAppIntent = Intent(context, MainActivity::class.java)
                val openAppPi = PendingIntent.getActivity(
                    context, 0, openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

                val addWaterIntent = Intent(context, ApexWidgetProvider::class.java).apply {
                    action = ACTION_ADD_WATER_250
                }
                val addWaterPi = PendingIntent.getBroadcast(
                    context, 1, addWaterIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_water, addWaterPi)

                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_ADD_WATER_250) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = ApexDatabase.getInstance(context).dao()
                    val today = LocalDate.now().toString()
                    dao.insertWater(WaterLogEntity(date = today, amountMl = 250))
                    val allWater = dao.getWaterByDateOnce(today).sumOf { it.amountMl }
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    prefs.edit().putInt("water_ml", allWater).apply()
                    refreshAll(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
