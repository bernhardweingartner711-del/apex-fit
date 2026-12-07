package com.apexfit.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apexfit.app.BuildConfig
import com.apexfit.app.domain.SplitOption
import com.apexfit.app.domain.SplitPresetCatalog

@Composable
fun SplitPickerDialog(
    currentSplitCode: String,
    title: String = "Trainings-Split wählen",
    subtitle: String = "Wähle aus 2 bis 6 Trainingstagen – deine gespeicherten Trainingsdaten bleiben dabei komplett erhalten.",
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
                        FilterChip(
                            selected = selectedDaysFilter == d,
                            onClick = { selectedDaysFilter = d },
                            label = {
                                Text(
                                    if (d == 0) "Alle" else "$d Tage",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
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
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) AccentGreen else CardBorder.copy(alpha = 0.6f)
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
                                        color = if (isSelected) AccentGreen.copy(alpha = 0.25f) else CardBg
                                    ) {
                                        Text(
                                            "${opt.daysPerWeek}T / Wo.",
                                            fontFamily = FontFamily.Monospace,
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
fun AppSettingsDialog(
    activeSplitCode: String,
    activeThemeName: String,
    healthConnected: Boolean,
    hasUpdateAvailable: Boolean,
    onOpenSplitPicker: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onSyncHealth: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeSplit = SplitPresetCatalog.findByCode(activeSplitCode)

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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceAlt,
                    border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.55f)),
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
                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.55f)),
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
                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().clickable { onSyncHealth() }
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, tint = if (healthConnected) AccentGreen else AccentAmber)
                        Column(Modifier.weight(1f)) {
                            Text("Health Connect", fontWeight = FontWeight.Bold, color = OnBgColor)
                            Text(
                                if (healthConnected) "Verbunden – jetzt synchronisieren" else "Jetzt verbinden (Fitdays & Schritte)",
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
                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.55f)),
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
