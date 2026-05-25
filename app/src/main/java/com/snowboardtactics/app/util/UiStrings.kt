package com.snowboardtactics.app.util

import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.model.LocalizedText

/**
 * Bilingual UI labels.
 *
 * We deliberately do NOT use Android's `strings.xml` + locale system, because the
 * product owner wants in-app language switching that's independent of OS locale.
 * Every label is defined as a [LocalizedText] and read via `LocalLanguage.current`.
 */
object UiStrings {
    // App
    val appName = LocalizedText(en = "Snowboard Tactics", zh = "单板战术库")

    // Drawer
    val allTactics = LocalizedText(en = "All Tactics", zh = "全部动作")
    val favorites = LocalizedText(en = "Favorites", zh = "我的收藏")
    val settings = LocalizedText(en = "Settings", zh = "设置")
    val drawerSectionCategories = LocalizedText(en = "Categories", zh = "分类")

    // List screen
    val searchPlaceholder = LocalizedText(en = "Search tactics…", zh = "搜索动作…")
    val noResults = LocalizedText(en = "No tactics match your filters.", zh = "没有符合筛选条件的动作。")
    val unrated = LocalizedText(en = "—", zh = "—")

    // Filter sheet
    val filter = LocalizedText(en = "Filter", zh = "筛选")
    val filterMainFocus = LocalizedText(en = "Main Skill Focus", zh = "主要技术关注点")
    val filterAltFocus = LocalizedText(en = "Alternative Skill Focus", zh = "次要技术关注点")
    val filterDifficulty = LocalizedText(en = "Difficulty", zh = "难度")
    val filterShowUnrated = LocalizedText(en = "Show unrated", zh = "显示未评分")
    val filterShowFavoritesOnly = LocalizedText(en = "Favorites only", zh = "只看收藏")
    val apply = LocalizedText(en = "Apply", zh = "应用")
    val reset = LocalizedText(en = "Reset", zh = "重置")
    val cancel = LocalizedText(en = "Cancel", zh = "取消")
    val close = LocalizedText(en = "Close", zh = "关闭")

    // Detail screen
    val labelWhat = LocalizedText(en = "What", zh = "是什么")
    val labelWhy = LocalizedText(en = "Why", zh = "为什么")
    val labelHow = LocalizedText(en = "How", zh = "怎么做")
    val labelMainFocus = LocalizedText(en = "Main", zh = "主要")
    val labelAltFocus = LocalizedText(en = "Also", zh = "兼顾")
    val notesHeader = LocalizedText(en = "Notes", zh = "笔记")
    val notesPlaceholder = LocalizedText(en = "Add notes…", zh = "添加笔记…")
    val rateDifficulty = LocalizedText(en = "Rate difficulty", zh = "评分难度")
    val ratingDialogTitle = LocalizedText(en = "Difficulty (1-10)", zh = "难度评分(1-10)")
    val clear = LocalizedText(en = "Clear", zh = "清除")
    val videoComingSoon = LocalizedText(en = "Video coming in Phase D", zh = "视频功能将在阶段 D 接入")

    // Video player
    val previousFrame = LocalizedText(en = "Previous frame", zh = "上一帧")
    val nextFrame = LocalizedText(en = "Next frame", zh = "下一帧")
    val frameStepLabel = LocalizedText(en = "Frame", zh = "逐帧")
    val framesUnit = LocalizedText(en = "frames", zh = "帧")
    val playbackSpeed = LocalizedText(en = "Speed", zh = "倍速")
    val enterFullscreen = LocalizedText(en = "Enter fullscreen", zh = "进入全屏")
    val exitFullscreen = LocalizedText(en = "Exit fullscreen", zh = "退出全屏")
    val play = LocalizedText(en = "Play", zh = "播放")
    val pause = LocalizedText(en = "Pause", zh = "暂停")

    // Download / cache
    val downloadForOffline = LocalizedText(en = "Download for offline", zh = "下载到本地")
    val downloading = LocalizedText(en = "Downloading…", zh = "下载中…")
    val availableOffline = LocalizedText(en = "Available offline", zh = "已离线可用")
    val removeCache = LocalizedText(en = "Remove cached video", zh = "删除离线缓存")
    val downloadFailed = LocalizedText(en = "Download failed — tap to retry", zh = "下载失败 — 点击重试")
    val streamingFromGitHub = LocalizedText(en = "Streaming from GitHub", zh = "正在从 GitHub 流式播放")

    // Settings screen
    val settingsSectionData = LocalizedText(en = "Data management", zh = "数据管理")
    val exportData = LocalizedText(en = "Export my data", zh = "导出我的数据")
    val exportDataDesc = LocalizedText(en = "Save favorites, ratings, and notes to a file.", zh = "把收藏、评分、笔记存到一个文件。")
    val importData = LocalizedText(en = "Import data", zh = "导入数据")
    val importDataDesc = LocalizedText(en = "Restore from a previous backup file.", zh = "从之前的备份文件恢复。")
    val viewBackups = LocalizedText(en = "View backup files", zh = "查看导出文件")
    val viewBackupsDesc = LocalizedText(en = "List existing backups and their location.", zh = "查看现有备份及目录。")
    val clearVideoCache = LocalizedText(en = "Clear video cache", zh = "清空视频缓存")
    val clearVideoCacheDesc = LocalizedText(en = "Remove all downloaded videos from this device.", zh = "删除已下载到本机的所有视频。")

    // Offline / bulk download
    val offlineMode = LocalizedText(en = "Offline mode", zh = "离线模式")
    val offlineModeDesc = LocalizedText(
        en = "Download every video so the app works without network.",
        zh = "把所有视频下到本地,之后不需要网络。"
    )
    val offlineDownloadAll = LocalizedText(en = "Download all", zh = "下载全部")
    val offlineCancelAll = LocalizedText(en = "Cancel", zh = "取消")
    val offlineDownloading = LocalizedText(en = "Downloading", zh = "正在下载")
    val offlineAllReady = LocalizedText(en = "All videos available offline", zh = "全部视频已离线可用")

    // Download confirmation dialog
    val offlineDownloadConfirmTitle = LocalizedText(
        en = "Download all videos?",
        zh = "确认下载全部视频?",
    )
    val offlineDownloadConfirmBody = LocalizedText(
        en = "This will download %d video(s), using about %s of data. Make sure you're on Wi-Fi if you don't want to use mobile data.",
        zh = "将下载 %d 个视频,预计消耗约 %s 流量。如不想使用移动数据,请先连接 Wi-Fi。",
    )
    val offlineDownloadConfirmBodyEstimate = LocalizedText(
        en = "Size is an estimate based on previously downloaded videos.",
        zh = "大小为基于已下载视频的估算值。",
    )
    val offlineDownloadConfirmBodyFallback = LocalizedText(
        en = "Size is a rough estimate (≈%s per video) — actual usage may vary.",
        zh = "大小为粗略估算(每个视频约 %s),实际消耗可能有差异。",
    )
    val offlineDownloadConfirmButton = LocalizedText(en = "Download", zh = "确认下载")
    val resetData = LocalizedText(en = "Reset all data", zh = "重置所有数据")
    val resetDataDesc = LocalizedText(en = "Delete every favorite, rating, and note.", zh = "删除所有收藏、评分和笔记。")
    val backupsLocation = LocalizedText(en = "Backups folder", zh = "备份目录")

    // Export dialog
    val exportDialogTitle = LocalizedText(en = "Export to file", zh = "导出到文件")
    val exportDialogLabel = LocalizedText(en = "Filename", zh = "文件名")
    val exportDialogHelper = LocalizedText(en = "A .json extension is added automatically.", zh = "会自动加 .json 后缀。")
    val exportButton = LocalizedText(en = "Export", zh = "导出")

    // Import dialog
    val importDialogTitle = LocalizedText(en = "Choose a backup to import", zh = "选择要导入的备份")
    val importDialogWarning = LocalizedText(
        en = "Importing will REPLACE all your current data. Consider exporting first.",
        zh = "导入会覆盖当前所有数据。建议先导出一份。"
    )
    val noBackupsYet = LocalizedText(en = "No backup files yet.", zh = "还没有备份文件。")

    // File list dialog
    val fileListDialogTitle = LocalizedText(en = "Backup files", zh = "备份文件")
    val fileCountLabel = LocalizedText(en = "files", zh = "个文件")

    // Clear video cache dialog
    val clearCacheDialogTitle = LocalizedText(en = "Clear all cached videos?", zh = "清空所有视频缓存?")
    val clearCacheDialogBody = LocalizedText(
        en = "This will delete %d cached video(s), freeing %s. Tactic data and your notes/ratings/favorites are not affected — videos can be re-downloaded any time.",
        zh = "这将删除 %d 个已缓存的视频,释放 %s 空间。动作数据和你的笔记/评分/收藏不会被删除 — 视频之后可以重新下载。"
    )
    val clearCacheDialogEmpty = LocalizedText(en = "No videos are currently cached.", zh = "当前没有缓存的视频。")
    val clearCacheConfirmButton = LocalizedText(en = "Clear", zh = "确认清空")
    val snackbarVideoCacheCleared = LocalizedText(en = "Cleared %d video(s), freed %s", zh = "已清理 %d 个视频,释放 %s")

    // Reset dialog
    val resetDialogTitle = LocalizedText(en = "Reset all data?", zh = "重置所有数据?")
    val resetDialogBody = LocalizedText(
        en = "This deletes every favorite, rating, and note in the app. Tactic content and any exported backup files are NOT affected. This cannot be undone.",
        zh = "这将删除 app 内所有收藏、评分和笔记。动作内容本身和已导出的备份文件不会被删除。此操作不可撤销。"
    )
    val resetConfirmButton = LocalizedText(en = "Reset", zh = "确认重置")

    // Snackbar messages
    val snackbarExportedAs = LocalizedText(en = "Exported as", zh = "已导出为")
    val snackbarImportedSummary = LocalizedText(
        en = "Imported: %d favorites, %d ratings, %d notes",
        zh = "已导入: %d 个收藏, %d 个评分, %d 个笔记"
    )
    val snackbarResetDone = LocalizedText(en = "All user data cleared.", zh = "已清空所有用户数据。")
    val snackbarFailure = LocalizedText(en = "Operation failed:", zh = "操作失败:")

    val deleteFile = LocalizedText(en = "Delete", zh = "删除")

    // A11y
    val openDrawer = LocalizedText(en = "Open navigation drawer", zh = "打开导航抽屉")
    val toggleLanguage = LocalizedText(en = "Switch language", zh = "切换语言")
    val toggleFavorite = LocalizedText(en = "Toggle favorite", zh = "切换收藏")
    val openFilter = LocalizedText(en = "Open filter", zh = "打开筛选")
    val back = LocalizedText(en = "Back", zh = "返回")
}

fun LocalizedText.text(language: Language): String = get(language)
