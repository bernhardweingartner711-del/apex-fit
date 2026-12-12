package com.apexfit.app.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apexfit.app.domain.SearchPhoto
import com.apexfit.app.network.ExerciseMediaRepository as Photos
import com.apexfit.app.network.PhotoSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Re-key the whole load, including its initial value, when a list row is reused.
@Composable
private fun selectedPhoto(name: String): PhotoSelection? {
    val context = LocalContext.current
    val change by Photos.changes.collectAsState()
    return key(name, change) {
        produceState<PhotoSelection?>(null) { value = Photos.selection(context, name) }.value
    }
}

@Composable
fun ExerciseThumbnail(name: String, modifier: Modifier = Modifier.width(88.dp)) {
    val photo = selectedPhoto(name) ?: return
    Thumbnail(photo, name, modifier)
}

@Composable
private fun Thumbnail(photo: PhotoSelection, name: String, modifier: Modifier) {
    val context = LocalContext.current
    val image = key(photo) {
        produceState<Bitmap?>(null) { value = Photos.bitmap(context, photo, photo.thumbnail) }.value
    }
    Box(modifier.aspectRatio(1.38f).clip(RoundedCornerShape(10.dp)).background(SurfaceAlt),
        contentAlignment = Alignment.Center) {
        if (image != null) {
            Image(image.asImageBitmap(), name, Modifier.fillMaxSize(),
                contentScale = if (image.width < image.height || photo.personal) ContentScale.Fit else ContentScale.Crop)
        } else Icon(Icons.Default.Photo, null, tint = MutedText, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PhotoViewer(photo: PhotoSelection, name: String, onLoaded: (Boolean) -> Unit = {}) {
    val ctx = LocalContext.current
    var retry by remember(photo) { mutableIntStateOf(0) }
    var step by remember(photo) { mutableIntStateOf(0) }
    var enlarged by remember(photo) { mutableStateOf(false) }
    var first by remember(photo, retry) { mutableStateOf<Bitmap?>(null) }
    var second by remember(photo, retry) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(photo, retry) { mutableStateOf(true) }
    LaunchedEffect(photo, retry) {
        onLoaded(false)
        first = Photos.bitmap(ctx, photo, photo.first)
        if (!photo.personal && first != null) second = Photos.bitmap(ctx, photo, 1 - photo.first)
        loading = false
        onLoaded(first != null && (photo.personal || second != null))
    }
    val current = if (step == 0) first else second
    val labels = if (photo.reviewed != null) listOf("Start", "Ende") else listOf("Bild 1", "Bild 2")
    val caption = photo.reviewed?.cues?.get(step)
    val description = if (photo.personal) name else "$name, ${labels[step]}. ${caption.orEmpty()}"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.5f).clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0D0E0F))
            .clickable(enabled = current != null, onClickLabel = "Foto vergrößern") { enlarged = true },
            contentAlignment = Alignment.Center) {
            if (current != null) {
                Image(current.asImageBitmap(), description, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                Icon(Icons.Default.Fullscreen, null, tint = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        .background(Color.Black.copy(alpha = .52f), RoundedCornerShape(8.dp)).padding(4.dp))
            } else if (loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            else Text("Foto nicht verfügbar", color = MutedText)
        }
        if (second != null) ApexSegmentedControl(labels, step, { step = it })
        if (caption != null && current != null) Text(caption, style = MaterialTheme.typography.bodyMedium)
        if (!loading && (first == null || (!photo.personal && second == null))) {
            TextButton(onClick = { step = 0; retry++ }) { Text("Erneut laden") }
        }
    }
    if (enlarged && current != null) {
        Dialog(onDismissRequest = { enlarged = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { enlarged = false }) { Icon(Icons.Default.Close, "Schließen", tint = Color.White) }
                }
                Image(current.asImageBitmap(), description, Modifier.weight(1f).fillMaxWidth()
                    .clickable(enabled = second != null, onClickLabel = "Bild wechseln") { step = 1 - step },
                    contentScale = ContentScale.Fit)
                if (second != null) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (caption != null) Text(caption, color = Color.White)
                    ApexSegmentedControl(labels, step, { step = it })
                }
            }
        }
    }
}

@Composable
fun ExerciseGuide(name: String, openPicker: () -> Unit) {
    val photo = selectedPhoto(name)
    if (photo != null) PhotoViewer(photo, name)
    TextButton(onClick = openPicker, contentPadding = PaddingValues(horizontal = 0.dp)) {
        Icon(Icons.Default.PhotoLibrary, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (photo == null) "Foto auswählen" else "Foto ändern")
    }
}

@Composable
fun ExercisePhotoPicker(name: String, muscle: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<Pair<SearchPhoto, PhotoSelection>?>(null) }
    var loaded by remember(preview) { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            failed = false
            try {
                Photos.importPhoto(context, name, uri)
                onDismiss()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { importing = false }
        }
    }
    var results by remember(query) { mutableStateOf<List<Pair<SearchPhoto, PhotoSelection>>?>(null) }
    LaunchedEffect(query, name, muscle) {
        if (query.isNotBlank()) delay(160)
        results = Photos.choices(context, name, muscle, query)
        list.scrollToItem(0)
    }
    fun back() {
        if (importing) return
        if (preview == null) onDismiss() else preview = null
    }
    Dialog(onDismissRequest = { back() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = CardBg, modifier = Modifier.padding(12.dp).widthIn(max = 520.dp)
            .fillMaxWidth().fillMaxHeight(.94f).imePadding(), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { back() }) {
                        Icon(if (preview == null) Icons.Default.Close else Icons.Default.ChevronLeft,
                            if (preview == null) "Schließen" else "Zurück")
                    }
                }
                val item = preview
                if (item != null) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(item.first.name, color = MutedText)
                        PhotoViewer(item.second, item.first.name) { loaded = it }
                    }
                    Button(onClick = { Photos.select(context, name, item.first); onDismiss() },
                        enabled = loaded, modifier = Modifier.fillMaxWidth()) { Text("Fotos übernehmen") }
                } else {
                    OutlinedTextField(query, { query = it }, singleLine = true,
                        label = { Text("Übung auf Deutsch oder Englisch") }, modifier = Modifier.fillMaxWidth())
                    if (failed) Text("Foto konnte nicht geöffnet werden.", color = AccentRed)
                    if (importing) LinearProgressIndicator(Modifier.fillMaxWidth())
                    val rows = results
                    LazyColumn(Modifier.weight(1f), state = list) {
                        if (query.isBlank()) item {
                            TextButton(onClick = { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                                enabled = !importing) {
                                Icon(Icons.Default.AddPhotoAlternate, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Eigenes Foto vom Handy")
                            }
                            Text("Eigene Fotos bleiben auf deinem Gerät. Beim Wechsel wird die App-Kopie entfernt. Weitere Fotos laden bei Bedarf online.",
                                style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Spacer(Modifier.height(12.dp))
                        }
                        if (rows == null) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        else if (rows.isEmpty()) item { Text("Keine passenden Fotos gefunden.", color = MutedText) }
                        else items(rows, key = { it.first.id }) { row ->
                            val title = row.second.reviewed?.aliases?.first() ?: row.first.name
                            Row(Modifier.fillMaxWidth().clickable(enabled = !importing) { preview = row }
                                .padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Thumbnail(row.second, title, Modifier.width(84.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    if (row.second.reviewed == null) Text("Online", style = MaterialTheme.typography.bodySmall, color = MutedText)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MutedText)
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { Photos.hide(context, name); onDismiss() }, enabled = !importing) { Text("Kein Bild") }
                        TextButton(onClick = { Photos.reset(context, name); onDismiss() }, enabled = !importing) { Text("Standard") }
                    }
                }
            }
        }
    }
}
