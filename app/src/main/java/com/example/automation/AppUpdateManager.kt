package com.example.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.data.local.MarketingDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppUpdateReleaseInfo(
    val tagName: String,
    val versionName: String,
    val remoteVersionCode: Int?,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object NoRepoConfigured : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val currentVersion: String) : AppUpdateUiState
    data class UpdateAvailable(val release: AppUpdateReleaseInfo) : AppUpdateUiState
    data class Downloading(val release: AppUpdateReleaseInfo, val progressPercent: Int) : AppUpdateUiState
    data class ReadyToInstall(
        val release: AppUpdateReleaseInfo,
        val apkPath: String,
        val needsInstallPermission: Boolean
    ) : AppUpdateUiState
    data class Error(val message: String) : AppUpdateUiState
}

object AppUpdateManager {
    private const val TAG = "AppUpdateManager"
    private val VERSION_CODE_REGEX = Regex("""\[versionCode:(\d+)]""")
    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun normalizeGithubRepo(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')

        if (trimmed.isBlank()) return ""
        val parts = trimmed.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val slug = "${parts[0]}/${parts[1]}"
        return if (REPO_SLUG_REGEX.matches(slug)) slug else ""
    }

    fun resolveEffectiveRepo(savedRepo: String): String {
        return normalizeGithubRepo(savedRepo).ifBlank {
            normalizeGithubRepo(BuildConfig.GITHUB_REPO)
        }
    }

    fun isRemoteVersionNewer(
        remoteTag: String,
        remoteVersionCode: Int?,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): Boolean {
        if (remoteVersionCode != null && remoteVersionCode > 0) {
            return remoteVersionCode > currentVersionCode
        }
        val remoteParts = parseNumericVersion(remoteTag)
        val localParts = parseNumericVersion(currentVersionName)
        if (remoteParts.isEmpty() || localParts.isEmpty()) {
            return remoteTag.trim().removePrefix("v") != currentVersionName.trim().removePrefix("v")
        }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    private fun parseNumericVersion(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split('.', '-', '_').mapNotNull { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    suspend fun fetchLatestRelease(repoSlug: String): Result<AppUpdateReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanSlug = normalizeGithubRepo(repoSlug)
            require(cleanSlug.isNotBlank()) { "Formato inválido. Usa usuario/repositorio." }

            val request = Request.Builder()
                .url("https://api.github.com/repos/$cleanSlug/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MaxBotAds-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    error("Aún no hay ninguna compilación publicada (Release) en $cleanSlug.")
                }
                if (!response.isSuccessful) {
                    error("GitHub respondió ${response.code}. Verifica tu conexión o el repositorio.")
                }
                val rawBody = response.body?.string().orEmpty()
                val json = JSONObject(rawBody)
                val tagName = json.optString("tag_name").trim()
                val releaseTitle = json.optString("name").ifBlank { "MaxBot Ads $tagName" }
                val bodyText = json.optString("body").orEmpty()
                val remoteVersionCode = VERSION_CODE_REGEX.find(bodyText)?.groupValues?.getOrNull(1)?.toIntOrNull()
                val cleanNotes = bodyText.replace(VERSION_CODE_REGEX, "").trim()

                val assets = json.optJSONArray("assets")
                var apkAsset: JSONObject? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        val assetName = item.optString("name")
                        if (assetName.endsWith(".apk", ignoreCase = true)) {
                            apkAsset = item
                            break
                        }
                    }
                }
                if (apkAsset == null) {
                    error("El Release $tagName aún no tiene archivo .apk adjunto.")
                }

                val apkUrl = apkAsset.optString("browser_download_url")
                if (apkUrl.isBlank()) {
                    error("No se encontró enlace de descarga para el APK.")
                }

                val info = AppUpdateReleaseInfo(
                    tagName = tagName,
                    versionName = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName },
                    remoteVersionCode = remoteVersionCode,
                    releaseTitle = releaseTitle,
                    releaseNotes = cleanNotes,
                    apkUrl = apkUrl,
                    apkFileName = apkAsset.optString("name", "MaxBot-Ads-update.apk"),
                    apkSizeBytes = apkAsset.optLong("size", 0L)
                )

                val newer = isRemoteVersionNewer(
                    remoteTag = info.tagName,
                    remoteVersionCode = info.remoteVersionCode
                )
                if (newer) info else null
            }
        }
    }

    suspend fun downloadApkUpdate(
        context: Context,
        release: AppUpdateReleaseInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.name.endsWith(".apk") || existing.name.endsWith(".part")) {
                    existing.delete()
                }
            }

            val partFile = File(updatesDir, "MaxBot-Ads-update.apk.part")
            val finalFile = File(updatesDir, "MaxBot-Ads-update.apk")

            val request = Request.Builder()
                .url(release.apkUrl)
                .header("User-Agent", "MaxBotAds-Android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No se pudo descargar el APK (HTTP ${response.code}).")
                }
                val body = response.body ?: error("Respuesta vacía al descargar el APK.")
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: release.apkSizeBytes

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReported = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            onProgress(100)
            finalFile
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun launchApkInstaller(context: Context, apkPath: String): Result<Unit> = runCatching {
        val file = File(apkPath)
        require(file.exists() && file.length() > 0L) {
            "El archivo de actualización ya no está en caché. Descárgalo nuevamente."
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}

object AppUpdateNotificationHelper {
    const val CHANNEL_ID = "maxbot_app_updates_v1"
    const val EXTRA_OPEN_UPDATE_DIALOG = "open_app_update_dialog"
    private const val PREFS_NAME = "maxbot_update_prefs"
    private const val KEY_LAST_NOTIFIED_TAG = "last_notified_tag"
    private const val UPDATE_NOTIF_ID = 7077

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.update_notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.update_notif_channel_desc)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    fun notifyIfNewRelease(context: Context, release: AppUpdateReleaseInfo) {
        if (!CampaignNotificationHelper.hasNotificationPermission(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastTag = prefs.getString(KEY_LAST_NOTIFIED_TAG, "")
        if (lastTag == release.tagName) return

        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIF_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val sizeInfo = AppUpdateManager.formatSizeMb(release.apkSizeBytes)
        val subtitle = buildString {
            append("Nueva versión ${release.tagName} disponible")
            if (sizeInfo.isNotBlank()) append(" ($sizeInfo)")
            append(". Toca para descargar e instalar.")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("🚀 Actualización lista para MaxBot Ads")
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.stat_sys_download_done,
                "Descargar e instalar",
                pendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIF_ID, notification)
            prefs.edit().putString(KEY_LAST_NOTIFIED_TAG, release.tagName).apply()
        } catch (e: SecurityException) {
            Log.w("AppUpdateNotif", "Notification permission missing: ${e.message}")
        }
    }
}

class AppUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val savedRepo = runCatching {
            MarketingDatabase.getInstance(applicationContext)
                .marketingDao()
                .getMarketConfigOnce()
                ?.githubRepo
                .orEmpty()
        }.getOrDefault("")

        val effectiveRepo = AppUpdateManager.resolveEffectiveRepo(savedRepo)
        if (effectiveRepo.isBlank()) return Result.success()

        val release = AppUpdateManager.fetchLatestRelease(effectiveRepo).getOrNull()
        if (release != null) {
            AppUpdateNotificationHelper.notifyIfNewRelease(applicationContext, release)
        }
        return Result.success()
    }
}

object AppUpdateScheduler {
    private const val UNIQUE_WORK_NAME = "maxbot_periodic_update_check"

    fun schedulePeriodicChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<AppUpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
