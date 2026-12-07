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
    val detectedByAi: Boolean = true,
    val isFood: Boolean = true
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

    @Volatile
    private var lastWorkingModel: String? = null

    @Volatile
    private var cachedDiscoveredModels: List<String> = emptyList()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun initApiKey(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_AI, Context.MODE_PRIVATE)
        savedUserApiKey = prefs.getString(KEY_USER_GEMINI, "")?.trim().orEmpty()
    }

    fun saveUserApiKey(context: Context, key: String) {
        val clean = key.replace("\\s+".toRegex(), "").trim()
        savedUserApiKey = clean
        lastWorkingModel = null
        cachedDiscoveredModels = emptyList()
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

    private fun extractCandidateText(root: JSONObject): String? {
        val parts = root.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return null

        val nonThoughtParts = mutableListOf<String>()
        val fallbackParts = mutableListOf<String>()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val txt = part.optString("text", "").trim()
            if (txt.isEmpty()) continue
            fallbackParts.add(txt)
            if (!part.optBoolean("thought", false)) {
                nonThoughtParts.add(txt)
            }
        }
        val chosen = if (nonThoughtParts.isNotEmpty()) nonThoughtParts else fallbackParts
        return chosen.joinToString("\n").trim().takeIf { it.isNotBlank() }
    }

    private fun modelPriorityScore(name: String): Int {
        val n = name.lowercase()
        return when {
            n == "gemini-2.5-flash" -> 100
            n == "gemini-2.5-flash-lite" -> 95
            n.startsWith("gemini-3-flash") -> 92
            n.startsWith("gemini-3.0-flash") -> 90
            n.startsWith("gemini-2.5-flash-preview") -> 88
            n.startsWith("gemini-2.5-flash-lite") -> 86
            n == "gemini-2.0-flash" -> 82
            n == "gemini-2.0-flash-lite" -> 78
            n.contains("flash-lite") -> 74
            n.contains("flash") && !n.contains("thinking") -> 70
            n.contains("hydrogen") -> 65
            n.contains("pro") -> 30
            else -> 15
        }
    }

    private fun discoverAvailableModels(apiKey: String): List<String> {
        if (cachedDiscoveredModels.isNotEmpty()) return cachedDiscoveredModels
        val found = runCatching {
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models?key=$apiKey")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val raw = resp.body?.string().orEmpty()
                val arr = JSONObject(raw).optJSONArray("models") ?: return@runCatching emptyList()
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val shortName = m.optString("name", "").removePrefix("models/").trim()
                    val lower = shortName.lowercase()
                    if (!lower.startsWith("gemini-")) continue
                    if (lower.contains("embedding") || lower.contains("tts") || lower.contains("image") ||
                        lower.contains("live") || lower.contains("audio") || lower.contains("robotics") ||
                        lower.contains("transcribe") || lower.contains("omni") || lower.contains("computer-use") ||
                        lower.contains("thinking-exp") || lower.contains("veo") || lower.contains("deep-research")
                    ) continue
                    val methods = m.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerate = false
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                    if (supportsGenerate) list.add(shortName)
                }
                list.distinct().sortedByDescending { modelPriorityScore(it) }
            }
        }.getOrDefault(emptyList())

        if (found.isNotEmpty()) {
            cachedDiscoveredModels = found
        }
        return found
    }

    private fun preparePayloadForModel(basePayload: JSONObject, model: String, fastNoThinking: Boolean): String {
        val copy = JSONObject(basePayload.toString())
        if (fastNoThinking && model.lowercase().contains("2.5-flash")) {
            val genCfg = copy.optJSONObject("generationConfig") ?: JSONObject()
            genCfg.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            copy.put("generationConfig", genCfg)
        }
        return copy.toString()
    }

    private fun trySingleModel(apiKey: String, model: String, payloadJson: String): Triple<Boolean, Int, String> {
        return try {
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
                .post(payloadJson.toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.isSuccessful && raw.isNotBlank()) {
                    val text = extractCandidateText(JSONObject(raw))
                    if (!text.isNullOrBlank()) return Triple(true, resp.code, text)
                    return Triple(false, resp.code, "Leere Antwort von $model")
                }
                val apiMsg = runCatching {
                    JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                val shortMsg = when (resp.code) {
                    401, 403 -> "Ungültiger oder gesperrter API-Key (HTTP ${resp.code})"
                    400 -> if (apiMsg.isNotBlank()) "Anfragefehler (HTTP 400): ${apiMsg.take(90)}" else "Ungültige Anfrage / API-Key (HTTP 400)"
                    429 -> "Free-Limit kurz erreicht (HTTP 429) – bitte gleich nochmal testen"
                    404 -> "Modell $model nicht verfügbar (HTTP 404)"
                    else -> if (apiMsg.isNotBlank()) "HTTP ${resp.code}: ${apiMsg.take(90)}" else "HTTP ${resp.code}"
                }
                Triple(false, resp.code, shortMsg)
            }
        } catch (e: Exception) {
            Triple(false, -1, e.localizedMessage ?: "Netzwerkfehler / Zeitüberschreitung")
        }
    }

    private fun callGeminiGenerateContent(
        apiKey: String,
        basePayload: JSONObject,
        fastNoThinking: Boolean = false
    ): Pair<Boolean, String> {
        val cleanKey = apiKey.replace("\\s+".toRegex(), "").trim()

        // Direkt die real freigeschalteten Modelle des Keys ermitteln (gecached -> ~0ms ab dem 2. Aufruf)
        val liveModels = discoverAvailableModels(cleanKey)
        val candidateModels = buildList {
            lastWorkingModel?.let { add(it) }
            addAll(liveModels.take(4))
            if (liveModels.isEmpty()) {
                add("gemini-2.5-flash")
                add("gemini-2.5-flash-lite")
                add("gemini-3-flash-preview")
                add("gemini-2.0-flash")
            }
        }.distinct().take(4)

        var lastError = ""
        for (model in candidateModels) {
            val payloadStr = preparePayloadForModel(basePayload, model, fastNoThinking)
            var (ok, code, msg) = trySingleModel(cleanKey, model, payloadStr)

            // Falls ein Modell thinkingConfig/generationConfig nicht mag (HTTP 400), einmal pur ohne Zusatzfelder probieren
            if (!ok && code == 400 && fastNoThinking && model.lowercase().contains("2.5-flash")) {
                val plainRetry = trySingleModel(cleanKey, model, basePayload.toString())
                ok = plainRetry.first
                code = plainRetry.second
                msg = plainRetry.third
            }

            if (ok) {
                lastWorkingModel = model
                return true to msg
            }
            lastError = msg
            if (code == 401 || code == 403) {
                return false to msg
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
            "GK_2X (2x Ganzkörper), GK_3X (3x Ganzkörper), UL_GK (Upper/Lower/GK), PPL (Push/Pull/Legs), PP_GK (Push/Pull/GK), UL_4X (Ober/Unter 4 Tage), PPL_UL_5X (5 Tage), PPL_6X (6 Tage). " +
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

        val (ok, result) = callGeminiGenerateContent(apiKey, payload, fastNoThinking = false)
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

    private fun scaleBitmapForAi(src: Bitmap, maxDimension: Int = 1024): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxDimension) return src
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val stripped = raw
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(stripped.substring(start, end + 1)) }.getOrNull()
    }

    private fun parseIsFoodFlag(parsed: JSONObject): Boolean {
        val key = when {
            parsed.has("isFood") -> "isFood"
            parsed.has("is_food") -> "is_food"
            else -> null
        } ?: return true
        val rawVal = parsed.opt(key)
        return when (rawVal) {
            is Boolean -> rawVal
            is String -> rawVal.equals("true", ignoreCase = true) || rawVal == "1" || rawVal.equals("ja", ignoreCase = true)
            is Number -> rawVal.toInt() != 0
            else -> true
        }
    }

    suspend fun analyzeMealPhoto(bitmap: Bitmap, userHint: String): PhotoMealEstimate = withContext(Dispatchers.IO) {
        val apiKey = effectiveApiKey()
        if (apiKey.isBlank()) {
            return@withContext PhotoMealEstimate(
                mealName = "Kein Gemini API-Key",
                estimatedGrams = 0f,
                calories = 0,
                protein = 0f,
                carbs = 0f,
                fat = 0f,
                confidenceNote = "Kein API-Key hinterlegt – tippe oben im AI-Chat auf das Schlüssel-Symbol und füge deinen kostenlosen Gemini-Key ein, damit Fotos wirklich erkannt werden.",
                detectedByAi = false,
                isFood = false
            )
        }

        try {
            val resized = scaleBitmapForAi(bitmap, 1024)
            val stream = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 82, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val hintClause = if (userHint.isNotBlank()) "Zusätzlicher Hinweis des Nutzers: '$userHint'. " else ""
            val prompt =
                "Du bist ein präziser Ernährungs-Scanner. Analysiere dieses Foto. " +
                "Erkenne alle essbaren Lebensmittel, Obst (auch ungeschält wie Bananen, Äpfel), Gemüse, Snacks, verpackte Produkte oder Getränke. " +
                "Wenn mehrere Stücke zu sehen sind (z. B. 6 Bananen), zähle sie, berechne essbares Nettogewicht und Gesamtnährwerte für alle sichtbaren Stücke und nenne die Stückzahl im mealName (z. B. '6 Bananen'). " +
                "Nur wenn definitiv KEIN Lebensmittel/Getränk auf dem Foto ist (z. B. leere Wand, Tastatur, Haustier), setze isFood=false und beschreibe kurz in confidenceNote, was stattdessen zu sehen ist. " +
                hintClause +
                "Antworte ausschließlich als valides JSON-Objekt mit genau diesen Feldern: " +
                "{\"isFood\": true, \"mealName\": \"Name auf Deutsch\", \"estimatedGrams\": 120, \"calories\": 105, \"protein\": 1.3, \"carbs\": 27.0, \"fat\": 0.4, \"confidenceNote\": \"Kurze deutsche Begründung inkl. Stückzahl/Portion\"}."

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
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 512)
                    put("responseMimeType", "application/json")
                })
            }

            val (ok, rawText) = callGeminiGenerateContent(apiKey, payload, fastNoThinking = true)
            if (!ok) {
                return@withContext PhotoMealEstimate(
                    mealName = "KI nicht erreichbar",
                    estimatedGrams = 0f,
                    calories = 0,
                    protein = 0f,
                    carbs = 0f,
                    fat = 0f,
                    confidenceNote = "Foto konnte gerade nicht ausgewertet werden ($rawText). Prüfe Internetverbindung und Gemini API-Key.",
                    detectedByAi = false,
                    isFood = false
                )
            }

            val parsed = extractJsonObject(rawText)
                ?: return@withContext PhotoMealEstimate(
                    mealName = "Auswertung fehlgeschlagen",
                    estimatedGrams = 0f,
                    calories = 0,
                    protein = 0f,
                    carbs = 0f,
                    fat = 0f,
                    confidenceNote = "Die Antwort der KI hatte ein unerwartetes Format (${rawText.take(90)}). Bitte nochmal versuchen.",
                    detectedByAi = false,
                    isFood = false
                )

            val pVal = parsed.optDouble("protein", 0.0).toFloat().coerceAtLeast(0f)
            val cVal = parsed.optDouble("carbs", 0.0).toFloat().coerceAtLeast(0f)
            val fVal = parsed.optDouble("fat", 0.0).toFloat().coerceAtLeast(0f)
            val kcalRaw = parsed.optDouble("calories", 0.0).roundToInt()
            val kcalVal = if (kcalRaw > 0) kcalRaw else (pVal * 4f + cVal * 4f + fVal * 9f).roundToInt()
            val gramsVal = parsed.optDouble("estimatedGrams", 0.0).toFloat().coerceAtLeast(0f)
            val mealNameRaw = parsed.optString("mealName", "").trim()

            val isFood = parseIsFoodFlag(parsed) || (kcalVal > 0 && mealNameRaw.isNotBlank() && !mealNameRaw.equals("Kein Essen", ignoreCase = true))
            if (!isFood) {
                return@withContext PhotoMealEstimate(
                    mealName = "Kein Essen erkannt",
                    estimatedGrams = 0f,
                    calories = 0,
                    protein = 0f,
                    carbs = 0f,
                    fat = 0f,
                    confidenceNote = parsed.optString("confidenceNote", "Auf dem Foto wurde kein Essen oder Getränk erkannt."),
                    detectedByAi = true,
                    isFood = false
                )
            }

            PhotoMealEstimate(
                mealName = mealNameRaw.ifBlank { userHint.ifBlank { "Mahlzeit (AI)" } },
                estimatedGrams = if (gramsVal > 0f) gramsVal else 100f,
                calories = kcalVal,
                protein = pVal,
                carbs = cVal,
                fat = fVal,
                confidenceNote = parsed.optString("confidenceNote", "Mengen & Durchschnittswerte automatisch geschätzt"),
                detectedByAi = true,
                isFood = true
            )
        } catch (e: Exception) {
            PhotoMealEstimate(
                mealName = "Auswertung fehlgeschlagen",
                estimatedGrams = 0f,
                calories = 0,
                protein = 0f,
                carbs = 0f,
                fat = 0f,
                confidenceNote = "Fehler bei der Foto-Auswertung: ${e.localizedMessage ?: "Unbekannter Fehler"}. Bitte nochmal versuchen.",
                detectedByAi = false,
                isFood = false
            )
        }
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
