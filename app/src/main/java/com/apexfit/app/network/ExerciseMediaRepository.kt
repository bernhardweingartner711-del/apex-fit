package com.apexfit.app.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.util.concurrent.TimeUnit

data class ExercisePhotoPair(
    val startBitmap: Bitmap,
    val endBitmap: Bitmap?,
    val matchedEnglishName: String
)

private data class FreeDbExercise(
    val id: String,
    val nameLower: String,
    val displayName: String,
    val musclesLower: Set<String>,
    val equipmentLower: String,
    val images: List<String>
)

object ExerciseMediaRepository {
    private const val DB_JSON_URL =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json"
    private const val IMAGE_BASE_URL =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val dbMutex = Mutex()
    @Volatile
    private var cachedDb: List<FreeDbExercise>? = null

    private val memoryCache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val matchCache = mutableMapOf<String, FreeDbExercise>()

    suspend fun loadExercisePhotos(
        context: Context,
        exerciseName: String,
        muscleGroup: String,
        visualType: String
    ): ExercisePhotoPair? = withContext(Dispatchers.IO) {
        val db = ensureDatabase(context)
        if (db.isEmpty()) return@withContext null

        val cacheKey = "${exerciseName.lowercase()}|${muscleGroup.lowercase()}|$visualType"
        val matched = synchronized(matchCache) { matchCache[cacheKey] }
            ?: findBestMatch(db, exerciseName, muscleGroup, visualType)?.also { found ->
                synchronized(matchCache) { matchCache[cacheKey] = found }
            }
            ?: return@withContext null

        val img0 = matched.images.getOrNull(0) ?: return@withContext null
        val img1 = matched.images.getOrNull(1)

        val bmp0 = fetchBitmap(context, img0) ?: return@withContext null
        val bmp1 = if (img1 != null && img1 != img0) fetchBitmap(context, img1) else null

        ExercisePhotoPair(
            startBitmap = bmp0,
            endBitmap = bmp1,
            matchedEnglishName = matched.displayName
        )
    }

    private suspend fun ensureDatabase(context: Context): List<FreeDbExercise> {
        cachedDb?.let { return it }
        return dbMutex.withLock {
            cachedDb?.let { return it }
            val cacheFile = File(context.cacheDir, "free_exercise_db_v1.json")
            var jsonStr: String? = if (cacheFile.exists() && cacheFile.length() > 10_000L) {
                runCatching { cacheFile.readText() }.getOrNull()
            } else null

            if (jsonStr.isNullOrBlank()) {
                jsonStr = runCatching {
                    val req = Request.Builder()
                        .url(DB_JSON_URL)
                        .header("User-Agent", "ApexFitAndroid/4.1")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string() else null
                    }
                }.getOrNull()
                if (!jsonStr.isNullOrBlank()) {
                    runCatching { cacheFile.writeText(jsonStr) }
                }
            }

            val parsed = if (!jsonStr.isNullOrBlank()) parseDbJson(jsonStr) else emptyList()
            if (parsed.isNotEmpty()) cachedDb = parsed
            parsed
        }
    }

    private fun parseDbJson(raw: String): List<FreeDbExercise> {
        val out = mutableListOf<FreeDbExercise>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val imgsArr = obj.optJSONArray("images") ?: continue
                if (imgsArr.length() == 0) continue
                val imgs = mutableListOf<String>()
                for (j in 0 until imgsArr.length()) {
                    val p = imgsArr.optString(j).trim()
                    if (p.isNotBlank()) imgs.add(p)
                }
                if (imgs.isEmpty()) continue

                val muscles = mutableSetOf<String>()
                val pm = obj.optJSONArray("primaryMuscles")
                if (pm != null) {
                    for (j in 0 until pm.length()) {
                        muscles.add(pm.optString(j).lowercase())
                    }
                }
                val displayName = obj.optString("name", "")
                out.add(
                    FreeDbExercise(
                        id = obj.optString("id", ""),
                        nameLower = displayName.lowercase(),
                        displayName = displayName,
                        musclesLower = muscles,
                        equipmentLower = obj.optString("equipment", "").lowercase(),
                        images = imgs
                    )
                )
            }
        }
        return out
    }

    private fun fetchBitmap(context: Context, relativePath: String): Bitmap? {
        memoryCache.get(relativePath)?.let { return it }

        val imgDir = File(context.cacheDir, "exercise_photos_v1").apply { mkdirs() }
        val safeName = relativePath.replace("/", "_").replace(" ", "_")
        val localFile = File(imgDir, safeName)

        val bytes: ByteArray? = if (localFile.exists() && localFile.length() > 500L) {
            runCatching { localFile.readBytes() }.getOrNull()
        } else {
            val downloaded = runCatching {
                val req = Request.Builder()
                    .url(IMAGE_BASE_URL + relativePath)
                    .header("User-Agent", "ApexFitAndroid/4.1")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.bytes() else null
                }
            }.getOrNull()
            if (downloaded != null && downloaded.size > 500) {
                runCatching { localFile.writeBytes(downloaded) }
            }
            downloaded
        }

        if (bytes == null || bytes.isEmpty()) return null

        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 720 || bounds.outHeight / sample > 720) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (bmp != null) memoryCache.put(relativePath, bmp)
            bmp
        }.getOrNull()
    }

    private fun findBestMatch(
        db: List<FreeDbExercise>,
        exerciseName: String,
        muscleGroup: String,
        visualType: String
    ): FreeDbExercise? {
        val raw = "${exerciseName.lowercase()} ${muscleGroup.lowercase()}"

        // 1. Gezielte Suchbegriffe Deutsch -> Englisch (aus free-exercise-db)
        val targetKeywords = mutableListOf<String>()
        val targetEquipment = mutableListOf<String>()

        when {
            raw.contains("kurzhantel") || raw.contains(" kh") -> targetEquipment.add("dumbbell")
            raw.contains("langhantel") || raw.contains("sz-") || raw.contains("sz ") -> targetEquipment.add("barbell")
            raw.contains("kabel") || raw.contains("cable") -> targetEquipment.add("cable")
            raw.contains("maschine") || raw.contains("multipresse") || raw.contains("pec deck") -> targetEquipment.add("machine")
            raw.contains("körpergewicht") || raw.contains("klimmzüg") || raw.contains("dip") -> targetEquipment.add("body only")
        }

        when {
            raw.contains("schrägbank") || raw.contains("incline") -> {
                targetKeywords.add("incline")
                if (raw.contains("fly")) targetKeywords.add("fly") else targetKeywords.add("press")
            }
            raw.contains("flachbank") || raw.contains("bankdrücken") -> {
                targetKeywords.addAll(listOf("bench", "press"))
                if (raw.contains("eng") || raw.contains("close")) targetKeywords.add("close-grip")
            }
            raw.contains("brustpresse") || raw.contains("chest press") -> targetKeywords.addAll(listOf("chest", "press"))
            raw.contains("butterfly") || raw.contains("pec deck") -> targetKeywords.addAll(listOf("butterfly", "fly"))
            raw.contains("fly") -> targetKeywords.addAll(listOf("cable", "fly"))
            raw.contains("liegestütz") -> targetKeywords.add("pushup")
            raw.contains("klimmzüg") || raw.contains("pull-up") || raw.contains("chin-up") -> {
                targetKeywords.add(if (raw.contains("chin") || raw.contains("neutral")) "chin-up" else "pullup")
            }
            raw.contains("latzug") || raw.contains("pulldown") -> {
                targetKeywords.add("pulldown")
                if (raw.contains("eng") || raw.contains("close")) targetKeywords.add("close-grip")
                if (raw.contains("breit") || raw.contains("wide")) targetKeywords.add("wide-grip")
                if (raw.contains("einarm")) targetKeywords.add("one-arm")
            }
            raw.contains("überzüge") || raw.contains("pullover") -> targetKeywords.add("pullover")
            raw.contains("shrug") || raw.contains("kelso") -> targetKeywords.add("shrug")
            raw.contains("t-bar") -> targetKeywords.addAll(listOf("t-bar", "row"))
            raw.contains("rudern") || raw.contains("row") -> {
                targetKeywords.add("row")
                if (raw.contains("sitzend") || raw.contains("seated")) targetKeywords.add("seated")
                if (raw.contains("einarm")) targetKeywords.add("one-arm")
                if (raw.contains("vorgebeugt") || raw.contains("bent")) targetKeywords.add("bent over")
            }
            raw.contains("face pull") -> targetKeywords.addAll(listOf("face", "pull"))
            raw.contains("reverse butterfly") || raw.contains("reverse pec") || raw.contains("rear delt") -> {
                targetKeywords.addAll(listOf("reverse", "flyes"))
            }
            raw.contains("vorgebeugtes seitheben") -> targetKeywords.addAll(listOf("bent over", "lateral", "raise"))
            raw.contains("seitheben") || raw.contains("lateral raise") -> targetKeywords.addAll(listOf("lateral", "raise"))
            raw.contains("arnold") -> targetKeywords.addAll(listOf("arnold", "press"))
            raw.contains("frontheben") -> targetKeywords.addAll(listOf("front", "raise"))
            raw.contains("schulterdrücken") || raw.contains("overhead press") || raw.contains("schulterpresse") || raw.contains("shoulder press") -> {
                targetKeywords.addAll(listOf("shoulder", "press"))
            }
            raw.contains("bulgarian") || raw.contains("split squat") -> targetKeywords.addAll(listOf("split", "squat"))
            raw.contains("ausfallschritt") || raw.contains("lunge") -> targetKeywords.add("lunge")
            raw.contains("beinpresse") || raw.contains("leg press") -> targetKeywords.addAll(listOf("leg", "press"))
            raw.contains("hack squat") || raw.contains("pendulum") -> targetKeywords.addAll(listOf("hack", "squat"))
            raw.contains("beinstrecker") || raw.contains("leg extension") -> targetKeywords.addAll(listOf("leg", "extensions"))
            raw.contains("sumo") && raw.contains("kniebeuge") -> targetKeywords.addAll(listOf("sumo", "squat"))
            raw.contains("kniebeuge") || raw.contains("squat") -> targetKeywords.add("squat")
            raw.contains("rumänisch") || raw.contains("rdl") -> targetKeywords.addAll(listOf("romanian", "deadlift"))
            raw.contains("gestreckten beinen") -> targetKeywords.addAll(listOf("stiff-legged", "deadlift"))
            raw.contains("good morning") -> targetKeywords.addAll(listOf("good", "morning"))
            raw.contains("beinbeugen") || raw.contains("leg curl") -> {
                targetKeywords.addAll(listOf("leg", "curl"))
                if (raw.contains("sitzend")) targetKeywords.add("seated")
                if (raw.contains("liegend")) targetKeywords.add("lying")
            }
            raw.contains("hip thrust") || raw.contains("glute bridge") -> targetKeywords.addAll(listOf("hip", "thrust", "bridge"))
            raw.contains("hyperextension") || raw.contains("back extension") -> targetKeywords.add("hyperextensions")
            raw.contains("glute kickback") -> targetKeywords.addAll(listOf("glute", "kickback"))
            raw.contains("addukt") -> targetKeywords.add("adductor")
            raw.contains("abdukt") -> targetKeywords.add("abductor")
            raw.contains("waden") || raw.contains("calf") -> {
                targetKeywords.addAll(listOf("calf", "raise"))
                if (raw.contains("sitzend")) targetKeywords.add("seated")
                if (raw.contains("stehend")) targetKeywords.add("standing")
            }
            raw.contains("hammer") -> targetKeywords.addAll(listOf("hammer", "curl"))
            raw.contains("preacher") || raw.contains("scott") -> targetKeywords.addAll(listOf("preacher", "curl"))
            raw.contains("konzentrationscurl") -> targetKeywords.addAll(listOf("concentration", "curl"))
            raw.contains("recline") || raw.contains("sigma") -> targetKeywords.addAll(listOf("incline", "dumbbell", "curl"))
            raw.contains("unterarm") || raw.contains("handgelenk") || raw.contains("wrist") -> {
                targetKeywords.addAll(listOf("wrist", "curl"))
                if (raw.contains("reverse") || raw.contains("strecken")) targetKeywords.add("reverse")
            }
            raw.contains("farmer") -> targetKeywords.addAll(listOf("farmer", "walk"))
            raw.contains("reverse curl") -> targetKeywords.addAll(listOf("reverse", "curl"))
            raw.contains("curl") -> targetKeywords.add("curl")
            raw.contains("french press") || raw.contains("skullcrusher") -> targetKeywords.addAll(listOf("lying", "triceps", "press"))
            raw.contains("overhead") && raw.contains("trizeps") -> targetKeywords.addAll(listOf("overhead", "triceps", "extension"))
            raw.contains("pushdown") || raw.contains("trizepsdrücken") -> targetKeywords.addAll(listOf("triceps", "pushdown"))
            raw.contains("kickback") -> targetKeywords.addAll(listOf("tricep", "kickback"))
            raw.contains("dip") -> targetKeywords.add("dips")
        }

        // Muskelgruppen-Mapping Deutsch -> free-exercise-db primaryMuscles
        val targetMuscles = when (muscleGroup) {
            "Obere Brust", "Brust" -> setOf("chest")
            "Latissimus" -> setOf("lats")
            "Oberer Rücken" -> setOf("middle back", "traps", "lats")
            "Hintere Schulter", "Seitliche Schulter", "Vordere Schulter" -> setOf("shoulders")
            "Quads" -> setOf("quadriceps")
            "Hamstrings" -> setOf("hamstrings")
            "Glutes / Unterer Rücken" -> setOf("glutes", "lower back")
            "Adduktoren" -> setOf("adductors")
            "Abduktoren" -> setOf("abductors")
            "Waden" -> setOf("calves")
            "Bizeps" -> setOf("biceps")
            "Trizeps" -> setOf("triceps")
            "Unterarm & Griffkraft" -> setOf("forearms")
            else -> emptySet()
        }

        var best: FreeDbExercise? = null
        var bestScore = Int.MIN_VALUE

        for (ex in db) {
            var score = 0
            if (targetMuscles.any { it in ex.musclesLower }) score += 25
            for (kw in targetKeywords) {
                if (ex.nameLower.contains(kw)) score += 30
            }
            for (eq in targetEquipment) {
                if (ex.equipmentLower.contains(eq) || ex.nameLower.contains(eq)) score += 15
            }
            if (ex.images.size >= 2) score += 5

            // Bei unterschiedlichen Übungsnamen leicht deterministisch streuen, damit nicht alle das exakt selbe Foto zeigen
            if (score > bestScore) {
                bestScore = score
                best = ex
            }
        }

        // Fallback über visualType, falls kein guter Name-Match
        if (bestScore < 20) {
            val fallbackQuery = when (visualType) {
                "INCLINE_PRESS" -> "incline dumbbell press"
                "FLAT_PRESS", "PRESS" -> "barbell bench press"
                "FLY" -> "dumbbell flyes"
                "PULL_VERT" -> "wide-grip lat pulldown"
                "ROW" -> "seated cable rows"
                "SHRUG" -> "dumbbell shrug"
                "REAR_DELT" -> "seated bent-over rear delt raise"
                "LATERAL" -> "side lateral raise"
                "SHOULDER_PRESS" -> "dumbbell shoulder press"
                "SQUAT" -> "barbell squat"
                "LUNGE" -> "dumbbell lunges"
                "LEG_EXT" -> "leg extensions"
                "LEG_CURL" -> "seated leg curl"
                "HINGE" -> "romanian deadlift"
                "GLUTE_BRIDGE" -> "barbell hip thrust"
                "HIP" -> "thigh adductor"
                "CALF" -> "standing calf raises"
                "HAMMER_CURL" -> "hammer curls"
                "PREACHER_CURL" -> "preacher curl"
                "FOREARM" -> "palms-up dumbbell wrist curl"
                "CURL" -> "dumbbell bicep curl"
                "OVERHEAD_TRI" -> "standing dumbbell triceps extension"
                "DIP" -> "dips - triceps version"
                "TRICEPS" -> "triceps pushdown"
                else -> "barbell bench press"
            }
            db.firstOrNull { it.nameLower.contains(fallbackQuery) }?.let { return it }
        }

        return best
    }
}
