package com.snowboardtactics.app.data.repository

import android.content.Context
import com.snowboardtactics.app.util.VideoConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface CacheStatus {
    data object NotDownloaded : CacheStatus
    data class Downloading(val percent: Int, val bytesDone: Long, val bytesTotal: Long) : CacheStatus
    data object Downloaded : CacheStatus
    data class Error(val message: String) : CacheStatus
}

data class CacheStats(val count: Int, val totalBytes: Long)

class VideoRepository(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheDir: File = File(context.filesDir, "videos").apply { mkdirs() }
    private val activeJobs = mutableMapOf<String, Job>()
    private var allDownloadJob: Job? = null

    private val _statuses = MutableStateFlow<Map<String, CacheStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, CacheStatus>> = _statuses.asStateFlow()

    init {
        // Seed map with already-cached files so the UI reflects state on first composition.
        val cached = cacheDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) && it.length() > 0 }
            ?.associate { it.nameWithoutExtension to (CacheStatus.Downloaded as CacheStatus) }
            .orEmpty()
        _statuses.value = cached
    }

    fun status(tacticId: String): CacheStatus =
        _statuses.value[tacticId] ?: CacheStatus.NotDownloaded

    fun localFile(tacticId: String): File = File(cacheDir, "$tacticId.mp4")

    /** Resolve at compose time — do NOT swap mid-playback when download completes. */
    fun playbackUri(tacticId: String): String {
        val file = localFile(tacticId)
        return if (file.exists() && file.length() > 0) {
            file.toURI().toString()
        } else {
            VideoConfig.streamUrl(tacticId)
        }
    }

    fun download(tacticId: String) {
        if (activeJobs[tacticId]?.isActive == true) return
        if (status(tacticId) is CacheStatus.Downloaded) return

        activeJobs[tacticId] = scope.launch {
            _statuses.update { it + (tacticId to CacheStatus.Downloading(0, 0, 0)) }
            val target = localFile(tacticId)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            try {
                val url = URL(VideoConfig.streamUrl(tacticId))
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                }
                conn.connect()
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: -1L

                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        var lastPctEmitted = -1
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            done += read
                            val pct = if (total > 0) ((done * 100) / total).toInt() else 0
                            // Throttle: only emit when the rounded % changes.
                            if (pct != lastPctEmitted) {
                                lastPctEmitted = pct
                                _statuses.update { it + (tacticId to CacheStatus.Downloading(pct, done, total)) }
                            }
                        }
                    }
                }
                if (!isActive) {
                    tmp.delete()
                    _statuses.update { it - tacticId }
                    return@launch
                }
                if (!tmp.renameTo(target)) throw IllegalStateException("Could not finalize file")
                _statuses.update { it + (tacticId to CacheStatus.Downloaded) }
            } catch (t: Throwable) {
                tmp.delete()
                _statuses.update { it + (tacticId to CacheStatus.Error(t.message ?: "Download failed")) }
            } finally {
                activeJobs.remove(tacticId)
            }
        }
    }

    fun cancelDownload(tacticId: String) {
        activeJobs[tacticId]?.cancel()
        activeJobs.remove(tacticId)
    }

    /**
     * Download every tactic in [tacticIds] that isn't already cached, one at a time.
     * Re-running while another batch is in flight is a no-op (idempotent).
     *
     * We serialize via `flow.first { terminal }` rather than parallelizing because
     * 40 concurrent HTTP connections can saturate the server side and the user's
     * radio. A single stream is plenty fast for ~50-100 MB files.
     */
    fun downloadAll(tacticIds: List<String>) {
        if (allDownloadJob?.isActive == true) return
        allDownloadJob = scope.launch {
            for (id in tacticIds) {
                if (!isActive) break
                if (status(id) is CacheStatus.Downloaded) continue
                download(id)
                // Wait for this id to reach a terminal state before moving on.
                _statuses
                    .map { it[id] }
                    .first { s -> s is CacheStatus.Downloaded || s is CacheStatus.Error }
            }
            allDownloadJob = null
        }
    }

    /** Cancel both the bulk job and every individual in-flight single download. */
    fun cancelAllDownloads() {
        allDownloadJob?.cancel()
        allDownloadJob = null
        activeJobs.values.toList().forEach { it.cancel() }
        activeJobs.clear()
        // Roll back any "Downloading" rows so the UI shows them as resumable.
        _statuses.update { current ->
            current.mapValues { (_, s) ->
                if (s is CacheStatus.Downloading) CacheStatus.NotDownloaded else s
            }
        }
    }

    fun delete(tacticId: String) {
        cancelDownload(tacticId)
        localFile(tacticId).delete()
        _statuses.update { it - tacticId }
    }

    /** One-shot snapshot of cached video count + total size on disk. */
    suspend fun cacheStats(): CacheStats = withContext(Dispatchers.IO) {
        val files = cacheDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) }
            ?: emptyList()
        CacheStats(count = files.size, totalBytes = files.sumOf { it.length() })
    }

    /** Cancel in-flight downloads + wipe every cached file. Returns what was cleared. */
    suspend fun clearAllCache(): CacheStats = withContext(Dispatchers.IO) {
        activeJobs.values.toList().forEach { it.cancel() }
        activeJobs.clear()
        val files = cacheDir.listFiles()?.filter { it.isFile } ?: emptyList()
        var count = 0
        var totalBytes = 0L
        for (file in files) {
            val size = file.length()
            if (file.delete()) {
                count++
                totalBytes += size
            }
        }
        _statuses.value = emptyMap()
        CacheStats(count, totalBytes)
    }

    companion object {
        @Volatile
        private var INSTANCE: VideoRepository? = null
        fun get(context: Context): VideoRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: VideoRepository(context.applicationContext).also { INSTANCE = it }
            }
    }
}
