package com.apexfit.app.network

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
    val confidenceNote: String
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
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    suspend fun estimateBodyFatFromPhoto(
        bitmap: Bitmap,
        isMale: Boolean,
        weightKg: Float,
        heightCm: Int
    ): BodyFatPhotoEstimate = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            val fallback = if (isMale) 15.0f else 23.0f
            return@withContext BodyFatPhotoEstimate(
                estimatedKfaPercent = fallback,
                confidenceNote = "Kein GEMINI_API_KEY gesetzt – Richtwert ($fallback%). Regler oder Maßband-KFA nutzbar."
            )
        }

        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val sexLabel = if (isMale) "männlich" else "weiblich"
            val prompt =
                "Schätze anhand dieses Körper-Check-in-Fotos den ungefähren Körperfettanteil (KFA in %) einer $sexLabel Person ($weightKg kg, $heightCm cm). " +
                "Gib eine realistische, sachliche Orientierungsschätzung (keine medizinische Diagnose). " +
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

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: throw IllegalStateException("Leere Antwort")
                val root = JSONObject(raw)
                val text = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                val parsed = JSONObject(text)
                val kfa = parsed.optDouble("estimatedKfaPercent", if (isMale) 15.0 else 23.0)
                    .toFloat()
                    .coerceIn(6f, 45f)
                BodyFatPhotoEstimate(
                    estimatedKfaPercent = kfa,
                    confidenceNote = parsed.optString("confidenceNote", "KI-Schätzung aus Foto erstellt")
                )
            }
        } catch (e: Exception) {
            val fallback = if (isMale) 15.0f else 23.0f
            BodyFatPhotoEstimate(
                estimatedKfaPercent = fallback,
                confidenceNote = "Foto-Schätzung nicht möglich (${e.localizedMessage ?: "Fehler"}) – Startwert $fallback% gesetzt."
            )
        }
    }

    suspend fun askFitnessCoachAssistant(
        question: String,
        contextSummary: String,
        chatHistory: List<Pair<String, String>>
    ): String = withContext(Dispatchers.IO) {
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return@withContext "Stell mir gerne eine Frage zu Training, Ernährung, Makros, Schlaf oder Koffein."

        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext localFitnessAssistantReply(cleanQ, contextSummary)
        }

        try {
            val systemInstruction =
                "Du bist APEX MINI-GEMINI, ein direkter, praxisnaher Fitness-, Ernährungs- und Trainings-Coach in einer nativen Android-App auf Deutsch. " +
                "Antworte kurz, klar und konkret ohne Floskeln. Nutze die aktuellen Nutzerdaten aus dem Kontext, wenn relevant.\n\n" +
                "AKTUELLER NUTZERKONTEXT:\n$contextSummary"

            val contentsArr = JSONArray()
            chatHistory.takeLast(6).forEach { (role, text) ->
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

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: throw IllegalStateException("Leere Antwort")
                if (!resp.isSuccessful) {
                    return@withContext localFitnessAssistantReply(cleanQ, contextSummary) +
                        "\n\n(Hinweis: Gemini-API lieferte Status ${resp.code}, lokale Coach-Antwort aktiv.)"
                }
                val root = JSONObject(raw)
                val reply = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()

                if (!reply.isNullOrBlank()) reply else localFitnessAssistantReply(cleanQ, contextSummary)
            }
        } catch (e: Exception) {
            localFitnessAssistantReply(cleanQ, contextSummary) +
                "\n\n(Offline-/Fallback-Modus: ${e.localizedMessage ?: "keine Verbindung"})"
        }
    }

    private fun localFitnessAssistantReply(question: String, contextSummary: String): String {
        val q = question.lowercase()
        return when {
            q.contains("koffein") || q.contains("monster") || q.contains("red bull") || q.contains("espresso") || q.contains("schlaf") ->
                "Koffein-Tipp (5h Halbwertszeit): Eine Dose Monster hat ca. 160 mg, Red Bull ca. 80 mg und ein Espresso ca. 65 mg. " +
                "Alles nach 12:00 Uhr reduziert bis zum Schlafengehen nur langsam – halte den Abend-Restwert idealerweise unter ~50 mg für guten Tiefschlaf.\n\n" +
                "Dein Stand: $contextSummary"
            q.contains("protein") || q.contains("makro") || q.contains("kalorien") || q.contains("essen") || q.contains("cut") || q.contains("bulk") ->
                "Makro-Kompass: Mit 2,0 g Protein/kg und 0,8 g Fett/kg deckst du Muskelaufbau bzw. -erhalt ab, den Rest füllen Kohlenhydrate für Training & Regeneration. " +
                "Bei Stillstand über 14 Tage im 7-Tage-Gewichtsschnitt helfen meist ±150 kcal statt hektischer Wechsel.\n\n" +
                "Dein Stand: $contextSummary"
            q.contains("trizeps") || q.contains("rücken") || q.contains("ruecken") || q.contains("quad") || q.contains("satz") || q.contains("training") || q.contains("plateau") ->
                "Trainings-Kompass: Wenn Quads viel Volumen fressen, aber Rücken und Trizeps nachziehen sollen, kürze Quad-Sätze moderat und lege saubere Sätze mit 1–2 RIR auf Zug- und Trizeps-Übungen. " +
                "Steigere das Gewicht, sobald du im oberen Wiederholungsbereich sauber am Ziel bist.\n\n" +
                "Dein Stand: $contextSummary"
            else ->
                "Kein GEMINI_API_KEY hinterlegt – hier ist die lokale Coach-Einschätzung zu deiner Frage:\n" +
                "• Fokus auf Konstanz, saubere Technik (1–2 RIR), ausreichend Protein/Wasser und Schlaf.\n" +
                "• Aktueller Kontext: $contextSummary\n\n" +
                "Tipp: Hinterlege in GitHub Secrets den Key GEMINI_API_KEY, damit die volle Gemini-KI antwortet."
        }
    }

    suspend fun scanNutritionLabelPhoto(bitmap: Bitmap, productHint: String): ScannedProductResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext ScannedProductResult(
                barcode = "LABEL_OCR",
                name = productHint.ifBlank { "Gescanntes Produkt (Demo – bitte prüfen)" },
                brand = "Nährwert-Scan",
                kcalPer100g = 365f,
                proteinPer100g = 12.0f,
                carbsPer100g = 62.0f,
                fatPer100g = 6.5f
            )
        }

        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val prompt =
                "Lies die Nährwerttabelle auf diesem Produktfoto aus (Werte pro 100g oder 100ml). " +
                "Produkthinweis vom Nutzer: '$productHint'. " +
                "Antworte ausschließlich als valides JSON mit exakt diesen Keys: " +
                "name (Produktname falls erkennbar sonst Hinweis), brand (Marke falls erkennbar sonst ''), " +
                "kcalPer100g (Zahl), proteinPer100g (Zahl), carbsPer100g (Zahl), fatPer100g (Zahl)."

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

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: throw IllegalStateException("Leere Antwort")
                val root = JSONObject(raw)
                val text = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                val parsed = JSONObject(text)
                ScannedProductResult(
                    barcode = "LABEL_OCR",
                    name = parsed.optString("name").ifBlank { productHint.ifBlank { "Gescanntes Produkt" } },
                    brand = parsed.optString("brand", ""),
                    kcalPer100g = parsed.optDouble("kcalPer100g", 0.0).toFloat(),
                    proteinPer100g = parsed.optDouble("proteinPer100g", 0.0).toFloat(),
                    carbsPer100g = parsed.optDouble("carbsPer100g", 0.0).toFloat(),
                    fatPer100g = parsed.optDouble("fatPer100g", 0.0).toFloat()
                )
            }
        } catch (e: Exception) {
            ScannedProductResult(
                barcode = "LABEL_OCR",
                name = productHint.ifBlank { "Produkt (bitte Werte prüfen)" },
                brand = "",
                kcalPer100g = 0f,
                proteinPer100g = 0f,
                carbsPer100g = 0f,
                fatPer100g = 0f
            )
        }
    }

    suspend fun fetchProductByBarcode(barcode: String): ScannedProductResult? = withContext(Dispatchers.IO) {
        try {
            val url = "https://world.openfoodfacts.org/api/v2/product/$barcode.json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ApexFitAndroid/3.6")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                if (json.optInt("status", 0) != 1) return@withContext null

                val product = json.getJSONObject("product")
                val nutriments = product.optJSONObject("nutriments") ?: JSONObject()

                val name = product.optString("product_name_de")
                    .ifBlank { product.optString("product_name") }
                    .ifBlank { "Unbekanntes Produkt ($barcode)" }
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
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ApexFitAndroid/3.6")
                .build()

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

                    val title = recipeObj.optString("name", "Chefkoch Rezept").trim()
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

                    val prepMinutes = parseIsoDurationMinutes(
                        recipeObj.optString("totalTime").ifBlank { recipeObj.optString("prepTime") }
                    )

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
        val hours = Regex("(\d+)H").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val mins = Regex("(\d+)M").find(iso)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val total = hours * 60 + mins
        return if (total > 0) total else 25
    }

    private fun extractLeadingNumber(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val match = Regex("\d+(?:[.,]\d+)?").find(raw) ?: return null
        return match.value.replace(",", ".").toFloatOrNull()
    }

    suspend fun analyzeMealPhoto(bitmap: Bitmap, userHint: String): PhotoMealEstimate = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext PhotoMealEstimate(
                mealName = userHint.ifBlank { "Erkannte Mahlzeit (Demo-Schätzung)" },
                estimatedGrams = 450f,
                calories = 640,
                protein = 52f,
                carbs = 58f,
                fat = 20f,
                confidenceNote = "Hinweis: Hinterlege GEMINI_API_KEY in GitHub Secrets für Live-KI-Fotoerkennung."
            )
        }

        try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

            val prompt = "Analysiere dieses Essensfoto und schätze realistische Gesamtgramm und Nährwerte. Zusatzhinweis: '$userHint'. Antworte ausschließlich als JSON mit den Keys: mealName, estimatedGrams, calories, protein, carbs, fat, confidenceNote."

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

            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string() ?: throw IllegalStateException("Leere Antwort")
                val root = JSONObject(raw)
                val text = root.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()

                val parsed = JSONObject(text)
                PhotoMealEstimate(
                    mealName = parsed.optString("mealName", "Mahlzeit"),
                    estimatedGrams = parsed.optDouble("estimatedGrams", 400.0).toFloat(),
                    calories = parsed.optInt("calories", 550),
                    protein = parsed.optDouble("protein", 40.0).toFloat(),
                    carbs = parsed.optDouble("carbs", 50.0).toFloat(),
                    fat = parsed.optDouble("fat", 18.0).toFloat(),
                    confidenceNote = parsed.optString("confidenceNote", "KI-Schätzung bereit zur Anpassung")
                )
            }
        } catch (e: Exception) {
            PhotoMealEstimate(
                mealName = userHint.ifBlank { "Mahlzeit (Fallback)" },
                estimatedGrams = 400f,
                calories = 550,
                protein = 42f,
                carbs = 50f,
                fat = 18f,
                confidenceNote = "KI-Analyse fehlgeschlagen (${e.localizedMessage}) – Werte manuell anpassbar."
            )
        }
    }
}
