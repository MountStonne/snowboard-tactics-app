# PROJECT HANDOFF — 单板战术库 / Snowboard Tactics

> This document is a complete handoff from a prior planning session to you (Claude Code in Claude Desktop's Code mode). The product owner (the human you'll be working with) has already made all the major decisions documented below. **Read this entire document carefully before writing any code.** Then build the Android app as specified.

---

## 1. Project Overview

Build a native Android app called:

- **English name:** Snowboard Tactics
- **Chinese name:** 单板战术库

The app is a personal-use tool for a snowboard instructor / enthusiast to browse and manage **40 snowboard teaching tactics** (drills/exercises), each with a demonstration video. It is **NOT** intended for Google Play distribution — the product owner will build the APK themselves and install it on their phone (and possibly share with friends via APK file).

### Core value
- Browse 40 snowboarding teaching tactics organized by 5 core skill categories
- Watch a demo video for each tactic (with pause + slow-motion playback)
- Filter, search, favorite, rate difficulty, take notes per tactic
- Switch between English and Chinese (CASI official terminology) at any time
- Backup/restore personal data (favorites, ratings, notes) via a JSON file for device migration

---

## 2. Tech Stack (Already Decided — Do Not Change)

| Layer | Choice | Reason |
|---|---|---|
| UI | **Jetpack Compose** + **Material 3** | Modern, less boilerplate than XML |
| Architecture | **MVVM** (ViewModel + StateFlow) | Standard for Compose |
| Local DB | **Room** | For user data (favorites, ratings, notes) |
| Preferences | **DataStore** (Preferences) | For language setting |
| Video player | **AndroidX Media3 / ExoPlayer** | Supports playback speed (slow-mo), pause, streaming from URLs |
| JSON | **Gson** | For import/export |
| Navigation | **Navigation Compose** | Type-safe navigation |
| Min SDK | **24** (Android 7.0) | ~98% device coverage |
| Target SDK | **34** | Current standard |
| Language | **Kotlin** | Default |
| Build | **Gradle Kotlin DSL** (`build.gradle.kts`) | Modern |

**No third-party services beyond GitHub.** No Firebase, no analytics, no crash reporting. Keep dependencies minimal.

---

## 3. Data: 40 Tactics (Bilingual, Already Curated)

The 40 tactics are organized into **5 skill categories** (a.k.a. "main skill focus"):

| English Category | Chinese Category | # of Tactics |
|---|---|---|
| Edging | 用刃 | 9 |
| Pivot | 轴转 | 10 |
| Position & Balance | 站姿与平衡 | 9 |
| Pressure | 压力 | 7 |
| Timing & Coordination | 时机与协调性 | 5 |
| **TOTAL** | | **40** |

Each tactic has the following fields (all bilingual EN/ZH):
- **Tactic Name** (name)
- **What** (what you're going to learn)
- **Why** (the purpose / why do this)
- **How** (the steps to perform it)
- **Main Skill Focus** (one of the 5 categories above)
- **Alternative Skill Focus** (zero or more of the 5 categories; can be empty)

Each tactic also has a **stable ID** which is also the video filename stem. **IDs are immutable** — even if the product owner renames a tactic later, the ID and video filename stay the same.

### The 40 Tactics with IDs (Authoritative List)

| # | ID (= video filename stem) | EN Name | ZH Name | Main Focus | Alt Focus |
|---|---|---|---|---|---|
| 1 | `clock_face_analogy` | The Clock Face Analogy | 时钟表盘比喻 | Edging | — |
| 2 | `stop_n_hops` | Stop 'n Hops | 刹停起跳 | Edging | Pressure |
| 3 | `hopping_between_turns` | Hopping Between the Turns | 弯间双脚跳 | Edging | Pressure |
| 4 | `inverse_traverse` | Inverse Traverse | 反向横贯雪道 | Edging | Position & Balance |
| 5 | `pour_water_from_boots` | Pour Water from Boots | 倒掉雪靴里的水 | Edging | Pressure |
| 6 | `sidecut_turns` | Sidecut Turns | 边刃转弯 | Edging | Pressure, Position & Balance |
| 7 | `speed_checks` | Speed Checks | 速度检查 | Edging | Pivot |
| 8 | `spray_the_trees` | Spray the Trees | 向树上溅雪 | Edging | Pressure, Timing & Coordination |
| 9 | `static_edging_exercise` | Static Edging Exercise | 静态立刃练习 | Edging | Position & Balance |
| 10 | `garland_chicken_out` | Garland / Fall-Line Pivot / "Chicken-Out" Turns | 阶梯式/滚落线轴转/「退缩」式转弯 | Pivot | Edging, Timing & Coordination |
| 11 | `fish_roller_coaster_turns` | Fish Turns / Roller Coaster Turns | 鱼形转弯/过山车转弯 | Pivot | Timing & Coordination |
| 12 | `headlights_on_knees` | Headlights on Knees | 膝盖上的大灯 | Pivot | — |
| 13 | `motorboat_exercise` | The Motorboat Exercise | 船外机练习 | Pivot | — |
| 14 | `rail_to_rail` | Rail to Rail | 刃到刃 | Pivot | Edging, Timing & Coordination |
| 15 | `static_steering_mason_jar` | Static Steering Exercise / Mason Jar | 静态操控练习/玻璃罐 | Pivot | — |
| 16 | `static_rotation_exercise` | Static Rotation Exercise | 静态旋转练习 | Pivot | — |
| 17 | `twist_the_disks` | Twist the Disks | 脚拧固定器 | Pivot | — |
| 18 | `x_turns` | X-Turns | X形转弯 | Pivot | Position & Balance, Pressure |
| 19 | `arms_restricted_carving` | Arms Restricted Carving | 限制手臂刻滑 | Pivot | Position & Balance |
| 20 | `switch_hands` | Switch Hands | 调换手 | Position & Balance | — |
| 21 | `butter_yoga_freestyle_triangle` | Butter Yoga & The Freestyle Triangle | 黄油瑜伽与自由式三角 | Position & Balance | — |
| 22 | `flatland` | Flatland | 平花 | Position & Balance | Pivot, Edging, Pressure, Timing & Coordination |
| 23 | `traversing_with_flexion` | Traversing with Flexion | 屈曲横贯雪道 | Position & Balance | — |
| 24 | `hop_in_carved_traverse` | Hop in Carved Traverse | 刻滑横贯雪道跳跃 | Position & Balance | Pressure |
| 25 | `sliding_360s_on_snow` | Sliding 360's On Snow | 雪上推雪式360 | Position & Balance | Pivot, Edging, Pressure, Timing & Coordination |
| 26 | `static_jump_t_stance` | Static Jump / T-Stance | 静态起跳/T字站姿 | Position & Balance | — |
| 27 | `switch_riding` | Switch Riding | 反脚滑行 | Position & Balance | Pivot, Edging, Pressure, Timing & Coordination |
| 28 | `toe_to_toe_heel_to_heel` | Toe to Toe & Heel to Heel | 脚尖刃到脚尖刃与脚跟刃到脚跟刃 | Position & Balance | Pivot, Edging, Pressure, Timing & Coordination |
| 29 | `cowboy_knees` | Cowboy Knees | 牛仔站姿 | Pressure | Position & Balance |
| 30 | `dolphin_turns` | Dolphin Turns | 海豚转弯 | Pressure | Position & Balance |
| 31 | `fall_line_stops` | Fall-Line Stops | 滚落线刹停 | Pressure | Position & Balance, Edging |
| 32 | `ollies_nollies` | Ollies & Nollies | 板尾起跳与板头起跳 | Pressure | Position & Balance, Timing & Coordination |
| 33 | `pump_turns` | Pump Turns | 泵动转弯 | Pressure | Edging |
| 34 | `small_straight_airs` | Small Straight Airs | 小型滞空直跳 | Pressure | Timing & Coordination |
| 35 | `static_down_un_weighting` | Static Down Un-Weighting | 静态下降卸压 | Pressure | Position & Balance, Pivot, Edging, Timing & Coordination |
| 36 | `counting_singing_gates_pylons` | Counting, Singing, Gates and Pylons | 计数、唱歌、雪杖与桩 | Timing & Coordination | — |
| 37 | `sideslipping_to_short_radius` | Side Slipping to Short Radius Turns | 从推坡转到小回转 | Timing & Coordination | — |
| 38 | `tornado_turns` | Tornado Turns | 龙卷风转弯 | Timing & Coordination | — |
| 39 | `slopestyle_run` | Slopestyle Run | 公园套路滑行 | Timing & Coordination | — |
| 40 | `top_gun_follow_the_leader` | Top Gun Turns / Follow the Leader | Top Gun转弯/跟随领队 | Timing & Coordination | — |

### Full Tactic Content (What/Why/How)

The full bilingual text for all 40 tactics (What/Why/How in EN and ZH) is in two Excel files that the product owner will provide:

- `snowboard_tactics.xlsx` (English)
- `单板滑雪教学技术_CASI术语版.xlsx` (Chinese, CASI official terminology)

**IMPORTANT:** The product owner will place these two Excel files in the project's `data-source/` folder. **You must read these Excel files (using `apache-poi` or by converting them to JSON first) and embed all 40 tactics' content directly into a Kotlin file** (e.g., `TacticsData.kt`). Do NOT load Excel at runtime — that's a heavy dependency for static data.

**Recommended approach:**
1. Write a one-off Python or Kotlin script to read both Excel files and emit a `TacticsData.kt` file containing all 40 `Tactic` objects with bilingual `LocalizedText` fields.
2. Commit the generated `TacticsData.kt` to the project.
3. If the product owner ever updates the Excel files, re-run the script.

The Excel sheet structure (both files identical, 5 sheets each — one per main focus):

| Column | Content |
|---|---|
| A | Tactic Name |
| B | What (是什么) |
| C | Why (为什么) |
| D | How (怎么做) |
| E | Main Skill Focus |
| F | Alternative Skill Focus (comma- or 、-separated, or "无"/"None" if empty) |

**Mapping rows ↔ IDs:** The order of rows in the Excel sheets matches the order in the ID table above. Row 1 of each sheet is header; rows 2+ are tactics. Use the sheet order: Edging, Pivot, Position & Balance, Pressure, Timing & Coordination.

**Alt Focus parsing notes:**
- English file may say `"None"` or `"Pivot/Steering"` — normalize `Pivot/Steering` → `Pivot`.
- Chinese file may say `"无"` or `"轴转 (Pivot)"` — strip the `(English)` suffix when matching.
- Both files separate multiple alt focuses with `,` (EN) or `、` (ZH).
- Sometimes the alt focus list includes the main focus itself (e.g., "Hopping Between the Turns" has main=Edging, alt="Edging, Pressure"). **Deduplicate: alt should never contain main.**

---

## 4. Video Storage (Already Set Up)

All 40 videos are hosted on **GitHub Releases** at:

```
https://github.com/MountStonne/snowboard-tactics-videos/releases/tag/v1
```

### Video URL Template

```
https://github.com/MountStonne/snowboard-tactics-videos/releases/download/v1/{tactic_id}.mp4
```

Example: For tactic `clock_face_analogy`, the video URL is:
```
https://github.com/MountStonne/snowboard-tactics-videos/releases/download/v1/clock_face_analogy.mp4
```

**This URL template is verified working** — GitHub serves these as clean binary direct links (no auth, no HTML wrapper, no ads). ExoPlayer can stream them directly via `MediaItem.fromUri(url)`.

### Video Access Strategy

App should check sources in this order when playing a video:

1. **Local cache** (`{app_internal_storage}/videos/{tactic_id}.mp4`) — if user has downloaded it
2. **Stream from GitHub URL** — default

**NOT supported:** User-imported videos. The product owner explicitly opted out of letting users replace videos via the app. The product owner will update videos by re-uploading to GitHub (overwriting same filename, or by creating a new release tag).

### Download to Local Cache

- On each tactic detail screen, show a "📥 Download for offline" button.
- After download, button changes to "✅ Available offline" with a "🗑️ Remove cache" option.
- In Settings, provide a "Download all videos" bulk button (for users with WiFi to cache all 40 at once).
- Show download progress (bytes/total or percentage).
- Use `OkHttp` or Android's built-in `DownloadManager` (your call; `DownloadManager` is simpler).

### Video Updates

If the product owner uploads a v2 release later, the app should be flexible:
- Hard-code v1 URL template for now.
- But put the version (`v1`) into a single constant (e.g., `VideoConfig.RELEASE_TAG = "v1"`) so updating later is one line of code.
- Bonus (optional): Add a "Check for updates" feature in Settings that compares local cache HEAD requests against GitHub to detect newer videos. **Skip this for v1 of the app** — keep it simple.

---

## 5. Feature Specs (Detailed)

### 5.1 Left Drawer / Side Nav

- Material 3 `NavigationDrawer`
- **6 categories:**
  1. **All Tactics** (全部动作) — shows all 40
  2. **Edging** (用刃) — shows 9
  3. **Pivot** (轴转) — shows 10
  4. **Position & Balance** (站姿与平衡) — shows 9
  5. **Pressure** (压力) — shows 7
  6. **Timing & Coordination** (时机与协调性) — shows 5
- Each item shows count badge (e.g., "用刃 (9)")
- Selecting a category filters the main list to that category only
- Drawer should also contain entry to: **Settings**, **Favorites** (a virtual category showing all favorited tactics)

### 5.2 Tactic List Screen (default screen)

For each tactic, list item shows ONLY:
- **Tactic name** (in current language)
- **Main skill focus** (as a small chip/badge in current language)
- **Favorite icon** (★ filled if favorited, ☆ outline if not) — tappable to toggle
- **Difficulty rating** if set (e.g., "5/10"), else "—"

Do NOT show What/Why/How on the list. Those only appear in the detail screen.

Tap an item → open Tactic Detail Screen.

### 5.3 Search

- Search bar at top of list screen (collapsible or always visible — your call, prefer always visible for simplicity)
- Search matches against: tactic name (current language), What, Why, How (current language)
- Case-insensitive
- Real-time filtering as user types
- Search persists across language switches (re-run with current language's content)

### 5.4 Filter

- Filter icon on top app bar opens a `ModalBottomSheet` or full-screen dialog with:
  - **Main Skill Focus:** multi-select chips (5 categories)
  - **Alternative Skill Focus:** multi-select chips (5 categories)
  - **Difficulty Range:** slider, 1 to 10 (with separate "Show unrated" checkbox)
  - **Show only favorites:** toggle
- "Apply" and "Reset" buttons
- Active filters indicated by a count badge on the filter icon

### 5.5 Tactic Detail Screen

Show all of:
- **Tactic name** (large, current language)
- **Main skill focus** chip
- **Alt skill focus** chips (if any)
- **Video player** (ExoPlayer with PlayerView in Compose via `AndroidView`)
  - Standard controls: play/pause, seek bar, full-screen button
  - **Playback speed selector**: 0.25x, 0.5x, 0.75x, 1.0x (default), 1.25x, 1.5x, 2.0x
    - For slow-motion analysis, 0.25x and 0.5x are key
  - Auto-play OFF (user taps play)
  - Don't restart video when returning to screen (preserve position via `rememberSaveable`)
- **Download button** (📥 / ✅) as described in section 4
- **Favorite button** (★) at top right of detail screen — also toggles favorite
- **Difficulty rating** button → opens dialog with 10 chips (1-10), tap to set, tap "Clear" to unrate
- **What / Why / How** sections — clearly labeled headers, body text below each
- **Notes field** — multi-line TextField, placeholder "添加笔记…" / "Add notes…", auto-saves on every change (debounce 500ms is fine)

### 5.6 Language Switching

- Globe icon (🌐) at top-right of every screen's TopAppBar
- Tap toggles EN ↔ ZH instantly (no app restart)
- Persisted via DataStore Preferences
- Default language: **Chinese** (the product owner is in China and the Chinese version is the primary one)
- All UI strings (button labels, headers, errors, etc.) plus all tactic content must switch

**Implementation:** Don't use Android's locale system. Use a `LanguageManager` that holds a `StateFlow<Language>` (EN or ZH), and have UI read both `tactic.name.en` and `tactic.name.zh` via a helper `tactic.name.get(language)`.

### 5.7 Favorites

- Tap ★ on list item or detail screen to toggle
- Stored in Room
- A virtual "Favorites" category in the drawer shows all favorited tactics
- Filter dialog has a "Show only favorites" toggle

### 5.8 Difficulty Rating (1-10)

- User-set, persisted in Room
- Display as "5/10" or just "5" with a small label
- **Unrated** displayed as "—"
- Filter system uses ratings as a range slider (e.g., show only 3-7); user can also choose "Show unrated"

### 5.9 Notes (per tactic)

- Plain text, no markdown
- Auto-save with 500ms debounce
- Stored in Room
- No character limit (set a soft cap of 10,000 chars if needed, but unlikely to hit)

### 5.10 Export / Import User Data

**Export:**
- Settings → "导出我的数据" / "Export my data"
- Generates JSON file named `snowboard_tactics_backup_YYYY-MM-DD_HHmmss.json`
- Content:
  ```json
  {
    "app_version": "1.0",
    "exported_at": "2026-05-24T15:30:00Z",
    "schema_version": 1,
    "data": {
      "favorites": ["clock_face_analogy", "x_turns"],
      "ratings": {
        "clock_face_analogy": 7,
        "x_turns": 9
      },
      "notes": {
        "clock_face_analogy": "Try this on green run first",
        "x_turns": "The hop timing is critical"
      }
    }
  }
  ```
- Use Android's Storage Access Framework (`ACTION_CREATE_DOCUMENT`) so user picks save location (Downloads, Drive, etc.)

**Import:**
- Settings → "导入数据" / "Import data"
- Use `ACTION_OPEN_DOCUMENT` to pick a JSON file
- Confirmation dialog: "这将合并/覆盖你的本地数据,确定吗?" / "This will merge/overwrite your local data. Continue?"
- **Merge strategy:** Union of favorites, latest value wins for ratings and notes (treat imported file as more recent if `exported_at` is newer than any local timestamp; otherwise still apply but warn user)
- Validate JSON schema before applying; show error if malformed
- After import, show summary toast: "Imported 12 favorites, 8 ratings, 5 notes"

### 5.11 Settings Screen

- Language toggle (also available globally via 🌐)
- Export data
- Import data
- "Download all videos" (with progress)
- "Clear all video cache"
- About: version, GitHub repo link, credits to CASI

---

## 6. Project Structure (Suggested)

```
SnowboardTactics/
├── data-source/                         ← Excel files go here, scripts read them
│   ├── snowboard_tactics.xlsx
│   ├── 单板滑雪教学技术_CASI术语版.xlsx
│   └── generate_tactics_data.py         ← Script that reads Excel, generates Kotlin
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/
│       │   ├── values/strings.xml       ← English UI strings
│       │   ├── values-zh/strings.xml    ← Chinese UI strings (optional, since we manage language ourselves)
│       │   └── ...                       ← icons, themes
│       └── java/com/snowboardtactics/app/
│           ├── MainActivity.kt
│           ├── data/
│           │   ├── model/
│           │   │   ├── Tactic.kt
│           │   │   ├── SkillFocus.kt
│           │   │   ├── LocalizedText.kt
│           │   │   └── Language.kt
│           │   ├── TacticsData.kt        ← Generated from Excel; all 40 tactics
│           │   ├── db/
│           │   │   ├── AppDatabase.kt
│           │   │   ├── UserDataDao.kt
│           │   │   └── UserDataEntities.kt   ← Favorite, Rating, Note tables
│           │   ├── repository/
│           │   │   ├── TacticsRepository.kt
│           │   │   ├── UserDataRepository.kt
│           │   │   ├── LanguageManager.kt
│           │   │   └── VideoRepository.kt      ← Download/cache management
│           │   └── backup/
│           │       └── BackupManager.kt        ← JSON export/import
│           ├── ui/
│           │   ├── theme/
│           │   │   ├── Color.kt
│           │   │   ├── Theme.kt
│           │   │   └── Type.kt
│           │   ├── screens/
│           │   │   ├── MainScreen.kt           ← Scaffold with drawer
│           │   │   ├── TacticListScreen.kt
│           │   │   ├── TacticDetailScreen.kt
│           │   │   ├── SettingsScreen.kt
│           │   │   └── FilterSheet.kt
│           │   └── components/
│           │       ├── DrawerContent.kt
│           │       ├── TacticListItem.kt
│           │       ├── LanguageToggleButton.kt
│           │       ├── VideoPlayer.kt          ← ExoPlayer wrapper
│           │       ├── DifficultyDialog.kt
│           │       └── NotesField.kt
│           ├── viewmodel/
│           │   ├── MainViewModel.kt
│           │   ├── TacticDetailViewModel.kt
│           │   └── SettingsViewModel.kt
│           └── util/
│               ├── VideoConfig.kt              ← URL constants
│               └── Strings.kt                  ← UI string lookup helpers
└── PROJECT_HANDOFF.md                          ← this file
```

---

## 7. UI / UX Guidelines

- **Material 3** with dynamic colors disabled (use a custom palette so EN/ZH versions look identical)
- **Color theme suggestion:** snowy white background, dark navy primary, accent orange (echoes the orange titles in the source Excel/PDF)
- **Typography:**
  - English: default Material 3 fonts
  - Chinese: use system Chinese font (Noto Sans CJK SC) — Android handles this automatically; don't bundle fonts
- **Dark mode:** Support, but not required for v1. If easy, do it. Otherwise force light mode.
- **Orientation:** Portrait only by default. Allow landscape on the video player screen for fullscreen video.
- **Empty states:** "No results" with a friendly icon when filter/search returns nothing
- **Loading states:** Show progress indicator when video buffers; show skeleton/placeholder if any async data loads

---

## 8. Important Constraints & Decisions Already Made

| Decision | Final Choice |
|---|---|
| User can replace videos themselves in-app | ❌ NO — only product owner replaces via GitHub Release |
| Difficulty unset displayed as | "—" |
| Notes format | Plain text |
| Notes auto-save | Yes, 500ms debounce |
| Language toggle button location | Top right of every screen (🌐 icon) |
| Default language | Chinese (zh) |
| App icon | **Placeholder for now** — generate a simple snowboard-themed icon (e.g., a stylized snowboard or mountain). Product owner will replace later. |
| Distribution | Direct APK install (not Google Play). Make sure `build.gradle.kts` outputs a signed-or-debug APK that runs on a non-rooted phone. Generate a debug-signed APK during build. |
| Min SDK | 24 |
| Architecture | MVVM with single-Activity + Compose Navigation |

---

## 9. Development Approach (How to Work)

The product owner is **not a professional Android developer**. They can:
- Install Android Studio
- Hit "Run" on a connected phone or emulator
- Read your explanations of what each piece does

They cannot:
- Debug complex Gradle errors without help
- Decipher cryptic stack traces alone
- Make architectural decisions on the fly

**Therefore:**
1. **Write self-explanatory code with concise comments** — explain WHY, not WHAT
2. **Avoid bleeding-edge dependencies** — pick stable versions (Compose BOM 2024.02, Media3 1.2.x, etc.)
3. **Test as you go** — if you can run any unit tests or build checks, do it. Verify the build compiles before moving on.
4. **When you finish a major chunk, summarize what you did and what to verify**
5. **Don't over-engineer** — this app has one user (or a handful at most). No need for caching layers, dependency injection frameworks (Hilt/Dagger), or fancy abstractions. Simple constructors + a few singletons is fine.

### Suggested Build Order

1. **Set up project** (Gradle, dependencies, basic Compose `Hello World` that runs)
2. **Define data models** (`Tactic`, `SkillFocus`, `LocalizedText`, `Language`)
3. **Read Excel files** → generate `TacticsData.kt` with all 40 tactics
4. **Set up Room database** for user data (favorites, ratings, notes)
5. **Build LanguageManager** (DataStore-backed)
6. **Build main screen with drawer + tactic list** (no detail yet)
7. **Add search + filter** to list screen
8. **Build tactic detail screen** (text first, no video)
9. **Integrate ExoPlayer** (Media3) with playback speed control
10. **Add favorites + difficulty + notes** (Room interactions)
11. **Add video download/cache** functionality
12. **Add backup export/import** (Gson + Storage Access Framework)
13. **Polish: theme, icons, empty states, error handling**
14. **Test on the product owner's actual phone**
15. **Build release APK** (with proper signing if desired, or debug-signed for personal use)

---

## 10. Files the Product Owner Will Provide

When you start, the product owner should place these in the project root:

1. `snowboard_tactics.xlsx` (English data)
2. `单板滑雪教学技术_CASI术语版.xlsx` (Chinese data)

If they're not there yet, **ask the product owner to provide them** before generating `TacticsData.kt`. As a fallback, you can use the bilingual name + main/alt focus from the table in Section 3 of this document to start scaffolding, and fill in What/Why/How content from Excel later.

---

## 11. First Things to Do

When you read this handoff:

1. **Confirm to the product owner** that you've read and understood it
2. **Verify the Excel files are present** in the project folder
3. **Propose a high-level plan** (e.g., "I'll start by setting up the Gradle project, then..."), wait for OK
4. **Start building**

If anything is ambiguous or you spot an issue with the plan, **ask the product owner** before making assumptions. The product owner prefers being asked over silent assumptions.

---

## 12. Things NOT to Do

- ❌ Don't add Google Play services, Firebase, analytics, or any tracking
- ❌ Don't add online sign-in / user accounts
- ❌ Don't pull data from a backend other than GitHub Releases for videos
- ❌ Don't add ads or in-app purchases
- ❌ Don't bundle videos into the APK (each ~10MB × 40 = 400MB; APK would be huge)
- ❌ Don't use deprecated XML layouts — use Compose throughout
- ❌ Don't introduce Hilt / Koin / Dagger — keep it simple, manual DI is fine for this scope
- ❌ Don't add localization via Android resource qualifiers for tactic content (use the in-app LanguageManager instead)

---

## 13. Contact / Continuity

If the product owner asks "What was the rationale for X?" and it's not in this document, they have a parallel session with another Claude (the "planning Claude") who can answer historical/contextual questions. The product owner will route such questions there.

For all **build / implementation / debug** questions, you (Claude Code) are the lead.

---

**End of handoff. Welcome to the project. Let's build a great app.** 🏂
