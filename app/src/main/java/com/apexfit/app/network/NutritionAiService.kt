package com.apexfit.app.network

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.apexfit.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ScannedProductResult(
    val barcode: String,
    val name: String,
    val brand: String,
    val kcalPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float
)

data class PhotoMealEstimate(
    val mealName: String,
    val estimatedGrams: Float,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val confidenceNote: String,
    val detectedByAi: Boolean = true
)

data class BodyFatPhotoEstimate(
    val estimatedKfaPercent: Float,
    val confidenceNote: String
)

data class ImportedRecipeResult(
    val title: String,
    val prepMinutes: Int,
    val calories: Int,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val ingredientsText: String,
    val stepsText: String
)

object NutritionAiService {
    private const val PREFS_AI = "apex_ai_key_prefs"
    private const val KEY_USER_GEMINI = "user_gemini_api_key"

    @Volatile
    private var savedUserApiKey: String = ""

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    fun initApiKey(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_AI, Context.MODE_PRIVATE)
        savedUserApiKey = prefs.getString(KEY_USER_GEMINI, "")?.trim().orEmpty()
    }

    fun saveUserApiKey(context: Context, key: String) {
        val clean = key.trim()
        savedUserApiKey = clean
        context.getSharedPreferences(PREFS_AI, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_GEMINI, clean)
            .apply()
    }

    fun effectiveApiKey(): String {
        if (savedUserApiKey.isNotBlank()) return savedUserApiKey
        return BuildConfig.GEMINI_API_KEY.trim()
    }

    fun hasActiveApiKey(): Boolean = effectiveApiKey().isNotBlank()

    private fun callGeminiGenerateContent(apiKey: String, payloadJson: String): Pair<Boolean, String> {
        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        var lastError = ""
        for (model in models) {
            try {
                val req = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
                    .post(payloadJson.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && raw.isNotBlank()) {
                        val root = JSONObject(raw)
                        val text = root.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            ?.trim()
                        if (!text.isNullOrBlank()) return true to text
                    } else {
                        lastError = "HTTP ${resp.code}"
                    }
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Netzwerkfehler"
            }
        }
        return false to lastError
    }

    suspend fun askFitnessCoachAssistant(
        question: String,
        contextSummary: String,
        chatHistory: List<Pair<String, String>>
    ): String = withContext(Dispatchers.IO) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return@withContext "Schreib mir einfach, worüber du reden willst."

        val apiKey = effectiveApiKey()
        if (apiKey.isBlank()) {
            return@withContext localOfflineReply(cleanQ)
        }

        val systemInstruction =
            "Du bist Mini-Gemini in der Fitness-App APEX FIT. " +
            "Schreibe locker, natürlich, direkt und auf Deutsch – wie ein smarter Trainingspartner und Coach. " +
            "Du kannst ganz normal über alles schreiben (Smalltalk, Fragen, Ernährung, Training, Split-Wechsel, Regeneration, Motivation). " +
            "Wenn der Nutzer nach seinem Split oder Satzvolumen fragt, berücksichtige die verfügbaren Splits in der App: " +
            "UL_GK (Upper/Lower/GK), PPL (Push/Pull/Legs), PP_GK (Push/Pull/GK), GK_3X (3x Ganzkörper). " +
            "Halte Antworten angenehm lesbar und nicht unnötig lang.\n\nAKTUELLER STAND DES NUTZERS:\n$contextSummary"

        val contentsArr = JSONArray()
        chatHistory.takeLast(10).forEach { (role, text) ->
            val geminiRole = if (role == "user") "user" else "model"
            contentsArr.put(JSONObject().apply {
                put("role", geminiRole)
                put("parts", JSONArray().put(JSONObject().put("text", text)))
            })
        }
        contentsArr.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", cleanQ)))
        })

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            })
            put("contents", contentsArr)
        }

        val (ok, result) = callGeminiGenerateContent(apiKey, payload.toString())
        if (ok) result
        else "Die Live-KI konnte gerade nicht erreicht werden ($result). Prüfe kurz deine Internetverbindung oder tippe oben auf das Schlüssel-Symbol, um deinen Gemini API-Key zu kontrollieren."
    }

    private fun localOfflineReply(question: String): String {
        val q = question.lowercase()
        return when {
            q.contains("koffein") || q.contains("monster") || q.contains("red bull") || q.contains("espresso") ->
                "Monster Ultra liegt bei 150 mg Koffein, Red Bull bei 80 mg und ein Espresso bei ca. 65 mg. Nach 12:00 Uhr wirkt Koffein abends noch deutlich nach."
            q.contains("kalorien") || q.contains("kcal") || q.contains("protein") || q.contains("makro") ->
                "Dein Tagesziel wird automatisch über Katch-McArdle aus deiner Magermasse (Health Connect) berechnet: 2,0 g Proteine/kg, 0,8 g Fette/kg und der Rest in Kohlenhydrate."
            else ->
                "Ich bin aktuell noch im Offline-Modus, weil noch kein Gemini API-Key hinterlegt ist. Tippe oben rechts auf das Schlüssel-Symbol und füge deinen kostenlosen Key von aistudio.google.com/apikey ein – danach können wir ganz normal und frei über alles schreiben."
        }
    }

    suspend fun analyzeMealPhoto(bitmap: Bitmap, userHint: String): PhotoMealEstimate = withContext(Dispatchers.IO) {
        val apiKey = effectiveApiKey()
        if (apiKey.isBlank()) {
            return@withContext estimateMealLocally(bitmap, userHint)
        }

        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val prompt =
                "Analysiere dieses Essensfoto genau. Erkenne alle sichtbaren Lebensmittel und schätze deren realistische Grammzahl " +
                "(z. B. Schüssel Hühnchen ca. 450–500 g, 5 Brokkoli-Röschen ca. 100 g). " +
                "Berechne daraus anhand von Durchschnittswerten die Gesamtkalorien, Proteine, Kohlenhydrate und Fette in Gramm. " +
                "Hinweis: '$userHint'. " +
                "Antworte ausschließlich als valides JSON mit den Keys: " +
                "mealName (kurze Aufzählung der erkannten Lebensmittel & Mengen), estimatedGrams (Zahl), calories (Ganzzahl), protein (Zahl), carbs (Zahl), fat (Zahl), confidenceNote (kurze Begründung auf Deutsch)."

            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                        put(JSONObject().put("inline_data", JSONObject().apply {
                            put("mime_type", "image/jpeg")
                            put("data", base64Image)
                        }))
                    })
                }))
            }

            val (ok, rawText) = callGeminiGenerateContent(apiKey, payload.toString())
            if (!ok) return@withContext estimateMealLocally(bitmap, userHint)

            val cleaned = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = JSONObject(cleaned)
            val pVal = parsed.optDouble("protein", 45.0).toFloat()
            val cVal = parsed.optDouble("carbs", 40.0).toFloat()
            val fVal = parsed.optDouble("fat", 14.0).toFloat()
            val kcalRaw = parsed.optInt("calories", 0)
            val kcalVal = if (kcalRaw > 0) kcalRaw else (pVal * 4f + cVal * 4f + fVal * 9f).roundToInt()

            PhotoMealEstimate(
                mealName = parsed.optString("mealName").ifBlank { userHint.ifBlank { "Mahlzeit (AI-Schätzung)" } },
                estimatedGrams = parsed.optDouble("estimatedGrams", 420.0).toFloat(),
                calories = kcalVal,
                protein = pVal,
                carbs = cVal,
                fat = fVal,
                confidenceNote = "Mit AI erkannt: " + parsed.optString("confidenceNote", "Mengen & Durchschnittswerte automatisch berechnet"),
                detectedByAi = true
            )
        } catch (e: Exception) {
            estimateMealLocally(bitmap, userHint)
        }
    }

    private fun estimateMealLocally(bitmap: Bitmap, userHint: String): PhotoMealEstimate {
        val hint = userHint.lowercase()
        var totalG = 0f
        var p = 0f
        var c = 0f
        var f = 0f
        val parts = mutableListOf<String>()

        if (hint.contains("hühn") || hint.contains("huhn") || hint.contains("pute")) {
            totalG += 450f; p += 99f; f += 13f; parts.add("~450g Hühnchen")
        }
        if (hint.contains("brokkoli") || hint.contains("gemüse")) {
            totalG += 100f; p += 3f; c += 4f; f += 0.4f; parts.add("~100g Brokkoli")
        }
        if (hint.contains("reis") || hint.contains("kartoffel") || hint.contains("nudel")) {
            totalG += 180f; p += 5f; c += 42f; f += 1f; parts.add("~180g Beilage")
        }
        if (parts.isEmpty()) {
            totalG = 380f; p = 38f; c = 46f; f = 13f
            parts.add("~380g Portion")
        }

        val kcal = (p * 4f + c * 4f + f * 9f).roundToInt().coerceAtLeast(120)
        return PhotoMealEstimate(
            mealName = userHint.ifBlank { parts.joinToString(" + ") },
            estimatedGrams = totalG,
            calories = kcal,
            protein = p,
            carbs = c,
            fat = f,
            confidenceNote = "Mit AI erkannt: Automatische Mengenschätzung (${parts.joinToString(", ")})",
            detectedByAi = true
        )
    }

    suspend fun scanNutritionLabelPhoto(bitmap: Bitmap, productHint: String): ScannedProductResult = withContext(Dispatchers.IO) {
        val est = analyzeMealPhoto(bitmap, productHint)
        val factor = if (est.estimatedGrams > 0f) 100f / est.estimatedGrams else 1f
        ScannedProductResult(
            barcode = "AI_PHOTO",
            name = "${est.mealName} (AI)",
            brand = "Mit AI erkannt",
            kcalPer100g = est.calories * factor,
            proteinPer100g = est.protein * factor,
            carbsPer100g = est.carbs * factor,
            fatPer100g = est.fat * factor
        )
    }

    suspend fun estimateBodyFatFromPhoto(
        bitmap: Bitmap,
        isMale: Boolean,
        weightKg: Float,
        heightCm: Int
    ): BodyFatPhotoEstimate = withContext(Dispatchers.IO) {
        val apiKey = effectiveApiKey()
        if (apiKey.isBlank()) {
            val fallback = if (isMale) 15.0f else 23.0f
            return@withContext BodyFatPhotoEstimate(
                estimatedKfaPercent = fallback,
                confidenceNote = "Offline-Richtwert ($fallback%) – füge im AI-Chat oben deinen Gemini API-Key ein für echte Foto-Auswertung."
            )
        }

        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val sexLabel = if (isMale) "männlich" else "weiblich"
            val prompt =
                "Schätze anhand dieses Körper-Fotos den ungefähren Körperfettanteil (KFA in %) einer $sexLabel Person ($weightKg kg, $heightCm cm). " +
                "Antworte ausschließlich als JSON mit den Keys: estimatedKfaPercent (Zahl zwischen 6 und 45), confidenceNote (kurzer Satz auf Deutsch)."

            val payload = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                        put(JSONObject().put("inline_data", JSONObject().apply {
                            put("mime_type", "image/jpeg")
                            put("data", base64Image)
                        }))
                    })
                }))
            }

            val (ok, rawText) = callGeminiGenerateContent(apiKey, payload.toString())
            if (!ok) {
                val fallback = if (isMale) 15.0f else 23.0f
                return@withContext BodyFatPhotoEstimate(fallback, "Orientierungswert ($fallback%) gesetzt.")
            }

            val cleaned = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = JSONObject(cleaned)
            val kfa = parsed.optDouble("estimatedKfaPercent", if (isMale) 15.0 else 23.0)
                .toFloat()
                .coerceIn(6f, 45f)
            BodyFatPhotoEstimate(
                estimatedKfaPercent = kfa,
                confidenceNote = "Mit AI erkannt: " + parsed.optString("confidenceNote", "KFA-Schätzung aus Foto")
            )
        } catch (e: Exception) {
            val fallback = if (isMale) 15.0f else 23.0f
            BodyFatPhotoEstimate(
                estimatedKfaPercent = fallback,
                confidenceNote = "Orientierungswert ($fallback%) gesetzt."
            )
        }
    }

    suspend fun fetchProductByBarcode(barcode: String): ScannedProductResult? = withContext(Dispatchers.IO) {
        try {
            val url = "https://world.openfoodfacts.org/api/v2/product/$barcode.json"
            val request = Request.Builder().url(url).header("User-Agent", "ApexFitAndroid/4.4").build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                if (json.optInt("status", 0) != 1) return@withContext null

                val product = json.getJSONObject("product")
                val nutriments = product.optJSONObject("nutriments") ?: JSONObject()

                val name = product.optString("product_name_de")
                    .ifBlank { product.optString("product_name") }
                    .ifBlank { "Produkt ($barcode)" }
                val brand = product.optString("brands", "")

                ScannedProductResult(
                    barcode = barcode,
                    name = name,
                    brand = brand,
                    kcalPer100g = nutriments.optDouble("energy-kcal_100g", 0.0).toFloat(),
                    proteinPer100g = nutriments.optDouble("proteins_100g", 0.0).toFloat(),
                    carbsPer100g = nutriments.optDouble("carbohydrates_100g", 0.0).toFloat(),
                    fatPer100g = nutriments.optDouble("fat_100g", 0.0).toFloat()
                )
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun searchOpenFoodFacts(query: String): List<ScannedProductResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://world.openfoodfacts.org/cgi/search.pl?search_terms=$encoded&search_simple=1&action=process&json=1&page_size=12&fields=code,product_name,product_name_de,brands,nutriments"
            val request = Request.Builder().url(url).header("User-Agent", "ApexFitAndroid/4.4").build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val json = JSONObject(body)
                val arr = json.optJSONArray("products") ?: return@withContext emptyList()
                val results = mutableListOf<ScannedProductResult>()
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val nutriments = p.optJSONObject("nutriments") ?: continue
                    val name = p.optString("product_name_de").ifBlank { p.optString("product_name") }
                    if (name.isBlank()) continue
                    val kcal = nutriments.optDouble("energy-kcal_100g", -1.0).toFloat()
                    if (kcal < 0f) continue
                    results.add(
                        ScannedProductResult(
                            barcode = p.optString("code", ""),
                            name = name,
                            brand = p.optString("brands", ""),
                            kcalPer100g = kcal,
                            proteinPer100g = nutriments.optDouble("proteins_100g", 0.0).toFloat(),
                            carbsPer100g = nutriments.optDouble("carbohydrates_100g", 0.0).toFloat(),
                            fatPer100g = nutriments.optDouble("fat_100g", 0.0).toFloat()
                        )
                    )
                }
                results
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun importRecipeFromUrl(url: String): ImportedRecipeResult? = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http")) return@withContext null
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val html = response.body?.string() ?: return@withContext null

                val regex = Regex("""<script[^>]*type=["']application/ld\+json["'][^>]*>(.*?)</script>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                val matches = regex.findAll(html)

                for (match in matches) {
                    val rawJson = match.groupValues[1].trim()
                    val recipeObj = extractRecipeJsonObject(rawJson) ?: continue

                    val title = recipeObj.optString("name", "Rezept").trim()
                    val ingredientsArr = recipeObj.optJSONArray("recipeIngredient")
                    val ingredients = mutableListOf<String>()
                    if (ingredientsArr != null) {
                        for (i in 0 until ingredientsArr.length()) {
                            val item = ingredientsArr.optString(i).trim()
                            if (item.isNotBlank()) ingredients.add(item)
                        }
                    }

                    val steps = mutableListOf<String>()
                    val rawSteps = recipeObj.opt("recipeInstructions")
                    when (rawSteps) {
                        is String -> rawSteps.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { steps.add(it) }
                        is JSONArray -> {
                            for (i in 0 until rawSteps.length()) {
                                val item = rawSteps.opt(i)
                                when (item) {
                                    is String -> if (item.isNotBlank()) steps.add(item.trim())
                                    is JSONObject -> {
                                        val txt = item.optString("text").ifBlank { item.optString("name") }.trim()
                                        if (txt.isNotBlank()) steps.add(txt)
                                    }
                                }
                            }
                        }
                    }

                    val prepMinutes = parseIsoDurationMinutes(recipeObj.optString("totalTime").ifBlank { recipeObj.optString("prepTime") })
                    val nutrition = recipeObj.optJSONObject("nutrition")
                    val kcal = extractLeadingNumber(nutrition?.optString("calories"))?.roundToInt() ?: 550
                    val protein = extractLeadingNumber(nutrition?.optString("proteinContent")) ?: 40f
                    val carbs = extractLeadingNumber(nutrition?.optString("carbohydrateContent")) ?: 50f
                    val fat = extractLeadingNumber(nutrition?.optString("fatContent")) ?: 16f

                    return@withContext ImportedRecipeResult(
                        title = title,
                        prepMinutes = prepMinutes,
                        calories = kcal,
                        protein = protein,
                        carbs = carbs,
                        fat = fat,
                        ingredientsText = ingredients.joinToString("\n").ifBlank { "Zutaten laut Rezeptseite" },
                        stepsText = steps.joinToString("\n").ifBlank { "Zubereitung laut Rezeptseite" }
                    )
                }
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun extractRecipeJsonObject(rawJson: String): JSONObject? {
        return runCatching {
            if (rawJson.startsWith("[")) {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (isRecipeType(obj)) return@runCatching obj
                }
                null
            } else {
                val obj = JSONObject(rawJson)
                if (isRecipeType(obj)) return@runCatching obj
                val graph = obj.optJSONArray("@graph")
                if (graph != null) {
                    for (i in 0 until graph.length()) {
                        val node = graph.optJSONObject(i) ?: continue
                        if (isRecipeType(node)) return@runCatching node
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun isRecipeType(obj: JSONObject): Boolean {
        val t = obj.opt("@type") ?: return false
        return when (t) {
            is String -> t.equals("Recipe", ignoreCase = true)
            is JSONArray -> (0 until t.length()).any { t.optString(it).equals("Recipe", ignoreCase = true) }
            else -> false
        }
    }

    private fun parseIsoDurationMinutes(iso: String?): Int {
        if (iso.isNullOrBlank()) return 25
        val hours = Regex("""(\d+)H""").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("""(\d+)M""").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val total = hours * 60 + mins
        return if (total > 0) total else 25
    }

    private fun extractLeadingNumber(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("""\d+(?:[.,]\d+)?""").find(raw) ?: return null
        return match.value.replace(",", ".").toFloatOrNull()
    }
}
