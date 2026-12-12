package com.apexfit.app.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import com.apexfit.app.domain.ExercisePhoto
import com.apexfit.app.domain.ExercisePhotos
import com.apexfit.app.domain.SearchPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PhotoSelection(val id: String, val reviewed: ExercisePhoto?, val personal: Boolean = false) {
    val first get() = reviewed?.start ?: 0
    val thumbnail get() = reviewed?.cover ?: 0
}

object ExerciseMediaRepository {
    private const val PREFS = "apex_exercise_photo_overrides_strict_v415"
    private const val NONE = "__NONE__"
    private const val OWN = "private:"
    private val allowedId = Regex("[a-zA-Z0-9_-]+")
    private val revision = MutableStateFlow(0)
    val changes = revision.asStateFlow()
    @Volatile private var catalog: ExercisePhotos? = null
    @Volatile private var index: List<SearchPhoto>? = null
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS).callTimeout(12, TimeUnit.SECONDS).build()
    private val memory = object : LruCache<String, Bitmap>(20 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private fun catalog(context: Context): ExercisePhotos = catalog ?: synchronized(this) {
        catalog ?: ExercisePhotos(context.assets.open("exercise-photos.tsv").bufferedReader().use { it.readLines() })
            .also { catalog = it }
    }

    private fun searchRows(context: Context): List<SearchPhoto> = index ?: synchronized(this) {
        index ?: ExercisePhotos.searchRows(context.assets.open("exercise-search.tsv").bufferedReader().use { it.readLines() })
            .also { index = it }
    }

    private fun oldKey(name: String) = "ex_" + name.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
    private fun key(name: String) = "choice_" + name.trim().lowercase()
    private fun choiceId(context: Context, name: String): String? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(key(name), null) ?: prefs.getString(oldKey(name), null)
    }

    private fun privateFile(context: Context, id: String): File {
        val filename = UUID.fromString(id.removePrefix(OWN)).toString()
        return File(context.noBackupFilesDir, "exercise-$filename.jpg")
    }

    private fun choose(context: Context, name: String, id: String?) {
        val previous = choiceId(context, name)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(oldKey(name)).putString(key(name), id).apply()
        revision.value += 1
        if (previous != null && previous != id && previous.startsWith(OWN)) {
            memory.remove("$previous/0")
            privateFile(context, previous).delete()
        }
    }

    fun reset(context: Context, name: String) = choose(context, name, null)
    fun hide(context: Context, name: String) = choose(context, name, NONE)
    fun select(context: Context, name: String, item: SearchPhoto) = choose(context, name, item.id)

    // Decode without retaining EXIF or a permanent grant to the selected gallery item.
    suspend fun importPhoto(context: Context, name: String, uri: Uri) {
        val id = OWN + UUID.randomUUID()
        val file = privateFile(context, id)
        try {
            withContext(Dispatchers.IO) {
                val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val edge = maxOf(info.size.width, info.size.height)
                    if (edge > 1600) decoder.setTargetSize(
                        (info.size.width * 1600L / edge).toInt().coerceAtLeast(1),
                        (info.size.height * 1600L / edge).toInt().coerceAtLeast(1))
                }
                file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)) }
            }
            choose(context, name, id)
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }

    suspend fun selection(context: Context, name: String): PhotoSelection? = withContext(Dispatchers.IO) {
        val id = choiceId(context, name)
        when {
            id == NONE -> null
            id == null -> catalog(context).find(name)?.let { PhotoSelection(it.id, it) }
            id.startsWith(OWN) -> PhotoSelection(id, null, true)
            else -> PhotoSelection(id, catalog(context).byId(id))
        }
    }

    suspend fun choices(context: Context, name: String, group: String, query: String) = withContext(Dispatchers.IO) {
        val db = catalog(context)
        val selected = choiceId(context, name) ?: db.find(name)?.id
        db.search(searchRows(context), query, group, selected).map { it to PhotoSelection(it.id, db.byId(it.id)) }
    }

    suspend fun bitmap(context: Context, ref: PhotoSelection, frame: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (frame !in 0..1) return@withContext null
        val cacheKey = "${ref.id}/$frame"
        memory.get(cacheKey)?.let { return@withContext it }
        currentCoroutineContext().ensureActive()
        val result = try {
            if (ref.personal) {
                BitmapFactory.decodeFile(privateFile(context, ref.id).path)
            } else {
                if (!allowedId.matches(ref.id)) return@withContext null
                val path = "$cacheKey.jpg"
                // All reviewed pairs are packaged with the release. Only the extended picker needs the web.
                val packed = if (ref.reviewed != null) {
                    runCatching { context.assets.open("exercises/$path").use { decode(it) } }.getOrNull()
                } else null
                packed ?: remote(context, path, catalog(context).revision)
            }
        } catch (_: java.io.IOException) { null }
        if (result != null) memory.put(cacheKey, result)
        result
    }

    private fun decode(input: InputStream) = BitmapFactory.decodeStream(input)

    private fun remote(context: Context, path: String, ref: String): Bitmap? {
        val dir = File(context.cacheDir, "exercise-$ref").apply { mkdirs() }
        val file = File(dir, path.replace('/', '-'))
        if (file.isFile) BitmapFactory.decodeFile(file.path)?.let { return it }
        val url = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/$ref/exercises/$path"
        val request = Request.Builder().url(url).build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val bytes = response.body?.bytes() ?: return@use null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
            runCatching {
                val temp = File.createTempFile("photo", ".jpg", dir)
                try { temp.writeBytes(bytes); temp.renameTo(file) } finally { temp.delete() }
            }
            bmp
        }
    }
}
