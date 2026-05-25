package com.snowboardtactics.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.snowboardtactics.app.data.ALL_TACTICS
import com.snowboardtactics.app.data.backup.BackupFileInfo
import com.snowboardtactics.app.data.backup.BackupManager
import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.repository.CacheStats
import com.snowboardtactics.app.data.repository.CacheStatus
import com.snowboardtactics.app.data.repository.LanguageManager
import com.snowboardtactics.app.data.repository.UserDataRepository
import com.snowboardtactics.app.data.repository.VideoRepository
import com.snowboardtactics.app.util.VideoConfig
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class SettingsViewModel(
    private val backupManager: BackupManager,
    private val userDataRepository: UserDataRepository,
    private val videoRepository: VideoRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    sealed interface Event {
        data class ExportSuccess(val filename: String) : Event
        data class ImportSuccess(val favorites: Int, val ratings: Int, val notes: Int) : Event
        data object ResetSuccess : Event
        data class VideoCacheCleared(val count: Int, val totalBytes: Long) : Event
        data class Failure(val message: String) : Event
    }

    private val _events = Channel<Event>(capacity = Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _backups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
    val backups: StateFlow<List<BackupFileInfo>> = _backups.asStateFlow()

    private val _cacheStats = MutableStateFlow(CacheStats(0, 0))
    val cacheStats: StateFlow<CacheStats> = _cacheStats.asStateFlow()

    /** Aggregate offline state: how many of the 40 tactics are cached / downloading. */
    val offlineStatus: StateFlow<OfflineStatus> = videoRepository.statuses
        .map { statusMap ->
            var cached = 0
            var downloading = 0
            var bytes = 0L
            for (t in ALL_TACTICS) {
                when (statusMap[t.id]) {
                    is CacheStatus.Downloaded -> {
                        cached++
                        bytes += videoRepository.localFile(t.id).length()
                    }
                    is CacheStatus.Downloading -> downloading++
                    else -> {}
                }
            }
            OfflineStatus(ALL_TACTICS.size, cached, downloading, bytes)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            OfflineStatus(ALL_TACTICS.size, 0, 0, 0L),
        )

    val backupsDirPath: String = backupManager.backupsDirPath

    init {
        refreshBackups()
        refreshCacheStats()
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            _cacheStats.value = videoRepository.cacheStats()
        }
    }

    fun clearVideoCache() {
        viewModelScope.launch {
            try {
                val cleared = videoRepository.clearAllCache()
                _cacheStats.value = videoRepository.cacheStats()
                _events.send(Event.VideoCacheCleared(cleared.count, cleared.totalBytes))
            } catch (t: Throwable) {
                _events.send(Event.Failure(t.message ?: "Clear cache failed"))
            }
        }
    }

    fun downloadAllVideos() {
        videoRepository.downloadAll(ALL_TACTICS.map { it.id })
    }

    fun cancelDownloadAll() {
        videoRepository.cancelAllDownloads()
    }

    /**
     * Best-effort estimate of how many bytes the user is about to consume when they
     * tap "Download all". If they've already cached some videos we average their
     * actual sizes; otherwise we fall back to the [VideoConfig.ESTIMATED_VIDEO_BYTES]
     * constant (~80 MB at current CRF=18 / GOP=1 encoding).
     */
    fun estimatedRemainingDownload(): DownloadEstimate {
        val status = offlineStatus.value
        val remainingCount = (status.total - status.cached).coerceAtLeast(0)
        val avgPerFile: Long
        val basedOnCache: Boolean
        if (status.cached > 0 && status.cachedBytes > 0) {
            avgPerFile = status.cachedBytes / status.cached
            basedOnCache = true
        } else {
            avgPerFile = VideoConfig.ESTIMATED_VIDEO_BYTES
            basedOnCache = false
        }
        return DownloadEstimate(
            count = remainingCount,
            bytes = avgPerFile * remainingCount,
            perFileBytes = avgPerFile,
            basedOnCache = basedOnCache,
        )
    }

    data class DownloadEstimate(
        val count: Int,
        val bytes: Long,
        val perFileBytes: Long,
        val basedOnCache: Boolean,
    )

    fun defaultFilename(): String = backupManager.defaultFilename()

    fun refreshBackups() {
        viewModelScope.launch {
            _backups.value = backupManager.listBackups()
        }
    }

    fun export(filename: String) {
        viewModelScope.launch {
            try {
                val file = backupManager.export(filename)
                _backups.value = backupManager.listBackups()
                _events.send(Event.ExportSuccess(file.name))
            } catch (t: Throwable) {
                _events.send(Event.Failure(t.message ?: "Export failed"))
            }
        }
    }

    fun import(file: File) {
        viewModelScope.launch {
            try {
                val result = backupManager.import(file)
                _events.send(
                    Event.ImportSuccess(result.favoritesCount, result.ratingsCount, result.notesCount)
                )
            } catch (t: Throwable) {
                _events.send(Event.Failure(t.message ?: "Import failed"))
            }
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            try {
                userDataRepository.resetAll()
                _events.send(Event.ResetSuccess)
            } catch (t: Throwable) {
                _events.send(Event.Failure(t.message ?: "Reset failed"))
            }
        }
    }

    fun deleteBackup(file: File) {
        viewModelScope.launch {
            backupManager.delete(file)
            _backups.value = backupManager.listBackups()
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (languageManager.language.first() == Language.ZH) Language.EN else Language.ZH
            languageManager.setLanguage(next)
        }
    }

    data class OfflineStatus(
        val total: Int,
        val cached: Int,
        val downloading: Int,
        val cachedBytes: Long,
    ) {
        val isAllCached: Boolean get() = total > 0 && cached >= total
        val isDownloading: Boolean get() = downloading > 0
    }

    class Factory(
        private val backupManager: BackupManager,
        private val userDataRepository: UserDataRepository,
        private val videoRepository: VideoRepository,
        private val languageManager: LanguageManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(backupManager, userDataRepository, videoRepository, languageManager) as T

        companion object {
            fun fromContext(context: Context) = Factory(
                BackupManager.get(context),
                UserDataRepository.get(context),
                VideoRepository.get(context),
                LanguageManager.get(context),
            )
        }
    }
}
