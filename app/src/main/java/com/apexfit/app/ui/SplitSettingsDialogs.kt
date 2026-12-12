package com.apexfit.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.apexfit.app.BuildConfig
import com.apexfit.app.data.WorkoutTemplateEntity
import com.apexfit.app.domain.SplitOption
import com.apexfit.app.domain.SplitPresetCatalog
import com.apexfit.app.domain.WorkoutScheduleConfig
import com.apexfit.app.domain.WorkoutScheduleManager

@Composable
fun SplitPickerDialog(
    currentSplitCode: String,
    title: String = "Trainings-Split wählen",
    subtitle: String = "Wähle aus 2 bis 6 Trainingstagen – deine gespeicherten Trainingsdaten bleiben komplett erhalten.",
    confirmLabel: String = "Split übernehmen",
    dismissLabel: String = "Abbrechen",
    onSelectSplit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDaysFilter by remember { mutableIntStateOf(0) }
    var chosenCode by remember(currentSplitCode) { mutableStateOf(currentSplitCode) }

    val visibleSplits: List<SplitOption> = remember(selectedDaysFilter) {
        if (selectedDaysFilter == 0) SplitPresetCatalog.allSplits
        else SplitPresetCatalog.allSplits.filter { it.daysPerWeek == selectedDaysFilter }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = CardBg,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("TRAININGSPLAN", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnBgColor)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SplitPresetCatalog.dayFilterOptions) { d ->
                        ApexPillChip(
                            label = if (d == 0) "Alle" else "$d Tage",
                            selected = selectedDaysFilter == d,
                            onClick = { selectedDaysFilter = d }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 330.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleSplits, key = { it.code }) { opt ->
                        val isSelected = chosenCode == opt.code
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) AccentGreen.copy(alpha = 0.14f) else SurfaceAlt,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 0.5.dp,
                                if (isSelected) AccentGreen else Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosenCode = opt.code }
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        opt.title,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) AccentGreen else OnBgColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) AccentGreen.copy(alpha = 0.22f) else CardBg
                                    ) {
                                        Text(
                                            "${opt.daysPerWeek}T / Wo.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) AccentGreen else AccentBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    opt.dayPreview,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentBlue
                                )
                                Text(
                                    opt.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSelectSplit(chosenCode) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel)
            }
        }
    )
}

@Composable
fun TrainingScheduleDialog(
    activeSplitCode: String,
    splitTemplates: List<WorkoutTemplateEntity>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentConfig by WorkoutScheduleManager.scheduleState.collectAsState()
    val splitInfo = SplitPresetCatalog.findByCode(activeSplitCode)
    val suggestions = remember(activeSplitCode) { WorkoutScheduleManager.suggestedSchedulesForSplit(activeSplitCode) }

    val splitDays = remember(activeSplitCode, splitTemplates) {
        splitTemplates
            .filter { it.splitType == activeSplitCode }
            .map { it.dayCode to it.dayTitle }
            .distinct()
            .sortedBy { it.first }
    }

    var selectedDays by remember(currentConfig) { mutableStateOf(currentConfig.trainingDays) }
    var reminderEnabled by remember(currentConfig) { mutableStateOf(currentConfig.eveningReminderEnabled) }
    var reminderHour by remember(currentConfig) { mutableIntStateOf(currentConfig.reminderHour) }
    var reminderMinute by remember(currentConfig) { mutableIntStateOf(currentConfig.reminderMinute) }
    var testSentNote by remember { mutableStateOf<String?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            WorkoutScheduleManager.showEveningReminderNotification(context, activeSplitCode, splitTemplates, isTest = true)
            testSentNote = "Test-Erinnerung gesendet!"
        } else {
            testSentNote = "Bitte Benachrichtigungen für APEX FIT in den Android-Einstellungen erlauben."
        }
    }

    val draftConfig = WorkoutScheduleConfig(
        trainingDays = selectedDays,
        eveningReminderEnabled = reminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute
    )

    val quickTimes = listOf(18 to 30, 19 to 30, 20 to 0, 20 to 30, 21 to 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = CardBg,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("WOCHENPLAN & ERINNERUNG", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                Text("Trainingstage festlegen", style = MaterialTheme.typography.titleMedium, color = OnBgColor)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "PASSENDE VORSCHLÄGE FÜR ${splitInfo.shortLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedText
                        )
                        suggestions.forEach { sug ->
                            val isActiveSug = selectedDays == sug.daysOfWeek
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActiveSug) AccentGreen.copy(alpha = 0.14f) else SurfaceAlt,
                                border = BorderStroke(
                                    if (isActiveSug) 1.5.dp else 0.5.dp,
                                    if (isActiveSug) AccentGreen else Color.White.copy(alpha = 0.06f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDays = sug.daysOfWeek }
                            ) {
                                Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            sug.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isActiveSug) AccentGreen else OnBgColor
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isActiveSug) AccentGreen.copy(alpha = 0.22f) else CardBg
                                        ) {
                                            Text(
                                                sug.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isActiveSug) AccentGreen else AccentBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(sug.reason, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MANUELL WÄHLEN", style = MaterialTheme.typography.labelSmall, color = MutedText)
                            Text(
                                "${selectedDays.size} von ${splitInfo.daysPerWeek} Tagen",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedDays.size == splitInfo.daysPerWeek) AccentGreen else AccentAmber
                            )
                        }

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            (1..7).forEach { wd ->
                                val isSel = wd in selectedDays
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) AccentGreen else SurfaceAlt)
                                        .clickable {
                                            selectedDays = if (isSel) selectedDays - wd else selectedDays + wd
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        WorkoutScheduleManager.dayShortName(wd),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) DarkBg else MutedText
                                    )
                                }
                            }
                        }

                        if (selectedDays.isNotEmpty() && splitDays.isNotEmpty()) {
                            McSlot(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Deine Wochenverteilung:", style = MaterialTheme.typography.labelSmall, color = MutedText)
                                    selectedDays.sorted().forEach { wd ->
                                        val assigned = WorkoutScheduleManager.assignedDayForWeekday(wd, draftConfig, splitDays)
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                WorkoutScheduleManager.dayFullName(wd),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = OnBgColor
                                            )
                                            Text(
                                                assigned?.second ?: "Training",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AccentGreen,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    McSlot(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Erinnerung am Abend zuvor", style = MaterialTheme.typography.titleSmall, color = OnBgColor)
                                    Text(
                                        if (reminderEnabled) "Benachrichtigung um ${draftConfig.formattedTime()} Uhr vor jedem Trainingstag"
                                        else "Deaktiviert",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                }
                                Switch(
                                    checked = reminderEnabled,
                                    onCheckedChange = { reminderEnabled = it }
                                )
                            }

                            if (reminderEnabled) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(quickTimes) { (h, m) ->
                                        val label = "%02d:%02d".format(h, m)
                                        ApexPillChip(
                                            label = label,
                                            selected = reminderHour == h && reminderMinute == m,
                                            onClick = { reminderHour = h; reminderMinute = m }
                                        )
                                    }
                                }

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = {
                                                val total = (reminderHour * 60 + reminderMinute - 15 + 1440) % 1440
                                                reminderHour = total / 60
                                                reminderMinute = total % 60
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) { Text("-15 Min.") }
                                        Text(
                                            "${draftConfig.formattedTime()} Uhr",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentGreen
                                        )
                                        TextButton(
                                            onClick = {
                                                val total = (reminderHour * 60 + reminderMinute + 15) % 1440
                                                reminderHour = total / 60
                                                reminderMinute = total % 60
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) { Text("+15 Min.") }
                                    }

                                    TextButton(
                                        onClick = {
                                            WorkoutScheduleManager.saveConfig(context, draftConfig)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                WorkoutScheduleManager.showEveningReminderNotification(context, activeSplitCode, splitTemplates, isTest = true)
                                                testSentNote = "Test-Erinnerung gesendet!"
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Testen", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                testSentNote?.let { note ->
                                    Text(note, style = MaterialTheme.typography.bodySmall, color = AccentGreen)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                WorkoutScheduleManager.saveConfig(context, draftConfig)
                if (reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onDismiss()
            }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
fun AppSettingsDialog(
    activeSplitCode: String,
    activeThemeName: String,
    healthConnected: Boolean,
    healthStatusNote: String,
    hasUpdateAvailable: Boolean,
    onOpenSplitPicker: () -> Unit,
    onOpenSchedulePicker: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onSyncHealth: () -> Unit,
    onOpenHealthConnectApp: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeSplit = SplitPresetCatalog.findByCode(activeSplitCode)
    val scheduleCfg by WorkoutScheduleManager.scheduleState.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = CardBg,
        title = {
            Column {
                Text("APEX FIT ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = AccentGreen)
                Text("Einstellungen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnBgColor)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BackupActions()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(0.5.dp, AccentGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSplitPicker() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = AccentGreen)
                        Column(Modifier.weight(1f)) {
                            Text("Trainings-Split", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text(
                                "${activeSplit.title} (${activeSplit.daysPerWeek} Tage)",
                                style = MaterialTheme.typography.bodySmall,
                                color = AccentGreen
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(0.5.dp, AccentGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenSchedulePicker() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AccentGreen)
                        Column(Modifier.weight(1f)) {
                            Text("Trainingstage & Erinnerung", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text(
                                if (scheduleCfg.eveningReminderEnabled) "${scheduleCfg.daysSummary()} • Vorabend ${scheduleCfg.formattedTime()}"
                                else "${scheduleCfg.daysSummary()} • Erinnerung aus",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenThemePicker() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = AccentBlue)
                        Column(Modifier.weight(1f)) {
                            Text("Design & Farben", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text("Aktiv: $activeThemeName", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth().clickable { onSyncHealth() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, tint = if (healthConnected) AccentGreen else AccentAmber)
                        Column(Modifier.weight(1f)) {
                            Text("Health Connect & Fitdays", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text(
                                healthStatusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                        TextButton(onClick = onOpenHealthConnectApp, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text("App", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth().clickable { onCheckUpdate() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = if (hasUpdateAvailable) AccentGreen else MutedText)
                        Column(Modifier.weight(1f)) {
                            Text("App-Update", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text(
                                if (hasUpdateAvailable) "Neues Update verfügbar!" else "Auf neue Version prüfen",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasUpdateAvailable) AccentGreen else MutedText
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MutedText)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Schließen") }
        }
    )
}
