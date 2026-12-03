package de.wikaar.wikarradio.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import de.wikaar.wikarradio.BuildConfig
import de.wikaar.wikarradio.data.AppVersion
import de.wikaar.wikarradio.data.ReleaseParser
import de.wikaar.wikarradio.data.UpdateInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val info: UpdateInfo, val progress: Float) : UpdateState
    data class Ready(val info: UpdateInfo, val file: File) : UpdateState
    /** Android must allow this app to install apps first (Settings → Install unknown apps). */
    data class NeedsPermission(val info: UpdateInfo, val file: File) : UpdateState
    data class Installing(val info: UpdateInfo) : UpdateState
    data class Failed(val error: UpdateError, val info: UpdateInfo?) : UpdateState
}

enum class UpdateError { NETWORK, BAD_APK, INSTALL }

/**
 * Self-update from GitHub releases: checks `releases/latest`, downloads the APK into the cache and
 * hands it to the system PackageInstaller. Releases are signed with the same permanent key, so
 * Android installs them over the current version and keeps all data.
 */
class AppUpdater(context: Context, private val scope: CoroutineScope) {
    private val app = context.applicationContext
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    /** Whether the update dialog should be on screen. */
    private val _prompt = MutableStateFlow(false)
    val prompt: StateFlow<Boolean> = _prompt.asStateFlow()

    private var job: Job? = null
    private val dir get() = File(app.cacheDir, "updates")

    /**
     * Looks for a newer release. [manual]: started from settings, so the result is always shown.
     * [autoDownload]: fetch the APK right away and only show the dialog once it is ready to install.
     */
    fun check(manual: Boolean, autoDownload: Boolean) {
        if (job?.isActive == true) { if (manual) _prompt.value = true; return }
        job = scope.launch {
            _state.value = UpdateState.Checking
            val info = runCatching { withContext(Dispatchers.IO) { fetchLatest() } }.getOrElse {
                _state.value = if (manual) UpdateState.Failed(UpdateError.NETWORK, null) else UpdateState.Idle
                if (manual) _prompt.value = true
                return@launch
            }
            if (info == null || !AppVersion.isNewer(info.version, BuildConfig.VERSION_NAME)) {
                withContext(Dispatchers.IO) { dir.deleteRecursively() }
                _state.value = if (manual) UpdateState.UpToDate else UpdateState.Idle
                if (manual) _prompt.value = true
                return@launch
            }
            if (autoDownload) {
                download(info, installAfter = false)
                if (_state.value is UpdateState.Ready || manual) _prompt.value = true
            } else {
                _state.value = UpdateState.Available(info)
                _prompt.value = true
            }
        }
    }

    /** User pressed "Update": download (if needed), then start installing. */
    fun downloadAndInstall() {
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.Failed -> s.info ?: return
            is UpdateState.Ready -> { install(s.info, s.file); return }
            is UpdateState.NeedsPermission -> { install(s.info, s.file); return }
            else -> return
        }
        if (job?.isActive == true) return
        job = scope.launch { download(info, installAfter = true) }
    }

    fun dismiss() {
        _prompt.value = false
        if (_state.value is UpdateState.UpToDate || (_state.value is UpdateState.Failed && job?.isActive != true)) {
            _state.value = UpdateState.Idle
        }
    }

    /** Opens "Install unknown apps" for this app. */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Called by [UpdateInstallReceiver] when the system reports a failed install. */
    fun onInstallFailed() {
        val info = (_state.value as? UpdateState.Installing)?.info
        _state.value = UpdateState.Failed(UpdateError.INSTALL, info)
        _prompt.value = true
    }

    /** The system cancelled or closed its confirmation: go back to "ready". */
    fun onInstallAborted() {
        val info = (_state.value as? UpdateState.Installing)?.info ?: return
        val file = apkFile(info)
        _state.value = if (file.exists()) UpdateState.Ready(info, file) else UpdateState.Available(info)
    }

    private fun fetchLatest(): UpdateInfo? {
        val request = Request.Builder()
            .url(LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WikarRadio/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { r ->
            if (r.code == 404) return null // no releases yet
            if (!r.isSuccessful) error("HTTP ${r.code}")
            return ReleaseParser.parse(r.body?.string().orEmpty())
        }
    }

    private fun apkFile(info: UpdateInfo) = File(dir, "WRadio-${info.version}.apk")

    private suspend fun download(info: UpdateInfo, installAfter: Boolean) {
        val target = apkFile(info)
        val ok = withContext(Dispatchers.IO) {
            if (target.exists() && isValidApk(target) && (info.apkSize <= 0 || target.length() == info.apkSize)) return@withContext true
            dir.listFiles()?.forEach { if (it != target) it.delete() }
            dir.mkdirs()
            val part = File(dir, target.name + ".part")
            _state.value = UpdateState.Downloading(info, 0f)
            val downloaded = runCatching {
                val request = Request.Builder().url(info.apkUrl)
                    .header("User-Agent", "WikarRadio/${BuildConfig.VERSION_NAME}").build()
                client.newCall(request).execute().use { r ->
                    if (!r.isSuccessful) error("HTTP ${r.code}")
                    val body = r.body ?: error("empty body")
                    val total = body.contentLength().takeIf { it > 0 } ?: info.apkSize
                    body.byteStream().use { input ->
                        part.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            var lastStep = -1
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val step = (done * 100 / total).toInt()
                                    if (step != lastStep) {
                                        lastStep = step
                                        _state.value = UpdateState.Downloading(info, (done.toFloat() / total).coerceIn(0f, 1f))
                                    }
                                }
                            }
                        }
                    }
                }
                if (info.apkSize > 0 && part.length() != info.apkSize) error("size mismatch")
                target.delete()
                if (!part.renameTo(target)) error("rename failed")
            }
            if (downloaded.isFailure) {
                part.delete()
                _state.value = UpdateState.Failed(UpdateError.NETWORK, info)
                return@withContext false
            }
            if (!isValidApk(target)) {
                target.delete()
                _state.value = UpdateState.Failed(UpdateError.BAD_APK, info)
                return@withContext false
            }
            true
        }
        if (!ok) { _prompt.value = true; return }
        _state.value = UpdateState.Ready(info, target)
        if (installAfter) install(info, target)
    }

    /** The file must be our own package with a higher version code; the installer checks the signature. */
    private fun isValidApk(file: File): Boolean = runCatching {
        val pm = app.packageManager
        @Suppress("DEPRECATION")
        val pkg = pm.getPackageArchiveInfo(file.absolutePath, 0) ?: return false
        pkg.packageName == app.packageName && PackageInfoCompat.getLongVersionCode(pkg) > BuildConfig.VERSION_CODE
    }.getOrDefault(false)

    private fun install(info: UpdateInfo, file: File) {
        if (!file.exists()) { _state.value = UpdateState.Available(info); _prompt.value = true; return }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateState.NeedsPermission(info, file)
            _prompt.value = true
            return
        }
        _state.value = UpdateState.Installing(info)
        scope.launch {
            val started = withContext(Dispatchers.IO) {
                runCatching {
                    val installer = app.packageManager.packageInstaller
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                        setAppPackageName(app.packageName)
                        setSize(file.length())
                        // Android 12+: no extra confirmation once this app installed the previous version itself.
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                        }
                    }
                    val sessionId = installer.createSession(params)
                    installer.openSession(sessionId).use { session ->
                        session.openWrite("base.apk", 0, file.length()).use { out ->
                            file.inputStream().use { it.copyTo(out) }
                            session.fsync(out)
                        }
                        val intent = Intent(app, UpdateInstallReceiver::class.java).setAction(UpdateInstallReceiver.ACTION)
                        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                        val pending = PendingIntent.getBroadcast(app, sessionId, intent, flags)
                        session.commit(pending.intentSender)
                    }
                }.isSuccess
            }
            if (!started) onInstallFailed()
        }
    }

    /** Metered connection (mobile data): don't download 15+ MB without asking. */
    fun isMetered(): Boolean {
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: return true
        return cm.isActiveNetworkMetered
    }

    companion object {
        const val LATEST_URL = "https://api.github.com/repos/Wikaar/W-Radio/releases/latest"
        const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
    }
}
