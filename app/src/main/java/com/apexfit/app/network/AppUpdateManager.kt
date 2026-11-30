package com.apexfit.app.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.apexfit.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val title: String,
    val notes: String,
    val remoteBuildNumber: Int,
    val assetApiUrl: String,
    val browserDownloadUrl: String,
    val updatedAt: String,
    val isUpdateAvailable: Boolean
)

sealed class UpdateCheckOutcome {
    data class Ready(val info: AppUpdateInfo) : UpdateCheckOutcome()
    data class NeedsAccess(val message: String) : UpdateCheckOutcome()
    data class Error(val message: String) : UpdateCheckOutcome()
}

object AppUpdateManager {
    private const val REPO_OWNER = "bernhardweingartner711-del"
    private const val REPO_NAME = "apex-fit"
    private const val PREFS_UPDATE = "apex_update_prefs_v48"
    private const val KEY_GH_TOKEN = "github_read_token"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getSavedToken(context: Context): String {
        return context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .getString(KEY_GH_TOKEN, "")
            ?.trim()
            .orEmpty()
    }

    fun saveToken(context: Context, token: String) {
        context.getSharedPreferences(PREFS_UPDATE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GH_TOKEN, token.trim())
            .apply()
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val token = getSavedToken(context)
        val url = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "ApexFitAndroid/${BuildConfig.VERSION_NAME}")
        if (token.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 404 || resp.code == 401 || resp.code == 403) {
                    return@withContext UpdateCheckOutcome.NeedsAccess(
                        "Dein GitHub-Repo ist privat (oder es gibt noch kein Release). Stelle das Repo auf Öffentlich oder hinterlege unten einen GitHub-Lesetoken."
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckOutcome.Error("GitHub-Antwort: HTTP ${resp.code}")
                }
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val title = json.optString("name", "APEX FIT Update").ifBlank { "APEX FIT Update" }
                val body = json.optString("body", "")
                val assets = json.optJSONArray("assets")

                var apkAsset: JSONObject? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        if (a.optString("name", "").endsWith(".apk", ignoreCase = true)) {
                            apkAsset = a
                            break
                        }
                    }
                }
                if (apkAsset == null) {
                    return@withContext UpdateCheckOutcome.Error("Im aktuellen Release wurde keine APK-Datei gefunden.")
                }

                val remoteBuild = Regex("""\[BUILD:(\d+)]""")
                    .find(body)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.toIntOrNull() ?: 0

                val localBuild = BuildConfig.APEX_BUILD_NUMBER
                val isNewer = remoteBuild > 0 && remoteBuild > localBuild

                val cleanNotes = body.replace(Regex("""\[BUILD:\d+]\s*"""), "").trim()
                UpdateCheckOutcome.Ready(
                    AppUpdateInfo(
                        title = title,
                        notes = cleanNotes.ifBlank { "Neue Version verfügbar." },
                        remoteBuildNumber = remoteBuild,
                        assetApiUrl = apkAsset.optString("url", ""),
                        browserDownloadUrl = apkAsset.optString("browser_download_url", ""),
                        updatedAt = apkAsset.optString("updated_at", ""),
                        isUpdateAvailable = isNewer
                    )
                )
            }
        } catch (e: Exception) {
            UpdateCheckOutcome.Error(e.localizedMessage ?: "Keine Verbindung zu GitHub")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val token = getSavedToken(context)
            val downloadUrl = if (token.isNotBlank() && info.assetApiUrl.isNotBlank()) {
                info.assetApiUrl
            } else {
                info.browserDownloadUrl
            }

            val reqBuilder = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "ApexFitAndroid/${BuildConfig.VERSION_NAME}")
            if (token.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
                reqBuilder.header("Accept", "application/octet-stream")
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "ApexFit-latest.apk")

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Download fehlgeschlagen (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Leere Datei"))
                val totalBytes = body.contentLength().coerceAtLeast(1L)
                var copied = 0L

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            onProgress((copied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
