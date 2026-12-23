<div align="center">

# DexTactics

**Offline-first Android Pokémon tactical companion, battle simulator, and procedural TTRPG World Atlas.**

Built with **Kotlin**, **Jetpack Compose**, **Material 3** (Day & Obsidian Dark), **OpenGL ES**, and **Room v11** — strictly offline with zero accounts or logins required.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose BOM](https://img.shields.io/badge/Compose_BOM-2026.06.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Room](https://img.shields.io/badge/Room_DB-v11_(20_Tables)-4CAF50)](https://developer.android.com/training/data-storage/room)
[![SDK](https://img.shields.io/badge/API-23%E2%80%9337-0284C7)](https://developer.android.com/tools/releases/platforms)
[![Tests](https://img.shields.io/badge/Unit_%26_Robolectric-22_Suites-10B981)](#testing)

</div>

---

## Table of Contents

- [Overview](#overview)
- [Core Features](#core-features)
  - [Pokédex, Dossiers & Dex Locator](#pokédex-dossiers--dex-locator)
  - [Team Builder Pro](#team-builder-pro)
  - [Battle Arena & Pixel FX](#battle-arena--pixel-fx)
  - [Planetary World Atlas (TTRPG)](#planetary-world-atlas-ttrpg)
  - [Tools & Campaign Suite](#tools--campaign-suite)
  - [Type Effectiveness Matrix](#type-effectiveness-matrix)
- [Visual Direction & Performance](#visual-direction--performance)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Database Schema & Migrations](#database-schema--migrations)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Attribution & Disclaimer](#attribution--disclaimer)

---

## Overview

DexTactics organizes gameplay, research, and tabletop campaign management across **6 adaptive top-level tabs** (bottom `NavigationBar` on phones, side `NavigationRail` on tablets and foldables):

| Tab | Purpose |
| --- | --- |
| **Dex** | Cached Pokédex index, dual-type/stat filters, Pokémon Dossiers, **Dex Locator**, and Day/Night theme toggle |
| **Teams** | Team Builder with folders, tags, favorites, legality checks, Showdown import/export, QR sharing, and W/L tracking |
| **Battle** | **1v1**, **2v2**, **2-vs-1**, and **2-vs-2 Multi** simulator with pixel battle turf, move FX, hit-stop, AI, Undo, and Game Master controls |
| **Atlas** | 3D OpenGL ES pixel planet globe with every landmass as a playable region, seasonal migration arcs, endemic pins, chunked maps, Fog of War, dungeons, quests, and encounter tables |
| **Tools** | Tactical utilities and offline Campaign Suite: `Calc`, `1vAll`, `Compare`, `Speed`, `Replays`, `Wiki`, `Catch`, **PC Box**, **Trainer Card & Badge Case**, **Living Dex**, **Expedition Log**, and Extras |
| **Types** | Interactive 18×18 type matchup matrix and dual-type defensive coverage analyzer |

---

## Core Features

### Pokédex, Dossiers & Dex Locator
- **One-Time PokéAPI Sync & Local Cache**: Fetches the Pokémon roster, species stats, moves, abilities, and evolution chains once via Retrofit/Moshi and persists them locally in **Room v11**.
- **Search & Multi-Filter Grid**: Full-text search (Room **FTS4**), generation filters, dual-type filters, BST/Speed thresholds, sort modes (`#ID`, `A-Z`, `Saved`, `BST`, `Speed`, `Atk`, `SpA`, `HP`), and shiny sprite toggle.
- **Dex Locator** (`DexLocatorSheet`): Reverse habitat lookup straight from a Pokémon's Dossier or the Campaign Hub showing every matching region, biome, encounter method (`GRASS`, `SURF`, `OLD`, `GOOD`, `SUPER`), time window (`MORN` / `DAY` / `NIGHT`), exact `%` slot odds, level band, and `ENDEMIC` / `MIGR` tags — with **one-tap jump** to the matching Atlas region.
- **DS Pixel UI & Bundled Fonts**: Crisp Gen 4–5 pixel art framing using local `.ttf` fonts (`Silkscreen`, `IBM Plex Sans`, `IBM Plex Mono`, `Rubik`).

### Team Builder Pro
- **Squad Management**: Folders, tags, favorites, duplication, reordering, role balance, coverage heatmaps, legality checks, and local W/L tracking.
- **Full Build Editor**: Level, gender, shiny flag, alternate form ID, Nature, Ability, Held Item, IVs, EVs (or **Champions** stat points), Tera Type, and 4 moves.
- **Import / Export / Share**: **Pokémon Showdown** text codec and pure-Kotlin **QR Code** matrix generator (`QrMatrixEncoder`).

### Battle Arena & Pixel FX
- **4 Formats**: `1v1` Singles, `2v2` Doubles, `2-vs-1` Asymmetric (boss raids / tabletop encounters), and `2-vs-2` Multi.
- **Rulesets & Gimmicks**: **Mainline** and **Champions** rulesets with toggles for Mega Evolution, Z-Moves, Dynamax, and Terastallization.
- **Animated Pixel Battle Turf & FX** (`BattleFxEngine` + `BattleStagePixelFx`): Elliptical DS-style turf platforms matched to active terrain and weather, move-type pixel FX bursts, 2–4 frame hit-stop freeze, white damage blink, micro screen-shake, and Gen 5-style HP-fraction-scaled drain pacing. Automatically respects Reduced Motion and `MAX` animation speed.
- **Controls & AI**: Seeded deterministic RNG (`BattleRngState`), Skip turn, full Undo snapshot stack, Pass-and-Play local multiplayer, **Offline AI** (Easy / Normal / Hard), and live **Game Master** overrides.

### Planetary World Atlas (TTRPG)
A deterministic procedural planet and multi-region TTRPG campaign atlas running completely offline:

- **GPU 3D Pixel Planet Globe** (`PlanetGlEngine` + `HdPlanetTextureBaker`): OpenGL ES globe with split-pass baking (albedo, Sobel terrain normals, seamless FBM clouds, ocean mask, night harbor lights), selectable pixel grid scale (`2× Fine`, `3× DS`, `4× Retro`), day/night terminator, axial rings, orbiting moon, and software sphere fallback when EGL is unavailable.
- **Every Landmass Is a Playable Region**: Procedural continents and islands become navigable regions; tiny islets are automatically grouped into named archipelagos (`PlanetaryWorldEngine` + `PlanetAtlasEngine`).
- **Live Migration Arcs & Endemic Pins**: Stepped pixel-dash great-circle seasonal migration arcs and square endemic species pins rendered directly on the globe, with a dedicated `Migr.` toggle, active migration chips, and an inspection dialog linking straight to the destination region or species Dossier.
- **Deep Wild Encounter Tables** (`EncounterTableEngine` + `HabitatZoneEngine`): Biome-, method-, time-of-day-, weather-, and season-aware tables with strict rarity tiers, starter route protection, evolution progression, regional endemic exclusives, ecological density overlays, and odds breakdowns.
- **Multi-Layer Chunked Region Maps** (`ChunkedAtlasRenderer` + `DsPixelChunkRasterizer`): 20 biomes, smooth coastlines, Fog of War with `% explored`, weighted A* travel planning (`WorldTravelPlanner`), procedural multi-room dungeons (`DungeonExplorerDialog`), regional quest boards (`QuestBoardDialog`), Town/Gym Leader dossiers with one-tap Arena challenge, **6 authentic naming cultures**, and portable `dextactics-atlas-v1` JSON export/import.

### Tools & Campaign Suite
- **Tactical Calculators**: 16-roll Damage Calculator (`Calc`), Meta Gauntlet (`1vAll`), side-by-side `Compare`, `Speed` tracker, deterministic `Replays` with JSON codec, offline `Wiki` (with mechanics coverage audit), and **Capture Calculator** (`CaptureCalcSection`).
- **Offline Campaign Hub** (`CampaignHubSection` + `TrainerLivingDexSection`):
  - **PC Box**: Local creature storage with box organization, nicknames, shiny flags, Poké Ball type, caught location, loyalty, and notes.
  - **DS Trainer Card**: Flip-style card with Trainer ID code, title, motto, battle W/L, total KOs, migrations seen, and progress stats.
  - **Interactive Badge Case**: Velvet-grid badge slots with tap/drag scrubbing polish tiers (`Dull` → `Clean` → `Gleam` → `Mirror`), pixel glint rendering, and an optional muted procedural chime toggle (`BadgeChimeAudio`).
  - **Living Dex Tracker**: 6-column PC-box-style nearest-neighbor grid tracking `UNSEEN` / `SEEN` / `CAUGHT` / `SHINY_CAUGHT` with generation completion bars, filters, bulk marking, and automatic sync from local PC Box entries.
  - **Expedition Log**: Season/day-stamped campaign journal entries linked to regions and tiles.
- **Extras**: Battle Puzzles, Draft Mode, Local Stats, full offline backup/restore (`BackupCodec`), and accessibility/performance toggles.

### Type Effectiveness Matrix
- Interactive 18×18 offense/defense chart with instant dual-type multipliers and color-blind-friendly type badges.

---

## Visual Direction & Performance

- **DS Gen 4–5 Pixel Art**: Flat double-beveled pixel windows, terse game copy, `Silkscreen` pixel display headers, and nearest-neighbor sprite scaling across the globe, regional maps, battle stage, Badge Case, and Living Dex.
- **Split Globe Baking & GPU Buffer Reuse**: Decoupled single-slot caches skip Sobel normal and FBM cloud regeneration when only layer mode, theme, or season changes. `PlanetGlEngine` reuses direct native `ByteBuffer` upload pools and takes the `glTexSubImage2D` fast path when dimensions match.
- **Shared Sprite Cache & Preloading** (`SpriteRequestFactory`): Size-bucketed (`ICON` / `CARD` / `STAGE`) Coil requests with normalized cache keys and RAM-aware ahead-of-scroll prefetching across the Living Dex and Battle rosters. Both texture and prefetch caches trim on `onTrimMemory` / `onLowMemory`.
- **Database & UI Optimizations**: Composite Room v11 indexes, off-main-thread precomputed `DexLocatorIndex` and `LivingDexSummary` snapshots, explicit stable `key =` parameters across `LazyRow`/`LazyColumn`/`LazyVerticalGrid`, and modularized screens to limit recomposition scope.
- **Startup & Release Builds**: Includes a Compose **Baseline Profile** (`app/src/main/baseline-prof.txt`) covering startup, Dex, Battle FX, Atlas baking, GPU rendering, and Room hot paths, plus **R8 release minification and resource shrinking** (`isMinifyEnabled = true`, `isShrinkResources = true`) with audited rules in `app/proguard-rules.pro`.
- **Diagnostics HUD**: Built-in on-device performance HUD inside the Atlas screen for inspecting renderer info, texture dimensions, pixel grid scale, and live stress-spin benchmarks.

---

## Architecture

DexTactics uses **MVVM + pure-Kotlin domain separation**. All simulation, ecology, pathfinding, locator indexing, battle FX specs, codecs, and procedural generation live under `domain/` with zero Android imports where possible, enabling fast local JVM testing without an emulator.

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose + Material 3)"]
        Screens["6 Adaptive Screens & Dialogs<br/>(Dex, Teams, Battle, Atlas, Tools, Types)"]
        AtlasGpu["OpenGL ES Pixel Globe & Chunked Map<br/>(PlanetGlEngine · ChunkedAtlasRenderer)"]
        Fx["Pixel Battle FX · Badge Chime · Sprite Factory"]
        Theme["DexTacticsTheme (Day & Obsidian Dark)"]
    end

    subgraph State["Presentation State"]
        VM["DexTacticsViewModel<br/>(StateFlow + lifecycle-aware collection)"]
    end

    subgraph Domain["Pure Kotlin Domain Layer (49 files)"]
        Battle["BattleEngine · BattleAi · BattleFxEngine<br/>Rulesets · RNG · Puzzles · GameMaster"]
        World["PlanetAtlasEngine · PlanetaryWorldEngine<br/>HdPlanetTextureBaker · EncounterTableEngine<br/>DexLocatorEngine · LivingDexAggregator"]
        Sim["WorldTravelPlanner · DungeonGenerator<br/>RegionalQuestEngine · LocationLoreEngine"]
        Codecs["WorldAtlasCodec · ShowdownCodec<br/>ReplayCodec · BackupCodec · QrMatrixEncoder"]
    end

    subgraph Data["Offline Data Layer"]
        Repo["DexRepository"]
        Room["Room v11 Database<br/>(20 Entities incl. FTS4 · 8 Migrations)"]
        Api["PokeApiService<br/>(One-time Retrofit + Moshi cache sync)"]
    end

    Screens --> VM
    Screens --> AtlasGpu
    Screens --> Fx
    Theme --> Screens
    VM --> Domain
    VM --> Repo
    Repo --> Room
    Repo --> Api
```

---

## Project Structure

```text
app/src/main/
├── baseline-prof.txt                 # Compose/ART Baseline Profile for hot paths
└── java/com/example/
    ├── DexTacticsApplication.kt      # App startup & memory-trim cache cleanup
    ├── MainActivity.kt               # Edge-to-edge host, adaptive NavBar/NavRail
    ├── data/
    │   ├── DexRepository.kt          # Offline-first Room & PokéAPI repository
    │   ├── local/
    │   │   ├── DexDatabase.kt        # Room v11 DB + MIGRATION_3_4 .. MIGRATION_10_11
    │   │   ├── DexDao.kt             # Queries, FTS4, badges, batch user meta & indexes
    │   │   └── DexEntities.kt        # 20 @Entity tables
    │   └── remote/
    │       └── PokeApiService.kt     # PokéAPI v2 Retrofit service
    ├── domain/                       # 49 pure-Kotlin engine, ecology & codec files
    │   ├── BattleFxEngine.kt         # Turf themes, pixel FX, hit-stop & HP drain timing
    │   ├── DexLocatorEngine.kt       # Reverse habitat index, migration arcs & LivingDexAggregator
    │   ├── EncounterTableEngine.kt   # Method, time, weather, rarity & endemic tables
    │   ├── HdPlanetTextureBaker.kt   # Split-pass PBR/pixel globe texture baker
    │   ├── PlanetAtlasEngine.kt      # Planet projection, regions & sea/airship lanes
    │   ├── PlanetaryWorldEngine.kt   # Every-landmass planetary world generator
    │   ├── DsPixelChunkRasterizer.kt # DS pixel chunk rasterization & palettes
    │   └── ...                       # Battle, AI, travel, dungeons, quests & codecs
    └── ui/
        ├── DexTacticsViewModel.kt    # Central StateFlow holder & background builders
        ├── map/                      # PlanetGlEngine, TextureView, ChunkedAtlasRenderer, PerfDetector
        ├── components/               # BattleStagePixelFx, BadgeChimeAudio, SpriteRequestFactory, GM, QR
        ├── screens/                  # 22 screens & sheets (DexLocator, TrainerLivingDex, CampaignHub, etc.)
        └── theme/                    # Day/Night colors & bundled fonts
```

---

## Database Schema & Migrations

Room database (`dextactics.db`) is at **version 11** with **20 entities** (including FTS4 virtual search) and **8 explicit non-destructive migrations**, using WAL mode and `PRAGMA temp_store = MEMORY`.

| Group | Entities |
| --- | --- |
| **Pokédex Cache (8)** | `PokemonIndexEntity`, `PokemonDetailEntity`, `PokemonUserMetaEntity`, `EvolutionChainEntity`, `MoveCacheEntity`, `MoveIndexEntity`, `AbilityIndexEntity`, `AbilityCacheEntity` |
| **Teams & Battles (4)** | `TeamEntity`, `TeamMemberEntity`, `BattleReplayEntity`, `BattleLogEntity` |
| **World Atlas (3)** | `TtrpgWorldEntity`, `TtrpgRegionEntity`, `TtrpgPinEntity` |
| **Campaign & Search (5)** | `PcBoxEntity`, `TrainerProfileEntity`, `BadgeCaseEntity`, `ExpeditionLogEntity`, `SearchIndexFtsEntity` |

| Migration | Summary |
| --- | --- |
| `MIGRATION_3_4` | Enriched move metadata, team folders/tags/W-L, member form/shiny/Champions stats, and deterministic replays |
| `MIGRATION_4_5` | Added `ttrpg_worlds`, `ttrpg_regions`, and `ttrpg_pins` with foreign-key cascades and indexes |
| `MIGRATION_5_6` | Added naming culture, silhouette, and route label columns to `ttrpg_regions` |
| `MIGRATION_6_7` | Added Fog of War, party coordinates, and pin `dossierJson` |
| `MIGRATION_7_8` | Added `pc_box_entries`, `trainer_profile`, and `expedition_log` tables |
| `MIGRATION_8_9` | Added planetary world metadata, archipelago/tier columns, `fogBitsetBlob`, and `dex_search_fts` (FTS4) |
| `MIGRATION_9_10` | Added composite query indexes on `pokemon_index`, `team_members`, `ttrpg_regions`, and `pc_box_entries` |
| `MIGRATION_10_11` | Added Living Dex tracking (`dexStatus`, `caughtAt`), extended `trainer_profile` card/stats/polish fields, added `badge_case_entries`, and added 5 composite performance indexes |

---

## Tech Stack

| Category | Library / Version |
| --- | --- |
| **Language & Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Java `11` |
| **Android SDK** | `minSdk 23`, `compileSdk 37`, `targetSdk 37` |
| **UI** | Jetpack Compose BOM `2026.06.01`, Material 3, Material Icons Extended, Activity Compose `1.10.1` |
| **Architecture** | Lifecycle / ViewModel Compose `2.8.7`, Kotlin Coroutines `1.10.2` |
| **Persistence** | Room `2.7.0` (`runtime`, `ktx`, `compiler`, FTS4) |
| **Networking & Media** | Retrofit `2.12.0`, Moshi `1.15.2`, OkHttp `4.10.0`, Coil Compose `2.7.0` |
| **Release & Optimization** | R8 (`isMinifyEnabled` + `isShrinkResources`), Compose Baseline Profile (`baseline-prof.txt`) |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Compose UI Test |
| **Bundled Fonts** | `silkscreen.ttf`, `ibm_plex_sans.ttf`, `ibm_plex_mono.ttf`, `rubik.ttf` |

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd DexTactics
   ```
2. **Open in Android Studio** (AGP `9.1.1`, JDK `17+` Gradle runner with Java `11` target) or build from the command line.
3. **No API keys or accounts required**: PokéAPI v2 is public for the optional one-time cache sync; all teams, PC Box entries, Trainer Card stats, Badges, Living Dex progress, battles, and worlds live strictly offline on-device.
4. **Build the APK**
   ```bash
   ./gradlew assembleDebug
   ```
5. **First-launch sync**: Open the **Dex** tab online once to cache species data and sprites for instant offline lookup across the Pokédex, Team Builder, Battle Arena, and World Atlas.

---

## Testing

All **22 test suites** run locally on the JVM (unit tests + Robolectric) with no emulator required:

```bash
./gradlew :app:testDebugUnitTest
```

| Area | Suites |
| --- | --- |
| **Core & Expansion** | `DsExpansionAndPerfTest`, `RoomMigrationTest`, `MainlineMechanicsTest`, `ExampleUnitTest`, `ExampleRobolectricTest` |
| **Battle Engine** | `Phase1EngineTest`, `Phase2SkipTest`, `Phase3MultiBattleTest`, `Phase4TeamBuilderTest`, `Phase5ArenaAndGmTest`, `Phase6ExtrasTest` |
| **World Atlas & Planet** | `WorldAtlasEngineTest`, `PlanetAtlasAndUniversalPerfTest`, `PlanetaryAndEcologyInvariantTest`, `EncounterTableAndLandmassTest`, `HdPlanetEngineTest`, `AtlasEcologyAndStreamingTest`, `AtlasPolishAndPhasesTest`, `AtlasSimulationAndPerfTest`, `AtlasV3AndPerfTest`, `DsPixelAtlasAndUltraPerfTest`, `HardwareAndGmSuiteTest` |

---

## Documentation

- **[World Atlas & GM Guide](docs/WORLD_ATLAS_GM_GUIDE.md)** — Procedural regions, Fog of War, ecological placement, and `dextactics-atlas-v1` JSON schema.
- **[Battle Mechanics Reference](docs/BATTLE_MECHANICS.md)** — Formats, deterministic turn resolution, outcome/badge tracking, and pixel FX.
- **[Contributing Guide](CONTRIBUTING.md)** — Offline-first conventions, Room migrations, and local test commands.
- **[License](LICENSE)** — MIT License.

---

## Attribution & Disclaimer

- Pokémon data and artwork are fetched from **[PokéAPI](https://pokeapi.co/)**, an open, free-to-use Pokémon data API.
- **Unofficial Fan Project**: DexTactics is an unofficial, non-commercial fan companion app. Pokémon, Pokémon character names, and related trademarks are the property of Nintendo, Game Freak, and The Pokémon Company. This project is not affiliated with, endorsed by, or sponsored by any of them.
