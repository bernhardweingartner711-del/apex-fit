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
    val idLower: String,
    val nameLower: String,
    val displayName: String,
    val categoryLower: String,
    val musclesLower: Set<String>,
    val equipmentLower: String,
    val images: List<String>
)

private data class ExactMappingRule(
    val matches: (rawName: String, muscleLower: String) -> Boolean,
    val candidateIds: List<String>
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
    @Volatile
    private var cachedDbById: Map<String, FreeDbExercise> = emptyMap()

    private val memoryCache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val matchCache = mutableMapOf<String, FreeDbExercise>()

    // Kuratiertes, geprueftes 1:1-Mapping von deutschen & englischen Uebungsnamen
    // direkt auf exakte free-exercise-db IDs (spezifisch -> allgemein).
    private val exactRules: List<ExactMappingRule> = listOf(
        // ==================== BRUST ====================
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("schraeg") || n.contains("incline")) && (n.contains("fly") || n.contains("fliegend")) },
            candidateIds = listOf("Incline_Dumbbell_Flyes", "Incline_Cable_Flye", "Dumbbell_Flyes")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("schraeg") || n.contains("incline")) && (n.contains("langhantel") || n.contains("multipresse") || n.contains("smith") || n.contains("lh")) },
            candidateIds = listOf("Barbell_Incline_Bench_Press_-_Medium_Grip", "Smith_Machine_Incline_Bench_Press", "Incline_Dumbbell_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("schraeg") || n.contains("incline")) && n.contains("maschine") },
            candidateIds = listOf("Leverage_Incline_Chest_Press", "Incline_Dumbbell_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schräg") || n.contains("schraeg") || n.contains("incline")) && (n.contains("bank") || n.contains("press") || n.contains("drück")) },
            candidateIds = listOf("Incline_Dumbbell_Press", "Barbell_Incline_Bench_Press_-_Medium_Grip")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("eng") || n.contains("close")) && (n.contains("bankdrück") || n.contains("bench")) },
            candidateIds = listOf("Close-Grip_Barbell_Bench_Press", "Barbell_Bench_Press_-_Medium_Grip")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("flachbank") || n.contains("bankdrück") || n.contains("bench press")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            candidateIds = listOf("Dumbbell_Bench_Press", "Barbell_Bench_Press_-_Medium_Grip")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("flachbank") || n.contains("bankdrück") || n.contains("bench press") },
            candidateIds = listOf("Barbell_Bench_Press_-_Medium_Grip", "Dumbbell_Bench_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("brustpresse") || n.contains("chest press") },
            candidateIds = listOf("Machine_Bench_Press", "Leverage_Chest_Press", "Dumbbell_Bench_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> !n.contains("reverse") && (n.contains("butterfly") || n.contains("pec deck")) },
            candidateIds = listOf("Butterfly", "Cable_Crossover", "Dumbbell_Flyes")
        ),
        ExactMappingRule(
            matches = { n, _ -> !n.contains("reverse") && (n.contains("fly") || n.contains("fliegend") || n.contains("crossover")) && (n.contains("kabel") || n.contains("cable")) },
            candidateIds = listOf("Cable_Crossover", "Flat_Bench_Cable_Flyes", "Butterfly")
        ),
        ExactMappingRule(
            matches = { n, _ -> !n.contains("reverse") && (n.contains("fly") || n.contains("fliegend")) },
            candidateIds = listOf("Dumbbell_Flyes", "Cable_Crossover", "Butterfly")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("liegestütz") || n.contains("pushup") || n.contains("push-up") },
            candidateIds = listOf("Pushups", "Push-Ups_-_Close_Triceps_Position")
        ),

        // ==================== LATISSIMUS & RUECKEN ====================
        ExactMappingRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("untergriff") || n.contains("underhand") || n.contains("supin")) },
            candidateIds = listOf("Underhand_Cable_Pulldowns", "Close-Grip_Front_Lat_Pulldown")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("eng") || n.contains("close") || n.contains("v-griff") || n.contains("neutral") || n.contains("parallel")) },
            candidateIds = listOf("Close-Grip_Front_Lat_Pulldown", "Underhand_Cable_Pulldowns", "Wide-Grip_Lat_Pulldown")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("latzug") || n.contains("pulldown")) && (n.contains("gestreckt") || n.contains("straight-arm") || n.contains("überzüg")) },
            candidateIds = listOf("Straight-Arm_Pulldown", "Straight-Arm_Dumbbell_Pullover")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("latzug") || n.contains("pulldown") },
            candidateIds = listOf("Wide-Grip_Lat_Pulldown", "Full_Range-Of-Motion_Lat_Pulldown", "Close-Grip_Front_Lat_Pulldown")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("chin-up") || n.contains("chin up") || (n.contains("klimmz") && (n.contains("untergriff") || n.contains("eng"))) },
            candidateIds = listOf("Chin-Up", "Pullups")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("klimmz") || n.contains("pullup") || n.contains("pull-up") },
            candidateIds = listOf("Pullups", "Wide-Grip_Rear_Pull-Up", "Chin-Up")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("überzüg") || n.contains("pullover")) && (n.contains("kabel") || n.contains("cable")) },
            candidateIds = listOf("Straight-Arm_Pulldown", "Bent-Arm_Dumbbell_Pullover")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("überzüg") || n.contains("pullover") },
            candidateIds = listOf("Bent-Arm_Dumbbell_Pullover", "Straight-Arm_Dumbbell_Pullover")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("t-bar") },
            candidateIds = listOf("T-Bar_Row_with_Handle", "Lying_T-Bar_Row", "Bent_Over_Barbell_Row")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("rudern") || n.contains("row")) && (n.contains("einarm") || n.contains("one-arm") || n.contains("one arm")) },
            candidateIds = listOf("One-Arm_Dumbbell_Row", "Bent_Over_Two-Dumbbell_Row")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("rudern") || n.contains("row")) && (n.contains("brustgestütz") || n.contains("maschine") || n.contains("chest supported") || n.contains("seal")) },
            candidateIds = listOf("Leverage_Iso_Row", "Lying_T-Bar_Row", "Seated_Cable_Rows")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("rudern") || n.contains("row")) && (n.contains("vorgebeugt") || n.contains("langhantel") || n.contains("bent over") || n.contains("pendlay")) },
            candidateIds = listOf("Bent_Over_Barbell_Row", "Reverse_Grip_Bent-Over_Rows", "Bent_Over_Two-Dumbbell_Row")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("rudern") || n.contains("row") },
            candidateIds = listOf("Seated_Cable_Rows", "Elevated_Cable_Rows", "Leverage_Iso_Row")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("shrug") || n.contains("nacken")) && (n.contains("langhantel") || n.contains("barbell")) },
            candidateIds = listOf("Barbell_Shrug", "Dumbbell_Shrug")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("shrug") || n.contains("kelso") || n.contains("nackenzieh") },
            candidateIds = listOf("Dumbbell_Shrug", "Barbell_Shrug")
        ),

        // ==================== SCHULTERN ====================
        ExactMappingRule(
            matches = { n, _ -> n.contains("face pull") || n.contains("facepull") },
            candidateIds = listOf("Face_Pull", "Cable_Rear_Delt_Fly")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("reverse butterfly") || n.contains("reverse pec") || (n.contains("reverse fly") && n.contains("maschine")) },
            candidateIds = listOf("Reverse_Machine_Flyes", "Seated_Bent-Over_Rear_Delt_Raise")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("reverse fly") || n.contains("rear delt")) && (n.contains("kabel") || n.contains("cable")) },
            candidateIds = listOf("Cable_Rear_Delt_Fly", "Reverse_Machine_Flyes")
        ),
        ExactMappingRule(
            matches = { n, m -> n.contains("vorgebeugt") && n.contains("seitheben") || n.contains("reverse fly") || n.contains("rear delt") || m.contains("hintere schulter") },
            candidateIds = listOf("Seated_Bent-Over_Rear_Delt_Raise", "Reverse_Machine_Flyes", "Face_Pull")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("seitheben") || n.contains("lateral raise")) && (n.contains("kabel") || n.contains("cable")) },
            candidateIds = listOf("Cable_Seated_Lateral_Raise", "Side_Lateral_Raise")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("seitheben") || n.contains("lateral raise") },
            candidateIds = listOf("Side_Lateral_Raise", "Seated_Side_Lateral_Raise")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("arnold") },
            candidateIds = listOf("Arnold_Dumbbell_Press", "Dumbbell_Shoulder_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("frontheben") || n.contains("front raise") },
            candidateIds = listOf("Front_Dumbbell_Raise", "Front_Cable_Raise")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schulterdrück") || n.contains("schulterpresse") || n.contains("shoulder press")) && n.contains("maschine") },
            candidateIds = listOf("Machine_Shoulder_Military_Press", "Leverage_Shoulder_Press", "Dumbbell_Shoulder_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schulterdrück") || n.contains("overhead press") || n.contains("military")) && (n.contains("langhantel") || n.contains("barbell") || n.contains("military")) },
            candidateIds = listOf("Standing_Military_Press", "Barbell_Shoulder_Press", "Dumbbell_Shoulder_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("schulterdrück") || n.contains("schulterpresse") || n.contains("shoulder press") || n.contains("overhead press") },
            candidateIds = listOf("Dumbbell_Shoulder_Press", "Seated_Dumbbell_Press", "Machine_Shoulder_Military_Press")
        ),

        // ==================== BEINE & GLUTES & WADEN ====================
        ExactMappingRule(
            matches = { n, _ -> n.contains("beinstrecker") || n.contains("leg extension") },
            candidateIds = listOf("Leg_Extensions")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("beinpresse") || n.contains("leg press") },
            candidateIds = listOf("Leg_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("hack squat") || n.contains("pendulum") || n.contains("hackenschmidt") },
            candidateIds = listOf("Hack_Squat", "Barbell_Full_Squat")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("bulgarian") || n.contains("split squat") },
            candidateIds = listOf("Split_Squat_with_Dumbbells", "Dumbbell_Lunges")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("ausfallschritt") || n.contains("lunge") },
            candidateIds = listOf("Dumbbell_Lunges", "Barbell_Lunge")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("goblet") },
            candidateIds = listOf("Goblet_Squat", "Dumbbell_Squat")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("frontkniebeug") || n.contains("front squat") },
            candidateIds = listOf("Front_Barbell_Squat", "Barbell_Full_Squat")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("kniebeug") || n.contains("squat") },
            candidateIds = listOf("Barbell_Full_Squat", "Barbell_Squat")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("rumänisch") || n.contains("rumaenisch") || n.contains("rdl")) && (n.contains("kurzhantel") || n.contains("kh") || n.contains("dumbbell")) },
            candidateIds = listOf("Romanian_Deadlift_with_Dumbbells", "Romanian_Deadlift")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("rumänisch") || n.contains("rumaenisch") || n.contains("rdl") },
            candidateIds = listOf("Romanian_Deadlift", "Stiff-Legged_Barbell_Deadlift")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("gestreckten beinen") || n.contains("stiff-leg") || n.contains("stiff leg") },
            candidateIds = listOf("Stiff-Legged_Barbell_Deadlift", "Romanian_Deadlift")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("kreuzheben") || n.contains("deadlift") },
            candidateIds = listOf("Barbell_Deadlift", "Romanian_Deadlift")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("good morning") },
            candidateIds = listOf("Good_Morning")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("beinbeug") || n.contains("leg curl")) && n.contains("liegend") },
            candidateIds = listOf("Lying_Leg_Curls", "Seated_Leg_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("beinbeug") || n.contains("leg curl") },
            candidateIds = listOf("Seated_Leg_Curl", "Lying_Leg_Curls")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("hip thrust") || n.contains("glute bridge") },
            candidateIds = listOf("Barbell_Hip_Thrust", "Barbell_Glute_Bridge", "Butt_Lift_Bridge")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("hyperextension") || n.contains("back extension") || n.contains("rückenstrecker") },
            candidateIds = listOf("Hyperextensions_Back_Extensions", "Hyperextensions_With_No_Hyperextension_Bench")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("glute kickback") || (n.contains("kickback") && n.contains("po")) },
            candidateIds = listOf("Glute_Kickback", "One-Legged_Cable_Kickback")
        ),
        ExactMappingRule(
            matches = { n, m -> n.contains("addukt") || m.contains("addukt") },
            candidateIds = listOf("Thigh_Adductor")
        ),
        ExactMappingRule(
            matches = { n, m -> n.contains("abdukt") || m.contains("abdukt") },
            candidateIds = listOf("Thigh_Abductor")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("waden") || n.contains("calf")) && n.contains("sitzend") },
            candidateIds = listOf("Seated_Calf_Raise", "Standing_Calf_Raises")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("waden") || n.contains("calf")) && n.contains("beinpresse") },
            candidateIds = listOf("Calf_Press_On_The_Leg_Press_Machine", "Standing_Calf_Raises")
        ),
        ExactMappingRule(
            matches = { n, m -> n.contains("waden") || n.contains("calf") || m.contains("waden") },
            candidateIds = listOf("Standing_Calf_Raises", "Seated_Calf_Raise")
        ),

        // ==================== BIZEPS & UNTERARM ====================
        ExactMappingRule(
            matches = { n, _ -> n.contains("hammer") && (n.contains("kabel") || n.contains("seil") || n.contains("cable")) },
            candidateIds = listOf("Cable_Hammer_Curls_-_Rope_Attachment", "Hammer_Curls")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("hammer") },
            candidateIds = listOf("Hammer_Curls", "Alternate_Hammer_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("preacher") || n.contains("scott") },
            candidateIds = listOf("Preacher_Curl", "Machine_Preacher_Curls", "One_Arm_Dumbbell_Preacher_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("konzentrations") || n.contains("concentration") },
            candidateIds = listOf("Concentration_Curls", "Dumbbell_Bicep_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("schrägbank") || n.contains("incline") || n.contains("recline") || n.contains("sigma")) && n.contains("curl") },
            candidateIds = listOf("Alternate_Incline_Dumbbell_Curl", "Incline_Dumbbell_Curl", "Dumbbell_Bicep_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("reverse curl") || n.contains("reverse-curl") },
            candidateIds = listOf("Reverse_Barbell_Curl", "Standing_Dumbbell_Reverse_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("unterarm") || n.contains("handgelenk") || n.contains("wrist")) && (n.contains("reverse") || n.contains("strecken") || n.contains("down")) },
            candidateIds = listOf("Palms-Down_Wrist_Curl_Over_A_Bench", "Palms-Down_Dumbbell_Wrist_Curl_Over_A_Bench")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("unterarm") || n.contains("handgelenk") || n.contains("wrist") },
            candidateIds = listOf("Palms-Up_Dumbbell_Wrist_Curl_Over_A_Bench", "Palms-Up_Barbell_Wrist_Curl_Over_A_Bench")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("farmer") },
            candidateIds = listOf("Farmers_Walk")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("curl") && (n.contains("kabel") || n.contains("cable")) },
            candidateIds = listOf("Standing_Biceps_Cable_Curl", "Overhead_Cable_Curl", "Cable_Hammer_Curls_-_Rope_Attachment")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("curl") && (n.contains("sz") || n.contains("ez")) },
            candidateIds = listOf("EZ-Bar_Curl", "Barbell_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("curl") && (n.contains("langhantel") || n.contains("barbell")) },
            candidateIds = listOf("Barbell_Curl", "EZ-Bar_Curl")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("curl") || n.contains("bizeps") },
            candidateIds = listOf("Dumbbell_Bicep_Curl", "Dumbbell_Alternate_Bicep_Curl", "Barbell_Curl")
        ),

        // ==================== TRIZEPS ====================
        ExactMappingRule(
            matches = { n, _ -> n.contains("french press") || n.contains("skullcrusher") || n.contains("stirndrück") },
            candidateIds = listOf("EZ-Bar_Skullcrusher", "Lying_Triceps_Press")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("overhead") || n.contains("überkopf") || n.contains("ueberkopf")) && (n.contains("trizeps") || n.contains("tricep") || n.contains("extension")) && (n.contains("kabel") || n.contains("seil") || n.contains("cable")) },
            candidateIds = listOf("Cable_Rope_Overhead_Triceps_Extension", "Standing_Dumbbell_Triceps_Extension")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("overhead") || n.contains("überkopf") || n.contains("ueberkopf")) && (n.contains("trizeps") || n.contains("tricep") || n.contains("extension")) },
            candidateIds = listOf("Standing_Dumbbell_Triceps_Extension", "Seated_Triceps_Press", "Cable_Rope_Overhead_Triceps_Extension")
        ),
        ExactMappingRule(
            matches = { n, _ -> (n.contains("pushdown") || n.contains("trizepsdrück")) && (n.contains("seil") || n.contains("rope")) },
            candidateIds = listOf("Triceps_Pushdown_-_Rope_Attachment", "Triceps_Pushdown")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("pushdown") || n.contains("trizepsdrück") || n.contains("triceps pushdown") },
            candidateIds = listOf("Triceps_Pushdown", "Triceps_Pushdown_-_V-Bar_Attachment", "Triceps_Pushdown_-_Rope_Attachment")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("kickback") },
            candidateIds = listOf("Tricep_Dumbbell_Kickback", "Cable_One_Arm_Tricep_Extension")
        ),
        ExactMappingRule(
            matches = { n, m -> n.contains("dip") && (m.contains("brust") || n.contains("brust") || n.contains("chest")) },
            candidateIds = listOf("Dips_-_Chest_Version", "Dips_-_Triceps_Version")
        ),
        ExactMappingRule(
            matches = { n, _ -> n.contains("dip") },
            candidateIds = listOf("Dips_-_Triceps_Version", "Dips_-_Chest_Version", "Bench_Dips")
        )
    )

    private val visualTypeFallbackIds: Map<String, List<String>> = mapOf(
        "INCLINE_PRESS" to listOf("Incline_Dumbbell_Press", "Barbell_Incline_Bench_Press_-_Medium_Grip"),
        "FLAT_PRESS" to listOf("Barbell_Bench_Press_-_Medium_Grip", "Dumbbell_Bench_Press"),
        "PRESS" to listOf("Barbell_Bench_Press_-_Medium_Grip", "Dumbbell_Bench_Press"),
        "FLY" to listOf("Butterfly", "Cable_Crossover", "Dumbbell_Flyes"),
        "PULL_VERT" to listOf("Wide-Grip_Lat_Pulldown", "Close-Grip_Front_Lat_Pulldown"),
        "ROW" to listOf("Seated_Cable_Rows", "Bent_Over_Barbell_Row"),
        "SHRUG" to listOf("Dumbbell_Shrug", "Barbell_Shrug"),
        "REAR_DELT" to listOf("Reverse_Machine_Flyes", "Seated_Bent-Over_Rear_Delt_Raise"),
        "LATERAL" to listOf("Side_Lateral_Raise"),
        "SHOULDER_PRESS" to listOf("Dumbbell_Shoulder_Press", "Standing_Military_Press"),
        "SQUAT" to listOf("Barbell_Full_Squat", "Barbell_Squat"),
        "LUNGE" to listOf("Dumbbell_Lunges", "Split_Squat_with_Dumbbells"),
        "LEG_EXT" to listOf("Leg_Extensions"),
        "LEG_CURL" to listOf("Seated_Leg_Curl", "Lying_Leg_Curls"),
        "HINGE" to listOf("Romanian_Deadlift", "Stiff-Legged_Barbell_Deadlift"),
        "GLUTE_BRIDGE" to listOf("Barbell_Hip_Thrust", "Barbell_Glute_Bridge"),
        "HIP" to listOf("Thigh_Adductor", "Thigh_Abductor"),
        "CALF" to listOf("Standing_Calf_Raises", "Seated_Calf_Raise"),
        "HAMMER_CURL" to listOf("Hammer_Curls"),
        "PREACHER_CURL" to listOf("Preacher_Curl"),
        "FOREARM" to listOf("Palms-Up_Dumbbell_Wrist_Curl_Over_A_Bench"),
        "CURL" to listOf("Dumbbell_Bicep_Curl", "Barbell_Curl"),
        "OVERHEAD_TRI" to listOf("Cable_Rope_Overhead_Triceps_Extension", "Standing_Dumbbell_Triceps_Extension"),
        "DIP" to listOf("Dips_-_Triceps_Version"),
        "TRICEPS" to listOf("Triceps_Pushdown", "Triceps_Pushdown_-_Rope_Attachment")
    )

    suspend fun loadExercisePhotos(
        context: Context,
        exerciseName: String,
        muscleGroup: String,
        visualType: String
    ): ExercisePhotoPair? = withContext(Dispatchers.IO) {
        val db = ensureDatabase(context)
        if (db.isEmpty()) return@withContext null

        val cacheKey = "v49|${exerciseName.lowercase()}|${muscleGroup.lowercase()}|$visualType"
        val matched = synchronized(matchCache) { matchCache[cacheKey] }
            ?: findExactOrBestMatch(db, cachedDbById, exerciseName, muscleGroup, visualType)?.also { found ->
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
                        .header("User-Agent", "ApexFitAndroid/4.9")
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
                cachedDbById = parsed.associateBy { it.idLower }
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
                        idLower = id.lowercase(),
                        nameLower = displayName.lowercase(),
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

        val imgDir = File(context.cacheDir, "exercise_photos_v2").apply { mkdirs() }
        val safeName = relativePath.replace("/", "_").replace(" ", "_")
        val localFile = File(imgDir, safeName)

        val bytes: ByteArray? = if (localFile.exists() && localFile.length() > 500L) {
            runCatching { localFile.readBytes() }.getOrNull()
        } else {
            val downloaded = runCatching {
                val req = Request.Builder()
                    .url(IMAGE_BASE_URL + relativePath)
                    .header("User-Agent", "ApexFitAndroid/4.9")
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

    private fun lookupByCandidateIds(
        db: List<FreeDbExercise>,
        dbById: Map<String, FreeDbExercise>,
        candidateIds: List<String>
    ): FreeDbExercise? {
        for (cid in candidateIds) {
            val lower = cid.lowercase()
            dbById[lower]?.let { return it }
            val asName = lower.replace("_", " ")
            db.firstOrNull { it.nameLower == asName }?.let { return it }
        }
        return null
    }

    private fun findExactOrBestMatch(
        db: List<FreeDbExercise>,
        dbById: Map<String, FreeDbExercise>,
        exerciseName: String,
        muscleGroup: String,
        visualType: String
    ): FreeDbExercise? {
        val nameLower = exerciseName.trim().lowercase()
        val muscleLower = muscleGroup.trim().lowercase()

        // 1. Direkter englischer Name-Treffer (falls jemand eigene Uebungen auf Englisch anlegt)
        if (nameLower.isNotBlank()) {
            db.firstOrNull { it.nameLower == nameLower || it.idLower == nameLower.replace(" ", "_") }
                ?.let { return it }
        }

        // 2. Kuratiertes 1:1-Mapping auf exakte free-exercise-db IDs
        for (rule in exactRules) {
            if (rule.matches(nameLower, muscleLower)) {
                lookupByCandidateIds(db, dbById, rule.candidateIds)?.let { return it }
            }
        }

        // 3. Gezieltes 1:1-Fallback ueber visualType (garantiert sauberes Krafttraining-Foto, nie Foam-Roller/Stretches)
        visualTypeFallbackIds[visualType]?.let { fallbackIds ->
            lookupByCandidateIds(db, dbById, fallbackIds)?.let { return it }
        }

        // 4. Letzter Sicherheits-Fallback nach Muskelgruppe (nur Strength-Uebungen)
        val muscleDefaultIds = when (muscleGroup) {
            "Obere Brust" -> listOf("Incline_Dumbbell_Press")
            "Brust" -> listOf("Barbell_Bench_Press_-_Medium_Grip")
            "Latissimus" -> listOf("Wide-Grip_Lat_Pulldown")
            "Oberer Rücken" -> listOf("Seated_Cable_Rows")
            "Hintere Schulter" -> listOf("Reverse_Machine_Flyes")
            "Seitliche Schulter" -> listOf("Side_Lateral_Raise")
            "Vordere Schulter" -> listOf("Dumbbell_Shoulder_Press")
            "Quads" -> listOf("Barbell_Full_Squat")
            "Hamstrings" -> listOf("Romanian_Deadlift")
            "Glutes / Unterer Rücken" -> listOf("Barbell_Hip_Thrust", "Barbell_Glute_Bridge")
            "Adduktoren" -> listOf("Thigh_Adductor")
            "Abduktoren" -> listOf("Thigh_Abductor")
            "Waden" -> listOf("Standing_Calf_Raises")
            "Bizeps" -> listOf("Dumbbell_Bicep_Curl")
            "Trizeps" -> listOf("Triceps_Pushdown")
            "Unterarm & Griffkraft" -> listOf("Palms-Up_Dumbbell_Wrist_Curl_Over_A_Bench")
            else -> listOf("Barbell_Bench_Press_-_Medium_Grip")
        }
        return lookupByCandidateIds(db, dbById, muscleDefaultIds)
            ?: db.firstOrNull { it.categoryLower == "strength" && it.images.size >= 2 }
    }
}
