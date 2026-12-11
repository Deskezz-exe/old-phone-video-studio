package io.github.deskezz_exe.videostudio.update

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.deskezz_exe.videostudio.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Where the update flow stands. */
sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object Checking : UpdateStatus
    data object UpToDate : UpdateStatus
    data object CheckFailed : UpdateStatus
    data class Available(val update: AvailableUpdate) : UpdateStatus
    data class Downloading(val update: AvailableUpdate, val received: Long, val total: Long) : UpdateStatus
    data class Downloaded(val update: AvailableUpdate, val apk: File) : UpdateStatus
    data class DownloadFailed(val update: AvailableUpdate, val reason: Reason) : UpdateStatus {
        enum class Reason { Network, Checksum, WrongPackage }
    }
}

data class UpdateUiState(
    val status: UpdateStatus = UpdateStatus.Idle,
    val dialogOpen: Boolean = false,
    val lastCheckedAt: Long? = null,
    val autoCheck: Boolean = true,
)

/**
 * Checks GitHub Releases for a newer version (once each time the app is opened, unless the user turned
 * that off, and whenever asked), downloads the
 * APK, verifies its SHA-256 and package, and leaves it ready for the system installer.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val source = UpdateSource()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val updatesDir = File(application.cacheDir, UPDATES_DIR)
    private val currentVersion = AppVersion.parse(BuildConfig.APP_VERSION)
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow(
        UpdateUiState(
            lastCheckedAt = prefs.getLong(KEY_LAST_CHECK, 0L).takeIf { it > 0 },
            autoCheck = prefs.getBoolean(KEY_AUTO_CHECK, true),
        ),
    )
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // An APK left from an earlier session is either installed already or no longer wanted.
            withContext(Dispatchers.IO) { updatesDir.deleteRecursively() }
            // The model lives as long as the screen, so this runs once each time the app is opened.
            // Debug builds are signed with another key and cannot install release APKs over themselves.
            if (!BuildConfig.DEBUG && _state.value.autoCheck) check(manual = false)
        }
    }

    /** Looks for a newer release. A manual check reports its result; an automatic one only opens the dialog. */
    fun check(manual: Boolean = true) {
        val status = _state.value.status
        if (status is UpdateStatus.Checking || status is UpdateStatus.Downloading) return
        val current = currentVersion ?: return
        _state.update { it.copy(status = UpdateStatus.Checking) }
        viewModelScope.launch {
            val update = try {
                GitHubReleases.selectUpdate(source.fetchReleases(), current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update check failed", e)
                _state.update { it.copy(status = if (manual) UpdateStatus.CheckFailed else UpdateStatus.Idle) }
                return@launch
            }
            val now = System.currentTimeMillis()
            prefs.edit { putLong(KEY_LAST_CHECK, now) }
            _state.update {
                it.copy(
                    status = if (update != null) UpdateStatus.Available(update) else UpdateStatus.UpToDate,
                    dialogOpen = update != null,
                    lastCheckedAt = now,
                )
            }
        }
    }

    /** The settings entry either continues an update already found or starts a new check. */
    fun onSettingsClick() {
        when (_state.value.status) {
            is UpdateStatus.Available, is UpdateStatus.Downloading,
            is UpdateStatus.Downloaded, is UpdateStatus.DownloadFailed,
            -> _state.update { it.copy(dialogOpen = true) }
            UpdateStatus.Idle, UpdateStatus.UpToDate, UpdateStatus.CheckFailed -> check(manual = true)
            UpdateStatus.Checking -> Unit
        }
    }

    fun setAutoCheck(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_CHECK, enabled) }
        _state.update { it.copy(autoCheck = enabled) }
    }

    fun dismissDialog() = _state.update { it.copy(dialogOpen = false) }

    fun download() {
        val update = when (val status = _state.value.status) {
            is UpdateStatus.Available -> status.update
            is UpdateStatus.DownloadFailed -> status.update
            else -> return
        }
        _state.update { it.copy(status = UpdateStatus.Downloading(update, 0, update.apk.size), dialogOpen = true) }
        downloadJob = viewModelScope.launch {
            val result = runCatching { fetchAndVerify(update) }
            result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            _state.update { state ->
                state.copy(
                    status = result.fold(
                        onSuccess = { it },
                        onFailure = {
                            Log.w(TAG, "Update download failed", it)
                            UpdateStatus.DownloadFailed(update, UpdateStatus.DownloadFailed.Reason.Network)
                        },
                    ),
                )
            }
        }
    }

    fun cancelDownload() {
        val status = _state.value.status as? UpdateStatus.Downloading ?: return
        downloadJob?.cancel()
        downloadJob = null
        _state.update { it.copy(status = UpdateStatus.Available(status.update), dialogOpen = false) }
        viewModelScope.launch(Dispatchers.IO) { updatesDir.deleteRecursively() }
    }

    private suspend fun fetchAndVerify(update: AvailableUpdate): UpdateStatus {
        val expected = GitHubReleases.parseChecksum(source.fetchText(update.checksum.downloadUrl))
            ?: return UpdateStatus.DownloadFailed(update, UpdateStatus.DownloadFailed.Reason.Checksum)
        val apk = File(updatesDir, update.apk.name)
        withContext(Dispatchers.IO) {
            updatesDir.deleteRecursively()
            updatesDir.mkdirs()
        }
        var lastPercent = -1
        val actual = source.download(update.apk.downloadUrl, apk) { received, total ->
            val percent = if (total > 0) (received * 100 / total).toInt() else -1
            if (percent != lastPercent) {
                lastPercent = percent
                _state.update { it.copy(status = UpdateStatus.Downloading(update, received, total)) }
            }
        }
        if (actual != expected) {
            withContext(Dispatchers.IO) { apk.delete() }
            return UpdateStatus.DownloadFailed(update, UpdateStatus.DownloadFailed.Reason.Checksum)
        }
        val (packageName, versionCode) = withContext(Dispatchers.IO) {
            ApkInstaller.readPackage(getApplication(), apk)
        } ?: return UpdateStatus.DownloadFailed(update, UpdateStatus.DownloadFailed.Reason.WrongPackage)
        if (packageName != RELEASE_PACKAGE || versionCode != update.version.versionCode.toLong()) {
            return UpdateStatus.DownloadFailed(update, UpdateStatus.DownloadFailed.Reason.WrongPackage)
        }
        return UpdateStatus.Downloaded(update, apk)
    }

    private companion object {
        const val TAG = "Updates"
        const val PREFS_NAME = "updates"
        const val KEY_LAST_CHECK = "last_check_at"
        const val KEY_AUTO_CHECK = "auto_check"
        const val UPDATES_DIR = "updates"

        /** Release builds use the bare application id; debug builds add a suffix to it. */
        val RELEASE_PACKAGE = BuildConfig.APPLICATION_ID.removeSuffix(".debug")
    }
}
