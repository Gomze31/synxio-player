package fr.synxio.player.data.repo

import androidx.core.net.toUri
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

/** Une version publiée, telle que décrite par l'API GitHub. */
data class Release(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val publishedAt: String,
    val digest: String? = null,
)

internal class InvalidUpdate : Exception()

internal fun Release.matches(bytes: Long, sha256: String): Boolean =
    bytes > 0 && bytes == sizeBytes && digest != null && digest.matches(Regex("[a-fA-F0-9]{64}")) &&
        digest.equals(sha256, ignoreCase = true)

sealed interface UpdateCheck {
    data class UpToDate(val latest: Release? = null) : UpdateCheck
    data class Available(val release: Release) : UpdateCheck
    data class Failed(val reason: String) : UpdateCheck
}

/**
 * Mise à jour depuis les *releases* GitHub.
 *
 * ## Pourquoi un dépôt public séparé
 *
 * Les binaires d'un dépôt privé ne sont téléchargeables qu'avec un jeton, et un jeton
 * embarqué dans un APK est extractible par quiconque récupère le fichier. Le code reste
 * donc privé, et seuls les APK sont publiés dans un dépôt public : l'application
 * n'embarque aucun secret et interroge l'API publique de GitHub.
 *
 * ## Ce que cette mécanique ne remplace pas
 *
 * `REQUEST_INSTALL_PACKAGES` est fortement restreinte par Google Play. Une application
 * distribuée sur le Play Store se met à jour par le Store, pas par ce chemin. Cet
 * updater est fait pour une distribution directe (APK partagé), pas pour cohabiter avec
 * une publication sur le Store.
 */
@Singleton
class UpdateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val http: OkHttpClient,
) {

    val isConfigured: Boolean get() = BuildConfig.UPDATE_REPO.isNotBlank()

    /** Lit la ressource dans la langue de l'app au moment de l'appel. */
    private fun string(@androidx.annotation.StringRes id: Int): String =
        AppLocale.localized(context).getString(id)

    /** Interroge la dernière version publiée et la compare à celle installée. */
    suspend fun check(): UpdateCheck = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext UpdateCheck.Failed(string(R.string.update_not_configured))

        val installed = BuildConfig.VERSION_NAME.removeSuffix("-debug")
        val channel = updateChannel(installed)
        val endpoint = if (channel == "stable") "latest" else "?per_page=100"
        val url = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases" +
            (if (channel == "stable") "/$endpoint" else endpoint)
        val body = runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
                .build()
            http.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> null  // Dépôt sans aucune release publiée.
                    !response.isSuccessful -> throw IllegalStateException("HTTP ${response.code}")
                    else -> response.body.string()
                }
            }
        }.getOrElse {
            Log.w(TAG, "Vérification impossible", it)
            return@withContext UpdateCheck.Failed(string(R.string.update_server_unreachable))
        } ?: return@withContext UpdateCheck.UpToDate()

        val release = runCatching {
            if (channel == "stable") parseRelease(body)?.takeIf { updateChannel(it.versionName) == "stable" }
            else {
                val list = JSONArray(body)
                (0 until list.length()).mapNotNull { i ->
                    val entry = list.getJSONObject(i)
                    if (entry.optBoolean("draft")) null else parseRelease(entry.toString())
                }.filter { allowedUpdate(channel, it.versionName) }.maxByOrNull { versionRank(it.versionName) }
            }
        }.getOrNull()
            ?: return@withContext UpdateCheck.Failed(string(R.string.update_no_apk))

        if (versionRank(release.versionName) > versionRank(installed)) {
            UpdateCheck.Available(release)
        } else {
            UpdateCheck.UpToDate(release.takeIf { it.versionName == installed })
        }
    }

    private fun parseRelease(body: String): Release? = runCatching {
        val json = JSONObject(body)
        val version = json.getString("tag_name").removePrefix("v")
        require(versionRank(version) >= 0)
        require(!json.optBoolean("draft"))
        require(json.optBoolean("prerelease") == (updateChannel(version) != "stable"))
        val assets = json.getJSONArray("assets")

        val files = (0 until assets.length()).mapNotNull { i ->
            assets.optJSONObject(i)?.let {
                ReleaseAsset(it.optString("name"), it.optString("browser_download_url"), it.optLong("size"))
            }
        }
        // L'APK du processeur de l'appareil (~70 Mo) plutôt que l'universel (~250 Mo).
        val apk = ReleaseAssets.pick(files, Build.SUPPORTED_ABIS.toList()) ?: return null

        require(apk.url == "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/v$version/${apk.name}")
        require(apk.size > 0)
        Release(
            versionName = version,
            notes = json.optString("body").trim(),
            apkUrl = apk.url,
            digest = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
                .firstOrNull { it.optString("browser_download_url") == apk.url }
                ?.optString("digest")?.takeIf { it.matches(Regex("sha256:[a-fA-F0-9]{64}")) }
                ?.removePrefix("sha256:") ?: return null,
            sizeBytes = apk.size,
            publishedAt = json.optString("published_at").take(10),
        )
    }.getOrNull()

    /**
     * Télécharge l'APK dans le cache, en signalant l'avancement.
     *
     * Écrit dans un fichier temporaire renommé à la fin : un téléchargement interrompu
     * laisserait sinon un APK tronqué que l'on tenterait d'installer au prochain essai.
     */
    suspend fun download(release: Release, onProgress: (Float) -> Unit): Result<File> =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
            val partial = try {
                File.createTempFile("update-", ".part", dir)
            } catch (e: java.io.IOException) {
                return@withContext Result.failure(e)
            }
            try {
                val target = File(dir, "synxio-update.apk")
                val hash = MessageDigest.getInstance("SHA-256")
                var lastPercent = -1
                val request = Request.Builder()
                    .url(release.apkUrl)
                    .header("User-Agent", USER_AGENT)
                    .build()

                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    val body = response.body
                    val total = body.contentLength().takeIf { it > 0 } ?: release.sizeBytes

                    body.byteStream().use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER)
                            var copied = 0L
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read < 0) break
                                hash.update(buffer, 0, read)
                                output.write(buffer, 0, read)
                                copied += read
                                if (total > 0) {
                                    val fraction = (copied.toFloat() / total).coerceIn(0f, 1f)
                                    val percent = (fraction * 100).toInt()
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        onProgress(fraction)
                                    }
                                }
                            }
                        }
                    }
                }

                coroutineContext.ensureActive()
                if (!release.matches(partial.length(), hash.digest().toHex())) {
                    return@withContext Result.failure(InvalidUpdate())
                }
                check(partial.renameTo(target))
                Result.success(target)
            } catch (e: Exception) {
                coroutineContext.ensureActive()
                Result.failure(e)
            } finally {
                partial.delete()
            }
        }

    /**
     * Vérifie que l'APK téléchargé vient de la même source que l'app installée : même
     * signature, ou nouvelle clé dont la lignée (rotation v3) contient la clé installée.
     * Voir [UpdateSignatures].
     *
     * Android refuserait de toute façon une mise à jour signée différemment, mais avec
     * une erreur système opaque. Échouer ici permet de dire *pourquoi* — et de ne pas
     * installer un binaire qui ne vient pas de la même source.
     */
    fun hasMatchingSignature(apk: File): Boolean = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES

        val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
        if (archive.packageName != context.packageName || archive.longVersionCode <= BuildConfig.VERSION_CODE) return false
        val downloadedInfo = archive.signingInfo
        val installedInfo = pm.getPackageInfo(context.packageName, flags).signingInfo
        if (downloadedInfo == null || installedInfo == null) return false

        // `Array<out Signature>` : `apkContentsSigners` renvoie un tableau covariant,
        // qu'un paramètre `Array<Signature>` invariant refuserait.
        val digestsOf = { signatures: Array<out android.content.pm.Signature>? ->
            signatures.orEmpty().map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).toHex() }
        }
        // La lignée n'est renseignée qu'avec un signataire unique.
        val lineage = if (downloadedInfo.hasMultipleSigners()) emptyList()
        else digestsOf(downloadedInfo.signingCertificateHistory)
        UpdateSignatures.compatible(
            installedCurrent = digestsOf(installedInfo.apkContentsSigners).toSet(),
            downloadedCurrent = digestsOf(downloadedInfo.apkContentsSigners).toSet(),
            downloadedLineage = lineage,
        )
    }.getOrElse {
        Log.w(TAG, "Comparaison de signature impossible", it)
        false
    }

    /** Vrai si l'utilisateur a autorisé l'installation d'applications depuis Synxio. */
    fun canInstall(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Intent menant au réglage système « Installer des applications inconnues ». */
    fun installPermissionIntent(): Intent =
        Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .setData("package:${context.packageName}".toUri())

    /** Intent d'installation. Android affiche sa propre confirmation, toujours. */
    fun installIntent(apk: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private companion object {
        const val TAG = "UpdateRepository"
        const val UPDATE_DIR = "updates"
        const val DOWNLOAD_BUFFER = 64 * 1024
        const val USER_AGENT = "Synxio Player"
    }
}
