package com.apexfit.app.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val matchedEnglishName: String,
    val matchedId: String
)

data class ExerciseDbPickItem(
    val id: String,
    val displayName: String,
    val equipment: String,
    val primaryMuscles: String
)

private data class FreeDbExercise(
    val id: String,
    val idNorm: String,
    val nameLower: String,
    val nameNorm: String,
    val displayName: String,
    val categoryLower: String,
    val musclesLower: Set<String>,
    val equipmentLower: String,
    val images: List<String>
)

private data class StrictExactRule(
    val matches: (rawName: String, muscleLower: String) -> Boolean,
    val exactDbId: String
)

object ExerciseMediaRepository {
    private const val DB_JSON_URL =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/dist/exercises.json"
    private const val IMAGE_BASE_URL =
        "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"
    private const val PREFS_OVERRIDES = "apex_exercise_photo_overrides_strict_v415"
    private const val OVERRIDE_NONE_TOKEN = "__NONE__"

    private val normRegex = Regex("[^a-z0-9]")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val dbMutex = Mutex()
    @Volatile
    private var cachedDb: List<FreeDbExercise>? = null
    @Volatile
    private var cachedDbByIdNorm: Map<String, FreeDbExercise> = emptyMap()
    @Volatile
    private var cachedDbByNameNorm: Map<String, FreeDbExercise> = emptyMap()
    @Volatile
    private var cleanedOldCache = false

    private val memoryCache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val matchCache = mutableMapOf<String, FreeDbExercise?>()

    private val _overrideRevision = MutableStateFlow(0)
    val overrideRevision: StateFlow<Int> = _overrideRevision.asStateFlow()

    private fun normalize(raw: String): String =
        normRegex.replace(raw.trim().lowercase(), "")

    private fun overrideKey(exerciseName: String): String =
        "ex_${normalize(exerciseName)}"

    fun getUserPhotoOverrideId(context: Context, exerciseName: String): String? {
        val prefs = context.getSharedPreferences(PREFS_OVERRIDES, Context.MODE_PRIVATE)
        return prefs.getString(overrideKey(exerciseName), null)?.takeIf { it.isNotBlank() }
    }

    fun saveUserPhotoOverride(context: Context, exerciseName: String, dbExerciseId: String) {
        context.getSharedPreferences(PREFS_OVERRIDES, Context.MODE_PRIVATE)
            .edit()
            .putString(overrideKey(exerciseName), dbExerciseId.trim())
            .apply()
        synchronized(matchCache) { matchCache.clear() }
        _overrideRevision.value = _overrideRevision.value + 1
    }

    fun disablePhotoForExercise(context: Context, exerciseName: String) {
        saveUserPhotoOverride(context, exerciseName, OVERRIDE_NONE_TOKEN)
    }

    fun clearUserPhotoOverride(context: Context, exerciseName: String) {
        context.getSharedPreferences(PREFS_OVERRIDES, Context.MODE_PRIVATE)
            .edit()
            .remove(overrideKey(exerciseName))
            .apply()
        synchronized(matchCache) { matchCache.clear() }
        _overrideRevision.value = _overrideRevision.value + 1
    }

    private val strictRules: List<StrictExactRule> = listOf(
        // --- BIZEPS & UNTERARM ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("unterarm") || n.contains("handgelenk") || n.contains("wrist")) && (n.contains("reverse") || n.contains("strecken") || n.contains("down")) },
            exactDbId = "Palms-Down_Dumbbell_Wrist_Curl_Over_A_Bench"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("unterarm") || n.contains("handgelenk") || n.contains("wrist") },
            exactDbId = "Palms-Up_Dumbbell_Wrist_Curl_Over_A_Bench"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("farmer") },
            exactDbId = "Farmers_Walk"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("reverse curl") || n.contains("reverse-curl") },
            exactDbId = "Reverse_Barbell_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("hammer") && (n.contains("kabel") || n.contains("seil") || n.contains("cable")) },
            exactDbId = "Cable_Hammer_Curls_-_Rope_Attachment"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("hammer") && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Hammer_Curls"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("preacher") || n.contains("scott")) && n.contains("maschine") },
            exactDbId = "Machine_Preacher_Curls"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("preacher") || n.contains("scott") },
            exactDbId = "Preacher_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("konzentrations") || n.contains("concentration") },
            exactDbId = "Concentration_Curls"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schrägbank") || n.contains("incline")) && (n.contains("curl") || n.contains("bizeps")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Alternate_Incline_Dumbbell_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("sz") || n.contains("ez")) && (n.contains("curl") || n.contains("bizeps")) },
            exactDbId = "EZ-Bar_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("langhantel") || n.contains("barbell")) && (n.contains("curl") || n.contains("bizeps")) },
            exactDbId = "Barbell_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("kurzhantel") || n.contains("dumbbell")) && (n.contains("curl") || n.contains("bizeps")) && !n.contains("bein") && !n.contains("leg") },
            exactDbId = "Dumbbell_Bicep_Curl"
        ),

        // --- TRIZEPS ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("eng") || n.contains("close")) && (n.contains("bankdrück") || n.contains("bench")) },
            exactDbId = "Close-Grip_Barbell_Bench_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("french press") || n.contains("skullcrusher") || n.contains("stirndrück") },
            exactDbId = "EZ-Bar_Skullcrusher"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("overhead") || n.contains("überkopf") || n.contains("ueberkopf")) && (n.contains("trizeps") || n.contains("tricep") || n.contains("extension")) && (n.contains("kabel") || n.contains("seil") || n.contains("cable")) },
            exactDbId = "Cable_Rope_Overhead_Triceps_Extension"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("overhead") || n.contains("überkopf") || n.contains("ueberkopf")) && (n.contains("trizeps") || n.contains("tricep") || n.contains("extension")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Standing_Dumbbell_Triceps_Extension"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("pushdown") || n.contains("trizepsdrück") || n.contains("trizeps-drück")) && (n.contains("seil") || n.contains("rope")) },
            exactDbId = "Triceps_Pushdown_-_Rope_Attachment"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("pushdown") || n.contains("trizepsdrück") || n.contains("trizeps-drück")) && (n.contains("stange") || n.contains("v-griff") || n.contains("kabel")) },
            exactDbId = "Triceps_Pushdown"
        ),
        StrictExactRule(
            matches = { n, m -> n.contains("kickback") && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) && !m.contains("glute") },
            exactDbId = "Tricep_Dumbbell_Kickback"
        ),
        StrictExactRule(
            matches = { n, m -> n.contains("dip") && (m.contains("brust") || n.contains("brust") || n.contains("chest")) },
            exactDbId = "Dips_-_Chest_Version"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("dip") && !n.contains("bench") && !n.contains("bank") },
            exactDbId = "Dips_-_Triceps_Version"
        ),

        // --- HINTERE SCHULTER ---
        StrictExactRule(
            matches = { n, _ -> n.contains("face pull") || n.contains("facepull") },
            exactDbId = "Face_Pull"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("reverse butterfly") || n.contains("reverse pec") },
            exactDbId = "Reverse_Machine_Flyes"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("vorgebeugt") && n.contains("seitheben")) || n.contains("rear delt") },
            exactDbId = "Seated_Bent-Over_Rear_Delt_Raise"
        ),

        // --- BRUST ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("incline")) && (n.contains("fly") || n.contains("fliegend")) && (n.contains("kurzhantel") || n.contains("kh")) },
            exactDbId = "Incline_Dumbbell_Flyes"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("incline")) && (n.contains("multipresse") || n.contains("smith")) },
            exactDbId = "Smith_Machine_Incline_Bench_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("incline")) && (n.contains("langhantel") || n.contains("barbell")) },
            exactDbId = "Barbell_Incline_Bench_Press_-_Medium_Grip"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("incline")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) && (n.contains("bank") || n.contains("press") || n.contains("drück")) },
            exactDbId = "Incline_Dumbbell_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("flachbank") || n.contains("bankdrück") || n.contains("bench press")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Dumbbell_Bench_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("flachbank") || n.contains("bankdrück") || n.contains("bench press")) && !n.contains("maschine") },
            exactDbId = "Barbell_Bench_Press_-_Medium_Grip"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("brustpresse") || n.contains("chest press")) && n.contains("maschine") },
            exactDbId = "Machine_Bench_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("butterfly") && !n.contains("reverse") },
            exactDbId = "Butterfly"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("crossover") || (n.contains("fly") && n.contains("kabel"))) && !n.contains("reverse") },
            exactDbId = "Cable_Crossover"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("fliegend") || n.contains("fly")) && (n.contains("kurzhantel") || n.contains("kh")) && !n.contains("reverse") },
            exactDbId = "Dumbbell_Flyes"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("liegestütz") || n.contains("pushup") || n.contains("push-up") },
            exactDbId = "Pushups"
        ),

        // --- LATISSIMUS & RÜCKEN ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("untergriff") || n.contains("underhand")) },
            exactDbId = "Underhand_Cable_Pulldowns"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("eng") || n.contains("close") || n.contains("v-griff") || n.contains("neutral")) },
            exactDbId = "Close-Grip_Front_Lat_Pulldown"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("breit") || n.contains("wide")) },
            exactDbId = "Wide-Grip_Lat_Pulldown"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("chin-up") || n.contains("chin up") || (n.contains("klimmz") && n.contains("untergriff")) },
            exactDbId = "Chin-Up"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("klimmz") || n.contains("pullup") || n.contains("pull-up") },
            exactDbId = "Pullups"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("t-bar") },
            exactDbId = "T-Bar_Row_with_Handle"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("rudern") || n.contains("row")) && n.contains("einarm") && (n.contains("kurzhantel") || n.contains("kh")) },
            exactDbId = "One-Arm_Dumbbell_Row"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("rudern") || n.contains("row")) && (n.contains("vorgebeugt") || n.contains("langhantel")) && !n.contains("kurzhantel") && !n.contains("maschine") },
            exactDbId = "Bent_Over_Barbell_Row"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("sitzendes rudern") && (n.contains("kabel") || n.contains("eng")) },
            exactDbId = "Seated_Cable_Rows"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("shrug") || n.contains("nacken")) && (n.contains("kurzhantel") || n.contains("kh")) },
            exactDbId = "Dumbbell_Shrug"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("shrug") || n.contains("nacken")) && (n.contains("langhantel") || n.contains("lh")) },
            exactDbId = "Barbell_Shrug"
        ),

        // --- SCHULTERN ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("seitheben") || n.contains("lateral raise")) && (n.contains("kabel") || n.contains("cable")) },
            exactDbId = "Cable_Seated_Lateral_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("seitheben") || n.contains("lateral raise")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Side_Lateral_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("arnold") },
            exactDbId = "Arnold_Dumbbell_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("frontheben") || n.contains("front raise")) && (n.contains("kabel") || n.contains("cable")) },
            exactDbId = "Front_Cable_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("frontheben") || n.contains("front raise") },
            exactDbId = "Front_Dumbbell_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schulterdrück") || n.contains("schulterpresse") || n.contains("shoulder press")) && n.contains("maschine") },
            exactDbId = "Machine_Shoulder_Military_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schulterdrück") || n.contains("overhead press") || n.contains("military")) && (n.contains("langhantel") || n.contains("military")) },
            exactDbId = "Standing_Military_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("schulterdrück") || n.contains("shoulder press")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Dumbbell_Shoulder_Press"
        ),

        // --- BEINE, GLUTES & WADEN ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("waden") || n.contains("calf")) && n.contains("sitzend") },
            exactDbId = "Seated_Calf_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("waden") || n.contains("calf")) && (n.contains("beinpresse") || n.contains("leg press")) },
            exactDbId = "Calf_Press_On_The_Leg_Press_Machine"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("waden") || n.contains("calf")) && n.contains("stehend") },
            exactDbId = "Standing_Calf_Raises"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("beinstrecker") || n.contains("leg extension") },
            exactDbId = "Leg_Extensions"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("beinpresse") || n.contains("leg press")) && !n.contains("waden") },
            exactDbId = "Leg_Press"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("hack squat") || n.contains("hackenschmidt") },
            exactDbId = "Hack_Squat"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("bulgarian") || n.contains("split squat") },
            exactDbId = "Split_Squat_with_Dumbbells"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("ausfallschritt") || n.contains("lunge")) && (n.contains("kurzhantel") || n.contains("kh")) },
            exactDbId = "Dumbbell_Lunges"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("goblet") },
            exactDbId = "Goblet_Squat"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("frontkniebeug") || n.contains("front squat") },
            exactDbId = "Front_Barbell_Squat"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("kniebeug") || n.contains("squat")) && (n.contains("langhantel") || n.contains("barbell")) && !n.contains("split") && !n.contains("front") },
            exactDbId = "Barbell_Full_Squat"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("rumänisch") || n.contains("rdl")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            exactDbId = "Romanian_Deadlift_with_Dumbbells"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("rumänisch") || n.contains("rdl")) && (n.contains("langhantel") || n.contains("barbell")) },
            exactDbId = "Romanian_Deadlift"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("gestreckten beinen") || n.contains("stiff-leg") },
            exactDbId = "Stiff-Legged_Barbell_Deadlift"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("kreuzheben") || n.contains("deadlift")) && (n.contains("langhantel") || n.contains("barbell")) && !n.contains("rumänisch") },
            exactDbId = "Barbell_Deadlift"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("good morning") },
            exactDbId = "Good_Morning"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("beinbeug") || n.contains("leg curl")) && n.contains("liegend") },
            exactDbId = "Lying_Leg_Curls"
        ),
        StrictExactRule(
            matches = { n, _ -> (n.contains("beinbeug") || n.contains("leg curl")) && n.contains("sitzend") },
            exactDbId = "Seated_Leg_Curl"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("hip thrust") },
            exactDbId = "Barbell_Hip_Thrust"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("glute bridge") },
            exactDbId = "Barbell_Glute_Bridge"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("hyperextension") || n.contains("rückenstrecker") },
            exactDbId = "Hyperextensions_Back_Extensions"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("addukt") },
            exactDbId = "Thigh_Adductor"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("abdukt") },
            exactDbId = "Thigh_Abductor"
        ),

        // --- BAUCH ---
        StrictExactRule(
            matches = { n, _ -> (n.contains("crunch") || n.contains("bauch")) && (n.contains("kabel") || n.contains("cable")) },
            exactDbId = "Cable_Crunch"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("beinheben") || n.contains("leg raise") },
            exactDbId = "Hanging_Leg_Raise"
        ),
        StrictExactRule(
            matches = { n, _ -> n.contains("plank") || n.contains("unterarmstütz") },
            exactDbId = "Plank"
        )
    )

    suspend fun searchCatalogForPicker(
        context: Context,
        query: String,
        muscleGroup: String
    ): List<ExerciseDbPickItem> = withContext(Dispatchers.IO) {
        val db = ensureDatabase(context)
        if (db.isEmpty()) return@withContext emptyList()
        val q = query.trim().lowercase()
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
            "Bauch" -> setOf("abdominals")
            else -> emptySet()
        }

        val filtered = if (q.isNotBlank()) {
            val qNorm = normalize(q)
            db.filter { ex ->
                ex.nameLower.contains(q) || ex.idNorm.contains(qNorm) || ex.equipmentLower.contains(q)
            }.sortedByDescending { ex ->
                var s = 0
                if (ex.nameLower.startsWith(q)) s += 20
                if (targetMuscles.any { it in ex.musclesLower }) s += 15
                if (ex.categoryLower == "strength") s += 10
                s
            }
        } else {
            db.filter { ex ->
                targetMuscles.isEmpty() || targetMuscles.any { it in ex.musclesLower }
            }.sortedByDescending { ex ->
                (if (ex.categoryLower == "strength") 10 else 0) + (if (ex.images.size >= 2) 5 else 0)
            }
        }

        filtered.take(40).map { ex ->
            ExerciseDbPickItem(
                id = ex.id,
                displayName = ex.displayName,
                equipment = ex.equipmentLower.replaceFirstChar { it.uppercase() }.ifBlank { "Gym" },
                primaryMuscles = ex.musclesLower.joinToString(", ")
            )
        }
    }

    suspend fun loadExercisePhotos(
        context: Context,
        exerciseName: String,
        muscleGroup: String,
        visualType: String
    ): ExercisePhotoPair? = withContext(Dispatchers.IO) {
        val userOverrideId = getUserPhotoOverrideId(context, exerciseName)
        if (userOverrideId == OVERRIDE_NONE_TOKEN) return@withContext null

        val db = ensureDatabase(context)
        if (db.isEmpty()) return@withContext null

        val cacheKey = "strict415|${userOverrideId.orEmpty()}|${exerciseName.lowercase()}|${muscleGroup.lowercase()}"
        val hasCached = synchronized(matchCache) { matchCache.containsKey(cacheKey) }
        val matched: FreeDbExercise? = if (hasCached) {
            synchronized(matchCache) { matchCache[cacheKey] }
        } else {
            val overrideMatch = userOverrideId?.let { lookupExactId(it) }
            val chosen = overrideMatch ?: findStrictExactMatch(exerciseName, muscleGroup)
            synchronized(matchCache) { matchCache[cacheKey] = chosen }
            chosen
        }

        // Entweder exakt richtig oder GAR NICHT (null)!
        if (matched == null) return@withContext null

        val img0 = matched.images.getOrNull(0) ?: return@withContext null
        val img1 = matched.images.getOrNull(1)

        val bmp0 = fetchBitmap(context, img0) ?: return@withContext null
        val bmp1 = if (img1 != null && img1 != img0) fetchBitmap(context, img1) else null

        ExercisePhotoPair(
            startBitmap = bmp0,
            endBitmap = bmp1,
            matchedEnglishName = matched.displayName,
            matchedId = matched.id
        )
    }

    private suspend fun ensureDatabase(context: Context): List<FreeDbExercise> {
        cachedDb?.let { return it }
        return dbMutex.withLock {
            cachedDb?.let { return it }

            if (!cleanedOldCache) {
                cleanedOldCache = true
                runCatching { File(context.cacheDir, "exercise_photos_v1").deleteRecursively() }
                runCatching { File(context.cacheDir, "exercise_photos_v2").deleteRecursively() }
                runCatching { File(context.cacheDir, "exercise_photos_v3").deleteRecursively() }
            }

            val cacheFile = File(context.cacheDir, "free_exercise_db_v415.json")
            var jsonStr: String? = if (cacheFile.exists() && cacheFile.length() > 10_000L) {
                runCatching { cacheFile.readText() }.getOrNull()
            } else null

            if (jsonStr.isNullOrBlank()) {
                jsonStr = runCatching {
                    val req = Request.Builder()
                        .url(DB_JSON_URL)
                        .header("User-Agent", "ApexFitAndroid/4.15")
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
            if (parsed.isNotEmpty()) {
                cachedDb = parsed
                cachedDbByIdNorm = parsed.associateBy { it.idNorm }
                cachedDbByNameNorm = parsed.associateBy { it.nameNorm }
            }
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
                val id = obj.optString("id", "").trim()
                val displayName = obj.optString("name", "").trim()
                out.add(
                    FreeDbExercise(
                        id = id,
                        idNorm = normalize(id),
                        nameLower = displayName.lowercase(),
                        nameNorm = normalize(displayName),
                        displayName = displayName,
                        categoryLower = obj.optString("category", "").lowercase(),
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

        val imgDir = File(context.cacheDir, "exercise_photos_strict_v415").apply { mkdirs() }
        val safeName = relativePath.replace("/", "_").replace(" ", "_")
        val localFile = File(imgDir, safeName)

        val bytes: ByteArray? = if (localFile.exists() && localFile.length() > 500L) {
            runCatching { localFile.readBytes() }.getOrNull()
        } else {
            val downloaded = runCatching {
                val req = Request.Builder()
                    .url(IMAGE_BASE_URL + relativePath)
                    .header("User-Agent", "ApexFitAndroid/4.15")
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

    private fun lookupExactId(exactId: String): FreeDbExercise? {
        val keyNorm = normalize(exactId)
        if (keyNorm.isBlank()) return null
        return cachedDbByIdNorm[keyNorm] ?: cachedDbByNameNorm[keyNorm]
    }

    private fun findStrictExactMatch(
        exerciseName: String,
        muscleGroup: String
    ): FreeDbExercise? {
        val nameLower = exerciseName.trim().lowercase()
        val nameNorm = normalize(exerciseName)
        val muscleLower = muscleGroup.trim().lowercase()

        if (nameNorm.isNotBlank()) {
            cachedDbByIdNorm[nameNorm]?.let { return it }
            cachedDbByNameNorm[nameNorm]?.let { return it }
        }

        for (rule in strictRules) {
            if (rule.matches(nameLower, muscleLower)) {
                return lookupExactId(rule.exactDbId)
            }
        }

        return null
    }
}
