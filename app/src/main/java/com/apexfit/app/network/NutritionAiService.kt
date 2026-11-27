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
import java.util.concurrent.TimeUnit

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

object NutritionAiService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun fetchProductByBarcode(barcode: String): ScannedProductResult? = withContext(Dispatchers.IO) {
        try {
            val url = "https://world.openfoodfacts.org/api/v2/product/$barcode.json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ApexFitAndroid/2.0")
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
                confidenceNote = "Hinweis: Hinterlege GEMINI_API_KEY in GitHub Secrets oder local.properties für Live-KI-Fotoerkennung."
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
