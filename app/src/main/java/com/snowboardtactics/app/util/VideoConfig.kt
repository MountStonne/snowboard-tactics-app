package com.snowboardtactics.app.util

object VideoConfig {
    // Bump this when the product owner cuts a new release of the videos repo.
    const val RELEASE_TAG = "v1"

    // Used as a fallback for the "Download all" confirmation dialog when nothing
    // is cached yet (no per-file size data to average from). Current GOP=1 + CRF=18
    // encoding averages ~80 MB per ~40-second clip.
    const val ESTIMATED_VIDEO_BYTES: Long = 80L * 1024 * 1024

    private const val REPO_BASE = "https://github.com/MountStonne/snowboard-tactics-videos/releases/download"

    fun streamUrl(tacticId: String): String = "$REPO_BASE/$RELEASE_TAG/$tacticId.mp4"
}
