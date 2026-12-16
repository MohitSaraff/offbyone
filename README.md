# OffByOne — Offline-First DSA Prep & On-Device Python Judge

OffByOne is a minimalist, dark-mode-first Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Navigation 3**, **Hilt**, **Room (`@Fts4`)**, **Sora Editor**, and **Chaquopy (Python 3.13)** for offline Data Structures & Algorithms study and interview preparation.

---

## Features

- **Offline-First Catalog Sync**: Fetches `data/manifest.json` on launch and pull-to-refresh, streams `data/index.json` (3,907 problems) on `Dispatchers.IO`, downloads all catalog assets before atomically replacing Room catalog tables in a single transaction, and preserves all user progress, drafts, notes, attempt logs, and mock sessions.
- **On-Device Isolated Python 3.13 Judge**: Executes user code in a separate `:py_runner` process (`PythonRunnerService`) over asynchronous `oneway` AIDL + `ParcelFileDescriptor` files, enforcing 3s per-case and 30s per-submission timeouts with process kill (`TLE`) and `linkToDeath` crash recovery (`RE`).
- **Workspace**: 3-page workspace (`Problem`, `Code`, `Output`) with background-parsed Markdown + highlighted code blocks, Sora Editor + Python TextMate highlighting, `imePadding()` symbol accessory bar (`TAB`, brackets, operators, Undo/Redo), 500ms debounced draft autosave, FSRS-5 spaced-repetition rating bar, and a "Practice only" scratchpad flow for non-judged problems.
- **Structured Roadmaps (Learn)**: Student and Professional tracks with expandable pattern modules, 2-minute concept sheets, copyable code templates, and per-module concurrent offline downloads with progress tracking.
- **Practice & Drills**: Offline `@Fts4` full-text search across title, pattern, and topics; filters for difficulty, pattern, status, bookmarked, and "Judge available" (on by default); **60-second Pattern Sprint** (with spoiler-free problem statements); and **Parsons Puzzle** with multi-line indentation (`indentLevel * 4` + per-line leading spaces) plus both button and drag-and-drop reordering.
- **Home, Timed Mocks, Analytics & Backup**: Daily challenge with deterministic offline fallback, streak & daily goal ring, FSRS-5 review queue, process-death-resilient timed mocks (`2 Medium / 45m` & `1 Medium + 1 Hard / 60m`) with locked hints/editorial and scorecards, 365-day Canvas heatmap, difficulty rings, weakest patterns, and Storage Access Framework (SAF) JSON backup export/import merged by newest timestamp.

---

## Setup & Build Requirements

### Prerequisites
- **Android SDK**: `compileSdk 37`, `targetSdk 37`, `minSdk 26`
- **JDK**: Java 17 (configured in `app/build.gradle.kts`)
- **Python 3.13** on the build host (required by Chaquopy `17.2.0`):
  - On macOS with Homebrew:
    ```bash
    brew install python@3.13
    ```
  - `app/build.gradle.kts` auto-detects `/opt/homebrew/bin/python3.13` or `/usr/local/bin/python3.13` for `chaquopy.defaultConfig.buildPython(...)`.
- **Supported ABIs**: `arm64-v8a` and `x86_64`

### Changing `BuildConfig.API_BASE_URL`
Update `buildConfigField("String", "API_BASE_URL", ...)` in [app/build.gradle.kts](app/build.gradle.kts):
```kotlin
buildConfigField("String", "API_BASE_URL", "\"https://dsa-api-ten.vercel.app/\"")
```
The trailing slash is required by Retrofit.

### Build & Test Commands
```bash
# Assemble debug APK & run all JVM unit tests
./gradlew :app:assembleDebug :app:testDebugUnitTest --console=plain

# Run connected Android instrumented tests (Room FTS4 + isolated PythonJudgeClient)
./gradlew :app:connectedDebugAndroidTest --console=plain

# Assemble R8-minified release APK
./gradlew :app:assembleRelease --console=plain
```

---

## Architecture

Single `:app` module organized by layer and feature:
- `core/network`: `DsaApiService`, `ApiDtos` (`@Serializable`, `ignoreUnknownKeys = true`), `IndexStreamParser` (streaming `JsonReader` over `data/index.json`)
- `core/database`: `AppDatabase` (exported schemas in `app/schemas/`, real `DatabaseMigrations.MIGRATION_1_2`), `@Fts4` (`ProblemSummaryFtsEntity`), `CatalogDao`, `UserDataDao`
- `core/judge`: `IPythonRunnerService.aidl`, `IPythonRunnerCallback.aidl`, `PythonRunnerService` (`android:process=":py_runner"`), `PythonJudgeClient`, `app/src/main/python/judge.py`
- `core/fsrs`: `FsrsScheduler` (pure Kotlin FSRS-5 using the 19 default `open-spaced-repetition` weights and injected `java.time.Clock`)
- `core/ui`: `OffByOneTheme` (dark-first + `#2DD4BF` accent + light counterpart), `Badges`, `AsyncMarkdown`, Navigation 3 `AppNavigator`
- `data/preferences` & `data/repository`: `AppPreferences` (DataStore), `CatalogRepository`, `UserDataRepository` (including SAF JSON backup export/import)
- `domain/model`: Immutable UI/domain models
- `feature/{home,learn,practice,workspace,drills,mock,profile}`: Screen composables + Hilt ViewModels

---

## Known Backend API & Data Findings (Phase 4 Audit)

During live API fixture inspection and the Phase 4 audit across all **27 verified Python-judged problems (829 total test cases)**, the following backend behaviors and data bugs were observed and handled defensively without modifying any expected outputs:

1. **Reference solutions format mismatch (26 of 27 judged problems failed `script` mode)**:
   - Only **`array-contains-duplicate`** (87/87 cases) ships a standalone `stdin`/stdout script in `solutions[0].code` and passes in `judge.py` `script` mode.
   - The remaining **26 of 27** judged problems (742 cases) store a `class Solution:` definition in `solutions[0].code` rather than a standalone stdin-reading script, causing `script` mode to produce empty stdout (`WA`):
     - `array-nesting` (0/30)
     - `array-partition` (0/30)
     - `container-with-most-water` (0/26)
     - `fruit-basket-arrangement-1784505601` (0/25)
     - `jump-game` (0/30)
     - `longest-consecutive-sequence` (0/30)
     - `palindrome-number` (0/5)
     - `power-of-four` (0/30)
     - `power-of-two` (0/30)
     - `single-number-ii` (0/30)
     - `the-bookshelf-organizer-1786579201` (0/31)
     - `the-concert-ticket-swap-1786406401` (0/8)
     - `the-cosmic-bitmask-1783468801` (0/30)
     - `the-fruit-market-1785888001` (0/33)
     - `the-fruit-salad-1786924801` (0/31)
     - `the-fruit-salad-frenzy-1786233601` (0/35)
     - `the-galactic-navigator-1784073601` (0/32)
     - `the-galactic-skyline-1784332801` (0/43)
     - `the-movie-theater-seating-1784246401` (0/34)
     - `the-mysterious-array-painter-1786665601` (0/34)
     - `the-mysterious-string-weaver-1786752001` (0/29)
     - `the-mysterious-temple-inscriptions-1783123202` (0/30)
     - `the-mysterious-temple-locks-1783296003` (0/29)
     - `the-mysterious-temple-of-mirrors-1786060802` (0/32)
     - `valid-parentheses` (0/29)
     - `word-search` (0/16)
   - Cross-checking those 26 problems in `solution` mode passes all 742/742 cases (829/829 overall), confirming the expected outputs themselves are consistent.

2. **Non-`solve` method names in `starterCodes.python` & solutions**:
   - `array-partition` (also returned by `/daily` on `2026-12-16`) defines `def arrayPairSum(self, nums: List[int]) -> int:`. Other problems define LeetCode-style names in `solutions` (e.g., `arrayNesting`, `isValid`). `judge.py` tries `solve` first and falls back to the first public callable method on `Solution`.

3. **Missing `typing` imports in starter/solution snippets**:
   - 8 of the 27 judged problems annotate parameters with `List[...]` without importing `typing.List`. `judge.py` pre-populates common `typing` and stdlib symbols (`List`, `Dict`, `Optional`, `Set`, `Tuple`, `Any`, `collections`, `math`, `heapq`, `bisect`, `itertools`, `functools`) in each submission's fresh namespace.

4. **Special `expectedStdout` values & types**:
   - `the-mysterious-array-painter-1786665601` contains 34 test cases with `expectedStdout: "Infinity"`. `judge.py` handles `"Infinity"` / `"-Infinity"` alongside boolean-like `"1"` / `"0"` / `"true"` / `"false"`, tuples-as-lists, and `1e-6` float tolerance.

5. **Leading slashes in manifest & index paths**:
   - `manifest.json` `files.*` and `index.json` `detailPath` start with `/data/...`, normalized via `normalizeRelativePath` before Retrofit requests.

6. **Other catalog quirks handled**:
   - `topics` can contain `"dataset"` (filtered out in UI and mapping).
   - `optimalTimeComplexity` / `optimalSpaceComplexity` can be `"Unknown"` (hidden).
   - `acceptanceRate` can be `null` (omitted when null).
   - `order` repeats across test cases (cases are keyed by list position).
   - Both roadmaps reuse the same 9 `moduleId`s (keyed by `(roadmapId, moduleId)`), and 6 modules contain only 1 problem.
   - Pattern Sprint `promptSummaryMd` names the answer pattern directly; Pattern Sprint fetches and displays the problem's `ProblemDetail.statementMd` instead and never shows `promptSummaryMd` before submission.

---

## Verification Notes

- **Unit Tests**: 19/19 passed (`FixtureParsingTest`, `CatalogSyncTest`, `FsrsSchedulerTest`, `DrillsLogicTest`, `BackupRoundTripTest`, `ExampleUnitTest`).
- **Instrumented Tests (`Medium_Phone_API_37.0` / Android 17)**: 8/8 passed (`ExampleInstrumentedTest`, `RoomDatabaseInstrumentedTest` including `@Fts4` search & migration integrity, `PythonJudgeInstrumentedTest` covering `AC`, `WA`, `CE`, `RE`, `TLE` kill/rebind recovery, and `os._exit` death recovery).
- **Release R8 Build**: `./gradlew :app:assembleRelease` succeeded (`minifyReleaseWithR8`, `optimizeReleaseResources`, `lintVitalRelease`), signed locally with debug keystore and verified end-to-end on `emulator-5554` executing `PythonRunnerService` (`:py_runner`) over AIDL on `array-partition`.
