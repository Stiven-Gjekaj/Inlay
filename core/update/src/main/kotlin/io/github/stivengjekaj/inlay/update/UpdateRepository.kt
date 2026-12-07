package io.github.stivengjekaj.inlay.update

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.os.Build
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data class UpToDate(val version: String) : UpdateState

    data class Available(val update: AvailableUpdate) : UpdateState

    /** [progress] is from 0 to 1, or null when the size is not known. */
    data class Downloading(val update: AvailableUpdate, val progress: Float?) : UpdateState

    data class Ready(val update: AvailableUpdate, val file: File) : UpdateState

    data class Failed(val reason: Reason, val update: AvailableUpdate? = null) : UpdateState

    enum class Reason { NETWORK, DOWNLOAD, SIGNATURE }
}

/**
 * Finds a newer release of Inlay on GitHub, downloads the APK for this device, and checks that the same key signed
 * it. This follows the updater of Margin, without dependency injection.
 */
class UpdateRepository private constructor(private val context: Context) {
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()
    private val lock = Mutex()

    val installedVersion: String =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "0"

    /** A debug build has a different signature, so it cannot install a release. It never checks by itself. */
    val isDebugBuild: Boolean = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    /** Asks GitHub for the newest release now. */
    suspend fun check(): AvailableUpdate? = lock.withLock {
        _state.value = UpdateState.Checking
        val release = runCatching { withContext(Dispatchers.IO) { fetchLatest() } }.getOrElse {
            _state.value = UpdateState.Failed(UpdateState.Reason.NETWORK)
            return null
        }
        // A repository with no release yet answers 404. Then this version is the newest one.
        val update = release?.let { UpdateMath.availableUpdate(it, installedVersion, Build.SUPPORTED_ABIS.toList()) }
        _state.value = if (update == null) UpdateState.UpToDate(installedVersion) else UpdateState.Available(update)
        update
    }

    /** Downloads the APK into the cache of the app, and checks its size and its signature. */
    suspend fun download(update: AvailableUpdate): File? = lock.withLock {
        require(update.apkUrl.startsWith(UPDATE_DOWNLOAD_PREFIX)) { "The APK is not from the releases of Inlay." }
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val target = File(dir, "inlay-${update.version}.apk")
        (state.value as? UpdateState.Ready)?.takeIf { it.file == target && target.isFile }?.let { return target }
        _state.value = UpdateState.Downloading(update, 0f)
        dir.listFiles()?.forEach { it.delete() }
        val ok = runCatching { withContext(Dispatchers.IO) { fetchApk(update, target) } }.isSuccess
        if (!ok) {
            target.delete()
            _state.value = UpdateState.Failed(UpdateState.Reason.DOWNLOAD, update)
            return null
        }
        if (!UpdateMath.sameSigners(installedSigners(), archiveSigners(target))) {
            target.delete()
            _state.value = UpdateState.Failed(UpdateState.Reason.SIGNATURE, update)
            return null
        }
        _state.value = UpdateState.Ready(update, target)
        target
    }

    private fun fetchApk(update: AvailableUpdate, target: File) {
        val conn = open(update.apkUrl)
        try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: update.size.takeIf { it > 0 }
            conn.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        _state.value = UpdateState.Downloading(update, total?.let { (done.toFloat() / it).coerceIn(0f, 1f) })
                    }
                }
            }
            if (update.size > 0 && target.length() != update.size) throw IOException("The file is not complete.")
        } finally {
            conn.disconnect()
        }
    }

    private fun installedSigners(): Set<String> = digests(
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
    ).orEmpty()

    private fun archiveSigners(apk: File): Set<String>? =
        digests(context.packageManager.getPackageArchiveInfo(apk.path, PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo)

    private fun digests(info: SigningInfo?): Set<String>? {
        val signers = info?.apkContentsSigners ?: return null
        val sha = MessageDigest.getInstance("SHA-256")
        return signers.map { sig -> sha.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
    }

    private fun fetchLatest(): Release? {
        val conn = open("https://api.github.com/repos/$UPDATE_REPOSITORY/releases/latest")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (conn.responseCode == 404) return null
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            return UpdateMath.parseRelease(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Inlay/$installedVersion")
    }

    companion object {
        @Volatile private var instance: UpdateRepository? = null

        fun get(context: Context): UpdateRepository =
            instance ?: synchronized(this) { instance ?: UpdateRepository(context.applicationContext).also { instance = it } }
    }
}
