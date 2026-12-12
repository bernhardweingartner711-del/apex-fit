package com.apexfit.app.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apexfit.app.data.ApexDatabase
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        if (action == Intent.ACTION_BOOT_COMPLETED) {
            WorkoutScheduleManager.scheduleNextEveningAlarm(context)
            return
        }
        if (action != WorkoutScheduleManager.ACTION_EVENING_REMINDER) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = ApexDatabase.getInstance(context).dao()
                val profile = dao.observeProfile().first()
                val splitCode = profile?.activeSplit ?: "UL_4X"
                var templates = dao.observeTemplates().first()
                if (templates.none { it.splitType == splitCode }) {
                    val extra = SplitPresetCatalog.templatesForSplit(splitCode)
                    if (extra.isNotEmpty()) {
                        dao.insertTemplates(extra)
                        templates = dao.observeTemplates().first()
                    }
                }
                WorkoutScheduleManager.showEveningReminderNotification(
                    context = context,
                    activeSplitCode = splitCode,
                    splitTemplates = templates,
                    isTest = false
                )
            } finally {
                WorkoutScheduleManager.scheduleNextEveningAlarm(context)
                pendingResult.finish()
            }
        }
    }
}
