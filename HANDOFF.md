# Snowboard Tactics App — Handoff to Next Assistant

This document captures the **current state** of the project so a new conversation can pick up without re-reading the entire 600-message history. The original spec is in `PROJECT_HANDOFF.md`; this file is "what was actually built + what to know".

The user is **not a professional Android developer**. They handle Android Studio + git, but ask the assistant to write code, run tooling (via WSL python / ffmpeg), and explain trade-offs in plain Chinese. They prefer answers in **中文** with code comments in English.

---

## 1. Project Overview

A bilingual (EN/ZH) Android app showing 40 snowboard teaching tactics from the CASI Level 2/3 syllabus. Each tactic has a name, three text sections (What / Why / How), main + alt skill focus tags, and a short demo video. Users can favorite, rate (1-10), and take notes per tactic. Built as a personal tool for the user (a snowboard instructor) plus possible sharing with peers.

Repo of videos: `https://github.com/MountStonne/snowboard-tactics-videos/releases/tag/v1` (40 `<tactic_id>.mp4` files).

---

## 2. Current Status (2026-05-25)

### ✅ App is feature-complete

Phases A–D from the original handoff are all done, plus a lot of extra polish. The user has been **testing on a physical Samsung phone** via USB debugging (emulator was too slow). Everything works end-to-end.

### 🟡 Background task running

A `video_compress.py` batch is running in WSL right now to re-encode the 40 source videos with **HDR→SDR tone-mapping** baked in. Output goes to `videos/in_library/compressed_videos/` (relative to `Tactics Library/`). When it finishes (~1 hour from when we started, monitor via Claude Code's background task notifications), the user uploads to GitHub Releases v1 to replace the existing assets, then clears the in-app cache and re-downloads to verify.

The current videos on GitHub are HEVC HDR (BT.2020/PQ) which look dark on Android's TextureView (no auto tone-map). The re-encode produces HEVC SDR (BT.709, 8-bit, yuv420p) with proper brightness everywhere.

### Pending after the re-encode

1. User uploads new mp4s to GitHub Releases v1 (replaces existing)
2. In app: Settings → Clear video cache → Download all videos (Offline mode) → verify brightness + scrubbing speed
3. If happy: ship. If not: iterate.

The user has **not** asked to package a release APK yet. That's the only Phase E task left.

---

## 3. Tech Stack (locked in, don't touch unless asked)

| Layer | Choice |
|---|---|
| Language | Kotlin **2.0.21** (with built-in Compose Compiler plugin) |
| AGP | **8.7.0** |
| Gradle | **8.9** (wrapper checked in) |
| compileSdk / targetSdk / minSdk | **35 / 34 / 24** — compileSdk had to go to 35 for Media3 1.5.1; targetSdk stays at 34 to avoid Android 15 runtime behavior changes |
| Compose BOM | **2024.10.01** |
| Material 3 | (BOM-managed, has `Slider` thumb/track slots — needs `@OptIn(ExperimentalMaterial3Api::class)`) |
| Navigation Compose | 2.8.4 |
| Lifecycle | 2.8.7 (runtime-ktx + viewmodel-compose + **runtime-compose** for `collectAsStateWithLifecycle`) |
| Media3 (ExoPlayer + PlayerView + UI) | **1.5.1** |
| Room | 2.6.1 (with KSP for code-gen) |
| DataStore Preferences | 1.1.1 |
| Gson | 2.11.0 |
| Java toolchain | 17 |

All versions in `gradle/libs.versions.toml`. Don't drop minSdk below 24 (Media3 baseline).

---

## 4. Project Structure

```
Tactics Library/                          ← user's project root
├── app_project/                          ← Android Studio project
│   ├── PROJECT_HANDOFF.md                ← original spec
│   ├── HANDOFF.md                        ← THIS FILE
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   ├── gradle.properties
│   ├── gradle/{libs.versions.toml, wrapper/}
│   ├── gradlew, gradlew.bat
│   ├── data-source/                      ← build-time codegen, not shipped in APK
│   │   ├── snowboard_tactics.xlsx        (EN content, 5 sheets × 40 rows)
│   │   ├── 单板滑雪教学技术_CASI术语版.xlsx (ZH content, same structure)
│   │   ├── inspect_xlsx.py               (recon script — one-off)
│   │   └── generate_tactics_data.py      (Excel → TacticsData.kt; idempotent)
│   └── app/src/main/
│       ├── AndroidManifest.xml           (portrait by default + configChanges for rotation)
│       ├── res/
│       │   ├── layout/video_player_surface.xml  ← PlayerView with surface_type="texture_view"
│       │   ├── values/{strings,colors,themes}.xml
│       │   ├── drawable/{ic_launcher_*.xml}
│       │   └── mipmap-anydpi-v26/{ic_launcher,ic_launcher_round}.xml
│       └── java/com/snowboardtactics/app/
│           ├── MainActivity.kt           (NavHost: list / detail/{id} / settings; provides LocalLanguage)
│           ├── data/
│           │   ├── TacticsData.kt        ← GENERATED, 40 Tactic literals (~57 KB)
│           │   ├── model/
│           │   │   ├── Language.kt          (EN, ZH enum)
│           │   │   ├── LocalizedText.kt
│           │   │   ├── SkillFocus.kt        (5 values with .label(language))
│           │   │   └── Tactic.kt
│           │   ├── db/
│           │   │   ├── UserDataEntities.kt  (single table user_tactic_data)
│           │   │   ├── UserDataDao.kt
│           │   │   └── AppDatabase.kt       (Room singleton via .get(context))
│           │   ├── repository/
│           │   │   ├── LanguageManager.kt   (DataStore-backed, exposes Flow<Language>)
│           │   │   ├── UserDataRepository.kt(fire-and-forget setters on its own scope ★)
│           │   │   └── VideoRepository.kt   (download + cache + backBuffer + statuses Flow)
│           │   └── backup/
│           │       ├── BackupModels.kt      (Gson DTOs)
│           │       └── BackupManager.kt
│           ├── viewmodel/
│           │   ├── DrawerCategory.kt        (sealed: All / Focus(f) / FavoritesOnly)
│           │   ├── FilterState.kt           (with .activeCount for badge)
│           │   ├── TacticListEntry.kt
│           │   ├── MainViewModel.kt         (Flow combine of 5 sources)
│           │   ├── TacticDetailViewModel.kt
│           │   └── SettingsViewModel.kt     (+ OfflineStatus data class)
│           ├── ui/
│           │   ├── components/
│           │   │   ├── DrawerContent.kt
│           │   │   ├── TacticListItem.kt
│           │   │   ├── DifficultyDialog.kt
│           │   │   ├── NotesField.kt        (real-time save + lastSeen sync)
│           │   │   └── VideoPlayer.kt       ← THE BIG ONE (~600 lines, see §6)
│           │   ├── screens/
│           │   │   ├── TacticListScreen.kt
│           │   │   ├── TacticDetailScreen.kt
│           │   │   ├── FilterSheet.kt
│           │   │   ├── SettingsScreen.kt
│           │   │   └── SettingsDialogs.kt
│           │   └── theme/{Color,Theme,Type}.kt   (Material 3 light scheme; no dynamic color)
│           └── util/
│               ├── LocalLanguage.kt         (CompositionLocal<Language>)
│               ├── UiStrings.kt             (60+ LocalizedText constants)
│               └── VideoConfig.kt           (RELEASE_TAG + URL template)
├── video_compress.py                     ← raw → SDR HEVC, GOP=1, CRF=18 (currently running)
├── match_filenames.py                    ← one-off fuzzy renamer (already used, not needed again)
├── resources/
│   ├── snowboard_tactics.xlsx            ← canonical EN source
│   ├── 单板滑雪教学技术_CASI术语版.xlsx     ← canonical ZH source
│   └── in_library/
│       ├── raw_videos/                   (user's original recordings)
│       ├── sanitized_videos/             (40 mp4s named to match tactic IDs)
│       └── compressed_videos/            (40 mp4s — being regenerated right now)
└── (other personal stuff)
```

---

## 5. Architecture Notes

### Single-activity + Compose Navigation

`MainActivity` hosts a `NavHost` with three routes: `list`, `detail/{tacticId}`, `settings`. No fragments. `MainActivity` collects `LanguageManager.language` as a Compose state and exposes it via `LocalLanguage` CompositionLocal — every composable reads `LocalLanguage.current` to render in the right language. **The OS locale is intentionally ignored**; in-app toggle is the only language switch.

### Repository pattern with long-lived scopes

`UserDataRepository`, `VideoRepository`, `BackupManager`, and `LanguageManager` are all `@Volatile`-singleton'd via `.get(context)`. **Critically**, `UserDataRepository` and `VideoRepository` hold their own `CoroutineScope(SupervisorJob() + Dispatchers.IO)` so writes survive ViewModel cancellation (this fixed a bug where typing notes and immediately hitting Back would lose the last-typed characters).

### Notes save behavior (non-obvious)

`NotesField` has **no debounce** — every keystroke fires `onCommit`. The repository writes are fire-and-forget on its own scope. There's a clever `lastSeen` mechanism to handle the case where the StateFlow emits the saved value back: the field accepts external updates only when local text matches lastSeen (= user hasn't diverged). See `NotesField.kt` comments.

### Room

Single-table design: `user_tactic_data(tactic_id PK, is_favorite, rating?, note, updated_at)`. Rows are deleted when all three are at default (so the table reflects "what did the user touch"). The Repository handles upsert-vs-delete logic.

### Language strings

UI labels are *not* in `strings.xml`. They live in `util/UiStrings.kt` as named `LocalizedText` constants (`en` and `zh` fields), read via `UiStrings.foo.get(language)`. This is intentional — keeps the OS-locale-independent toggle clean and lets us see both translations side-by-side in source.

### Video player (the complicated one)

`VideoPlayer.kt` is ~600 lines. Key responsibilities:

1. **ExoPlayer lifecycle** — created in `remember(videoUri)`, released in `DisposableEffect`. Position + speed saved across config changes via `rememberSaveable(tacticId)`.
2. **HTTP source config** — `DefaultHttpDataSource.Factory` with `setAllowCrossProtocolRedirects(true)` and a `User-Agent` for GitHub CDN. Wrapped in `DefaultDataSource.Factory` so `file://` URIs still go through `FileDataSource`.
3. **60s backBuffer** via `DefaultLoadControl.Builder().setBackBuffer(60_000, true)` → backward seeks land in memory instead of re-reading the file.
4. **PlayerView from XML** (`res/layout/video_player_surface.xml`) with `surface_type="texture_view"` — required so the exit-screen fade animates the video together with the rest of Compose (SurfaceView is composited outside the view tree).
5. **`useController=false`** — we draw all UI ourselves in Compose.
6. **Custom gesture detector** (`detectVideoGestures`) — single tap, double tap, long-press-start, long-press-end. Built on `awaitEachGesture` because the stock `detectTapGestures` doesn't expose long-press release (we need it to revert the 2x speed override).
7. **Swipe-down to exit fullscreen** — separate second `pointerInput` using `detectVerticalDragGestures`. 80dp threshold. Calls `onExitFullscreen` (which forces portrait orientation if currently landscape, then unlocks rotation 2s later).
8. **Synchronous frame step** — just `pause()` + `seekTo(target)`. Works instantly because all 40 videos are encoded with GOP=1 (every frame is an I-frame). No `play()+wait+pause()` hack any more.
9. **Position polling** for seek bar — `LaunchedEffect(showControls)` runs a `while(showControls) { delay(200); ... }` loop. Stops when controls hide.
10. **Bottom controls bar** — `time | slim slider | duration | tiny fullscreen icon`. Custom `Slider` thumb (14dp white circle) + custom track (two Boxes — using `SliderDefaults.Track` causes off-center alignment at small sizes). All sized to fit within ~24dp height total.

### Fullscreen handling

- `manualFullscreen: Boolean` (rememberSaveable) — set by user tapping fullscreen icon.
- `isLandscape` derived from `LocalConfiguration`.
- `isFullscreen = manualFullscreen || isLandscape`.
- `showFullscreenToggle = !isLandscape` — in landscape (auto-fullscreen), no toggle button; user rotates phone to exit (or swipes down — see §7).
- AndroidManifest has `configChanges="orientation|screenSize|..."` so rotation doesn't recreate the activity.
- TacticDetailScreen sets `requestedOrientation = FULL_USER` on entry (allows rotation), `PORTRAIT` on exit (locks back). The list/settings screens stay portrait.
- `movableContentOf` is used so the `VideoPlayer` (and its ExoPlayer) survives the layout swap between fullscreen `Box` and embedded `Scaffold` — no rebuffering when toggling fullscreen.

### Video encoding pipeline (offline, not in app)

```
raw_videos/                ← original recordings
  ↓ (manual / out of scope)
sanitized_videos/          ← named to match tactic IDs (one .mp4 per ID)
  ↓ video_compress.py (HDR→SDR + GOP=1 + CRF=18)
compressed_videos/         ← upload to GitHub Releases v1
  ↓
GitHub Releases v1         ← URL: github.com/MountStonne/snowboard-tactics-videos/releases/download/v1/<id>.mp4
  ↓ VideoRepository.download(id)
context.filesDir/videos/<id>.mp4  ← app-private cache
  ↓ VideoRepository.playbackUri(id)
ExoPlayer
```

`video_compress.py` configuration (relative to `Tactics Library/`):
- INPUT_DIR = `resources/in_library/sanitized_videos`
- OUTPUT_DIR = `resources/in_library/compressed_videos`
- Encoder: `hevc_nvenc` (NVIDIA hardware HEVC) on WSL with CUDA
- CRF = 18, PRESET = slow, GOP = 1, BF = 0
- VBR + spatial-aq + temporal-aq + rc-lookahead 32 (NVENC quality flags)
- `-vf` chain: `zscale → tonemap=hable → BT.709 → yuv420p` (HDR→SDR)

Runs in WSL (`wsl bash -c "python3 video_compress.py"`). The hardware NVENC + CPU tone-map combo gets ~0.45x realtime → about 1.5–2 minutes per ~40s video, ~1 hour total for the batch.

---

## 6. Key Files & Where to Edit What

| Task | File |
|---|---|
| Add/change a tactic | Edit Excel → re-run `data-source/generate_tactics_data.py` |
| Add a UI label | `util/UiStrings.kt` (add a `LocalizedText` constant) |
| Tweak video controls | `ui/components/VideoPlayer.kt` |
| Tweak list filtering | `viewmodel/MainViewModel.kt` (`matchesCategory/Search/Filter`) |
| Tweak settings layout | `ui/screens/SettingsScreen.kt` |
| Add a settings action | `viewmodel/SettingsViewModel.kt` (action) + `SettingsScreen.kt` (UI) + `UiStrings.kt` (label) |
| Tweak Compose theme | `ui/theme/Color.kt`, `Theme.kt` |
| Change video URL | `util/VideoConfig.kt` (`RELEASE_TAG` + URL template) |
| Change encoded video params | `video_compress.py` |

---

## 7. Implemented Features (everything that works)

### Browsing
- Drawer with: All Tactics (40), Edging (9), Pivot (10), Position & Balance (9), Pressure (7), Timing & Coordination (5), Favorites (N), Settings
- Drawer + filter compose as AND (e.g., "Edging" + "favorites only" = favorited Edging tactics)
- Real-time **name-only** search (started as full-text, narrowed per user feedback)
- Filter bottom sheet: multi-select main focus, multi-select alt focus, difficulty range slider, show-unrated checkbox, favorites-only switch
- Filter badge counts **individual selected items** (e.g., 2 main chips + 1 alt chip = "3"), not active categories
- "No results" empty state
- Bilingual toggle (🌐 in topbar) — instant switch, persisted via DataStore (defaults to ZH)

### Tactic detail
- TopAppBar order: back ← name → ★ favorite + 🌐 language (favorite to LEFT of language)
- Tactic name, main + alt focus chips, video, download status, difficulty button (opens 1-10 picker dialog with Clear), What / Why / How sections, Notes
- Notes save in real time, accept external updates (re-entry shows saved text), 0% chance of data loss
- Difficulty rating → null = unrated, shown as "—" in list

### Video player (in the detail screen)
- ExoPlayer with custom Compose UI (no PlayerView controller)
- Center play/pause icon: single-tap shows, single-tap hides, **auto-hide after 2s** while playing
- Double-tap: play/pause
- Long-press: 2x speed while held; speed badge in top-left shows `2x`
- Speed chips: 0.25 / 0.5 / 0.75 / 1.0 / 1.25 / 1.5 / 2.0
- Speed badge shows ANY non-1x speed (from chip or from long-press)
- **Frame step** ⏮ / ⏭ — configurable count via 28×40dp number input box, default 10, persisted in process-shared `mutableIntStateOf` (resets on app restart)
- Seek bar — slim 14dp thumb + 3dp track, drag to scrub. Shows in sync with play/pause icon (same `showControls`). Auto-hide pauses while user is scrubbing.
- Fullscreen toggle — small icon at the right end of the seek-bar background
- Auto-fullscreen on landscape rotation, auto-exit on portrait
- Manual fullscreen (portrait): tap toggle button
- Swipe-down anywhere on the video while fullscreen → exits (in landscape, also force-rotates back to portrait)
- Position + speed survive config changes via `rememberSaveable(tacticId)`
- Background pause via `LifecycleEventObserver` (no auto-resume on foreground)

### Download / Offline
- Per-tactic 📥 button on detail page — `OutlinedButton` → progress with bytes + cancel → "✅ Available offline" + 🗑 remove
- **Offline mode** in Settings: card showing `cached/total`, "Download all" button → serialized batch (one HTTP at a time), cancellable; shows progress bar; becomes "✅ All offline" when done
- Clear video cache (in Settings): shows count + total size; confirmation dialog

### Backup
- Export current data to `<filename>.json` in `getExternalFilesDir(null)/backups/` — user can rename
- View backup files (count + dir path + per-file timestamp/size + delete button)
- Import: choose from existing backups; **replaces** local data (with confirmation warning)
- Reset all data: deletes all favorites/ratings/notes (confirmation; explicitly mentions backups and tactic content are NOT affected)

### Theme
- Material 3 light scheme: snowy white background, navy primary, orange secondary
- No dynamic color (intentional — keeps EN/ZH builds visually identical)
- Adaptive launcher icon (vector drawable, snowboard silhouette)
- App locked to portrait at the Activity level, **except** detail screen which allows rotation while it's the current screen

---

## 8. Non-Obvious Design Decisions

These are things that look weird in the code but are intentional. Don't "fix" them without thinking:

1. **Repository writes are fire-and-forget on a long-lived `CoroutineScope`**, not `viewModelScope`. Reason: typing notes + hitting Back was losing characters because viewModelScope cancelled before the write completed.

2. **`movableContentOf` for VideoPlayer** in TacticDetailScreen. Reason: toggling fullscreen swaps the parent Composable (Scaffold ↔ Box), and without `movableContentOf` the ExoPlayer + PlayerView would be destroyed and recreated → re-buffering, lost position, flicker.

3. **PlayerView inflated from XML** (not constructed with `PlayerView(ctx)`). Reason: only XML can set `surface_type="texture_view"`. SurfaceView (the default) doesn't participate in Compose's fade-out animation, so back-navigation leaves the video frame visible for ~500ms after the rest of the screen has faded.

4. **GOP=1 everywhere in the encoded videos**, with frame step being just `pause() + seekTo()`. Older versions had a complex `play() → VideoFrameMetadataListener → pause()` pipeline to force a render after paused seek; with GOP=1 every frame is its own keyframe so plain `seekTo` immediately repaints. The complexity was deleted.

5. **`backBuffer = 60_000`** in DefaultLoadControl. ExoPlayer's default is 0, which makes backward seeks re-read from disk (visibly slower than forward seeks). 60s keeps the whole video in memory for short clips.

6. **Hardware NVENC encoding** uses `-cq` not `-crf` internally; the `-crf` CLI flag is translated. We pass both `-rc vbr` + `-cq 18` explicitly for clarity.

7. **HDR→SDR tone-mapping is baked into the file**, not done at playback. Reason: TextureView (which we use for animation sync, see #3) doesn't get the hardware tone-map that SurfaceView gets from SurfaceFlinger, so HDR videos look very dark in app. The encoder does it once with proper Hable tone-mapping, every player sees normal SDR.

8. **App-private cache dir** (`context.filesDir/videos/`), not Downloads or external storage. Reason: no permissions needed, auto-cleaned on uninstall, fine for our use.

9. **JSON backup writes to `getExternalFilesDir(null)/backups/`** (the app-private external dir). User-visible via the system Files app under `Android/data/com.snowboardtactics.app/files/backups/`. Survives app updates, gone on uninstall. Trade-off vs SAF: simpler code, can list existing backups.

10. **Compose's stock `detectTapGestures` is NOT used** for the video. We have our own `detectVideoGestures` (in `VideoPlayer.kt`) because stock doesn't expose long-press *release*, which we need to revert 2x speed back to the chip's chosen speed. Built on `awaitEachGesture` + `withTimeout(longPressTimeout) { waitForUpOrCancellation() }`.

11. **Swipe-down for fullscreen exit is a SECOND `pointerInput`**, layered alongside the tap detector. They coexist because `detectVerticalDragGestures` requires touch-slop to be crossed before activating, and the tap detector cancels itself if its `waitForUpOrCancellation` gets a consumed event.

12. **`FRAMES_PER_STEP` lives in a process-shared `mutableIntStateOf`** at file top level (not `rememberSaveable`). User's preference persists across navigating between tactics but resets on app restart. Trade-off vs DataStore: simpler, no persistence churn for a transient setting.

---

## 9. Build & Run

```bash
# Open project in Android Studio
File → Open → Tactics Library/app_project

# Run on device (USB debugging enabled)
Click ▶ (Shift+F10)
```

First Gradle sync downloads ~500MB of dependencies. After that, incremental builds are fast.

**Connected real device > emulator**. Emulator can't decode HEVC HDR (which is why we re-encoded to SDR). On a Samsung Galaxy phone, everything Just Works.

To regenerate tactic data after editing the Excel files:
```bash
wsl bash -c "cd '/mnt/c/.../app_project' && python3 data-source/generate_tactics_data.py"
```

To re-encode videos (rare):
```bash
wsl bash -c "cd '/mnt/c/.../Tactics Library' && python3 video_compress.py"
```

(Both require WSL with Python 3 + ffmpeg with libzimg + NVIDIA NVENC. The user has all of this on their machine.)

---

## 10. Known Edge Cases & Things to Watch

- **Streaming + frame step**: the first frame step after a fresh stream may wait for the buffer (up to several hundred ms). Subsequent steps within the buffered range are instant. Once the user downloads the video offline, everything is instant.
- **App restart resets frame-step count** (back to 10). Persistence wasn't requested.
- **Manual fullscreen + rotate to landscape**: the rotation is captured by `isLandscape`, fullscreen stays on (no change). On rotate back to portrait, fullscreen stays on (because `manualFullscreen=true`). User must tap exit icon or swipe down.
- **Swipe-down in landscape**: forces orientation back to portrait. If user is still physically holding the phone in landscape, the app re-enters auto-fullscreen after 2s when we unlock rotation. Acceptable trade-off vs locking forever.
- **No analytics, no crash reporting** — user explicitly said this is a personal tool. Don't add Firebase or anything without asking.
- **No tests** — the user didn't ask for them; the surface is mostly UI and the dev cycle is "tap around on the phone". Don't suggest adding tests unless asked.
- **`compileSdk=35` warning** about Android 15 — ignore. We deliberately keep `targetSdk=34`.

---

## 11. How the User Likes to Work

- **Chinese chat, English code comments**. Mirrors the bilingual nature of the app.
- **Show before doing big changes**: explain the plan briefly, then ask "go?" or just commit if it's small.
- **No tests**. The user verifies by running on their phone.
- **No premature optimization**. The user says "I'm not a pro Android dev" — explain trade-offs in plain words.
- **One-file changes are fine without ceremony**. Multi-file changes: enumerate what's touched.
- **Don't bloat unnecessarily**: keep PROJECT_HANDOFF.md (the spec) as-is; this file is the running log.
- **When the user is wrong about a fix** (e.g. "the file is too big"), explain why and propose an alternative — they're receptive to "actually, here's a better approach".
- **The user uses VS Code + Android Studio + WSL bash** comfortably. PowerShell on Windows works too. They don't have ffmpeg on Windows PATH but WSL has full ffmpeg.
- **Background tasks**: use Claude Code's `run_in_background` for long jobs (video encoding, etc.). Don't poll with `Start-Sleep`.

---

## 12. Open / Possible Next Steps

In rough priority:

1. **Verify the re-encoded videos look right** on the phone (the user is doing this now).
2. **Maybe**: build a signed release APK so the user can install/share without Android Studio attached. Phase E of the original handoff. Needs:
   - Bump `versionCode` / `versionName` in `app/build.gradle.kts`
   - Generate a keystore (one-time)
   - `Build → Generate Signed Bundle / APK → APK → release`
   - Distribute APK
3. **Maybe**: settings screen `About` section (version, GitHub link, credits to CASI) — mentioned in original spec, not done.
4. **Maybe**: download all videos as a *prefetch* (the offline-mode card already does this — verify it works post-re-encode).

The user has not committed to any of these. Wait for them to ask.

---

## 13. Quick Reference: Where Stuff Is

```
TacticsData.kt           → 40 Tactic literals (generated)
MainActivity.kt          → NavHost + LocalLanguage provider
MainViewModel.kt         → list filtering combine(5 sources)
TacticDetailViewModel.kt → per-detail VM (tactic + userData StateFlow)
SettingsViewModel.kt     → backups + offline stats + actions
UserDataRepository.kt    → user-data writes (fire-and-forget on own scope)
VideoRepository.kt       → download + cache + statuses Flow + downloadAll
BackupManager.kt         → JSON export/import + list/delete
LanguageManager.kt       → DataStore-backed language pref
VideoPlayer.kt           → ★ everything video, ~600 lines
TacticDetailScreen.kt    → orchestrates orientation + fullscreen + movableContentOf
SettingsScreen.kt        → Offline section + Data management section
UiStrings.kt             → all UI labels as bilingual constants
VideoConfig.kt           → GitHub URL template + RELEASE_TAG
```

---

End of handoff. The next conversation should be able to pick up from here.
