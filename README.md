<div align="center">

# DexTactics

**Offline-first Android Pokémon tactical companion, battle simulator, and open-world TTRPG World Atlas.**

Built with **Kotlin**, **Jetpack Compose**, **Material 3** (Pro Light & Obsidian Dark), and **Room v7** — designed for competitive players, tabletop Game Masters, and theorycrafters who want instant speed with zero ongoing internet dependency.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Compose_BOM-2026.06.01-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3](https://img.shields.io/badge/Material_3-Light_%26_Obsidian_Dark-6750A4)](https://m3.material.io)
[![Room](https://img.shields.io/badge/Room_DB-v7_(15_Tables)-4CAF50)](https://developer.android.com/training/data-storage/room)
[![Min SDK](https://img.shields.io/badge/API-24%E2%80%9337-0284C7)](https://developer.android.com/tools/releases/platforms)
[![Tests](https://img.shields.io/badge/Unit_%26_Robolectric-11_Suites-10B981)](#testing)

</div>

---

## Table of Contents

- [Highlights](#highlights)
- [Screenshots](#screenshots)
- [Core Features](#core-features)
  - [Dex & Theme System](#dex--theme-system)
  - [Team Builder Pro](#team-builder-pro)
  - [Battle Arena Pro & Game Master Controls](#battle-arena-pro--game-master-controls)
  - [World Atlas Pro (Pokémon TTRPG)](#world-atlas-pro-pokémon-ttrpg)
  - [Tactical Tools & Extras](#tactical-tools--extras)
  - [Type Effectiveness Matrix](#type-effectiveness-matrix)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Database Schema & Migrations](#database-schema--migrations)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [README Improvement Roadmap](#readme-improvement-roadmap)
- [Attribution & Disclaimer](#attribution--disclaimer)

---

## Highlights

DexTactics organizes everything into **6 adaptive top-level tabs** (bottom `NavigationBar` on phones, side `NavigationRail` on tablets/foldables):

| Tab | Purpose |
| --- | --- |
| **Dex** | Cached Pokédex index, fast search/sort/filters, Pokémon Dossiers, and one-tap **Light / Obsidian Dark** theme toggle |
| **Teams** | Team Builder Pro with folders, tags, favorites, legality checks, Showdown import/export, QR sharing, and W/L tracking |
| **Battle** | Multi-format simulator (**1v1**, **2v2**, **2-vs-1**, **2-vs-2 Multi**), Offline AI, Skip, Undo, Rulesets, and **Game Master Controls** |
| **Atlas** | Procedural open-world Pokémon TTRPG World Atlas with coastlines, Fog of War, A* travel planning, Gym Leaders, and Town Dossiers |
| **Tools** | **7 tactical utilities**: `Calc`, `1vAll`, `Compare`, `Speed`, `Replays`, `Wiki`, and `Extras` |
| **Types** | Interactive 18×18 type matchup matrix and dual-type defensive coverage analyzer |

---

## Screenshots

<!--
Drop real device/emulator screenshots into `docs/screenshots/` and uncomment this table:

| Dex (Light) | World Atlas (Overview) | Battle Arena (Obsidian Dark) | Gym Leader Dossier |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/dex_light.png" width="210" alt="Pokédex Light Mode" /> | <img src="docs/screenshots/atlas_overview.png" width="210" alt="World Atlas Overview" /> | <img src="docs/screenshots/battle_dark.png" width="210" alt="Battle Arena Obsidian Dark" /> | <img src="docs/screenshots/gym_dossier.png" width="210" alt="Gym Leader Dossier" /> |
-->

> Add screenshots or a short screen-recorded GIF under `docs/screenshots/` and uncomment the table above to showcase Light Mode, Obsidian Dark Mode, the World Atlas, and Battle Arena directly on GitHub.

---

## Core Features

### Dex & Theme System
- **One-Time PokéAPI Sync & Offline Cache**: Fetches the Pokémon roster, detailed species stats, moves, abilities, and evolution chains once via Retrofit/Moshi and persists them locally in **Room v7**.
- **Pro Light & Obsidian Dark Dual Theme**: Reactive `LocalDexColors` theme palette with adaptive edge-to-edge system bars and a one-tap toggle directly from the Pokédex header.
- **Bundled Typography & Accessibility**: Local bundled fonts (`Space Grotesk`, `Inter`, and `JetBrains Mono`) plus persisted Large Text and Color-Blind-Friendly type badge options.
- **Fast Filtering & Dossiers**: Sort by `#ID`, `A-Z`, `Saved`, `BST`, `Speed`, `Atk`, `SpA`, or `HP`, with smooth list/detail animations and shiny artwork toggle.

### Team Builder Pro
- **Organization**: Group squads into folders, attach tags, mark favorites, duplicate, reorder members, and track local win/loss records.
- **Full Member Customization**: Level, gender, shiny flag, alternate form ID, Nature, Ability, Held Item, IVs, EVs (or **Champions** stat points), Tera Type, and 4 moves.
- **Legality & Team Analysis**: Coverage checks, weakness heatmaps, role balance, and autosave with undo history.
- **Portable Sharing**: **Pokémon Showdown** text import/export plus built-in **QR Code** matrix generation (`QrMatrixEncoder`).

### Battle Arena Pro & Game Master Controls
- **4 Battle Formats**: `1v1` Singles, `2v2` Doubles, `2-vs-1` Asymmetric (boss raids / TTRPG encounters), and `2-vs-2` Multi.
- **Rulesets & Gimmicks**: Switch between **Mainline** and **Champions-style** stat rulesets with toggles for Mega Evolution, Z-Moves, Dynamax, and Terastallization.
- **Turn Flow & Controls**: Explicit **Skip** turn action, seeded deterministic RNG (`BattleRngState`), full **Undo** snapshot stack, **Pass-and-Play** local multiplayer, and **Offline AI** (Easy / Normal / Hard).
- **Rich Mechanics Registry**: Dedicated pure-Kotlin move effects, abilities, held items, hazards, weather, terrain, multi-hit moves, ailments, flinch, confusion, drain/healing, and crit tiers.
- **Game Master Dialog**: Tabletop-ready live overrides mid-battle for HP, status, stat stages, weather/terrain, turn pacing, and encounter tweaking.

### World Atlas Pro (Pokémon TTRPG)
A fast, deterministic procedural world generator tailored for tabletop Pokémon campaigns — completely offline and persisted in Room:

- **Linked Multi-Region Worlds**: Configure world name, seed, region count, **4 size presets** (`Compact 36×24`, `Standard 52×36`, `Large 68×48`, `Huge 84×60`), **6 climate biases** (`Temperate`, `Tropical`, `Arid Desert`, `Alpine Frost`, `Volcanic`, `Islands`), and allowed Pokémon generations (Gen 1–9).
- **Authentic Pokémon Naming Engine**: **6 regional etymology styles** — `Pigment & Hue` (Kanto), `Botany & Wood` (Johto), `Nature Compound` (Hoenn/Sinnoh), `Weather & Sky` (Unova), `Aromatic Flora` (Kalos), and `Pastoral & Iberian` (Galar/Paldea) — with strict filtering against generic high-fantasy/AI-sounding names.
- **Distinct Cartography & 20 Biomes**:
  - **6 landmass silhouettes**: `Peninsula`, `Twin Islands`, `Crescent Bay`, `Highland Spine`, `Atoll Ring`, and `Inland Sea`.
  - **20 biomes** including `Inland Lake`, `Victory Road`, `Harbor Pier`, `Alpine Glacier`, `Volcanic Caldera`, `Tropical Jungle`, `Swamp & Marsh`, `Ancient Ruins`, `Red Badlands`, and `Urban District`.
  - Smooth corner-rounded coastlines, **3-band ocean bathymetry** contours, shoreline drop shadows, coastal foam, numbered land/sea **Route plaques**, and cached transparent **miniature island previews** on the World Overview.
- **Fog of War & GM Mode**: Live exploration mist for players with `% explored` region badges, paired with a GM Reveal/Hide brush and secret-by-default pins (`Legendary Shrine`, `Roaming Sighting`, `GM Note`).
- **Party Token & A\* Travel Planner**: Pulsing party marker, weighted A* pathfinding calculating travel days, move cost, and danger rating, **Step / +1** wild ecology encounter rolls across all generations, **Walk All**, and instant jump-to-tile **Location Directory**.
- **Town & Gym Leader Dossiers**: Deterministic Gym Leaders (badges, quotes, specialty types, signature teams), Pokémon League Champions, and Town Services (Poké Center, Mart, Harbor Ferry, etc.) with **one-tap Challenge Leader in Battle Arena**.
- **12 Pin Categories & Portable JSON**: `City`, `Town`, `Gym`, `Pokémon League`, `Ferry Port`, `Dungeon`, `Legendary Shrine`, `Roaming Sighting`, `Camp / Rest`, `Quest Hook`, `Boss / Hazard`, and `GM Note` — export/import full worlds via the backward-compatible `dextactics-atlas-v1` JSON codec.

### Tactical Tools & Extras
Accessible under the **Tools** tab (`Calc`, `1vAll`, `Compare`, `Speed`, `Replays`, `Wiki`, `Extras`):
- **Calc**: 16-roll damage calculator with direct load-from-battle state.
- **1vAll (Meta Gauntlet)**: Simulate a build against preset competitive threats.
- **Compare**: Side-by-side stat and typing comparison.
- **Speed Tracker**: Speed tiers across natures, boosts, Choice Scarf, and Tailwind.
- **Replays**: Deterministic battle replay viewer with JSON export/import.
- **Wiki**: Offline encyclopedia for cached moves, abilities, and held items.
- **Extras**: Curated **Battle Puzzles**, **Draft Mode**, **Local Stats** dashboard, **Full App Backup/Restore** (`BackupCodec`), and accessibility preferences.

### Type Effectiveness Matrix
- Interactive 18×18 offense/defense grid with instant dual-type multiplier computation and optional color-blind-friendly indicators.

---

## Architecture

DexTactics follows **MVVM + Clean Domain Separation**. All game math, battle simulation, naming, ecology, pathfinding, and codecs live in pure Kotlin under `domain/` so they execute instantaneously and run in fast local JVM unit tests without an emulator.

```mermaid
flowchart TB
    subgraph UI["UI Layer (Jetpack Compose + Material 3)"]
        Screens["6 Adaptive Screens & Dialogs<br/>(Dex, Teams, Battle, Atlas, Tools, Types)"]
        MapRender["RegionBitmapRenderer<br/>(Coastlines, Bathymetry, Fog & LRU Previews)"]
        Theme["DexTacticsTheme<br/>(Pro Light & Obsidian Dark)"]
    end

    subgraph State["Presentation State"]
        VM["DexTacticsViewModel<br/>(StateFlow + lifecycle-aware collection)"]
    end

    subgraph Domain["Pure Kotlin Domain Layer (27 files)"]
        Battle["BattleEngine · BattleAi · MultiModels<br/>Ruleset · RngState · Puzzles · GameMaster"]
        Atlas["WorldAtlasGenerator · WorldNamingEngine<br/>PokemonEcologyEngine · WorldTravelPlanner<br/>LocationLoreEngine · WorldAtlasCodec"]
        Codecs["ShowdownCodec · ReplayCodec<br/>BackupCodec · QrMatrixEncoder · TeamAnalyzer"]
    end

    subgraph Data["Data Layer"]
        Repo["DexRepository"]
        Room["Room v7 Database<br/>(15 Entities · 4 Migrations)"]
        Api["PokeApiService<br/>(Retrofit + Moshi + OkHttp)"]
    end

    Screens --> VM
    Screens --> MapRender
    Theme --> Screens
    VM --> Domain
    VM --> Repo
    Repo --> Room
    Repo --> Api
```

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, adaptive NavBar/NavRail, theme sync
├── data/
│   ├── DexRepository.kt             # Single source of truth coordinating Room & PokéAPI
│   ├── local/
│   │   ├── DexDatabase.kt           # Room v7 DB + MIGRATION_3_4 .. MIGRATION_6_7
│   │   ├── DexDao.kt                # Queries, caches, teams, replays, atlas & fog updates
│   │   └── DexEntities.kt           # 15 @Entity tables
│   └── remote/
│       └── PokeApiService.kt        # Retrofit endpoints for PokéAPI v2
├── domain/                          # 27 pure Kotlin engine, ecology & codec files
│   ├── BattleEngine.kt              # Turn engine, damage, effects, Undo stack
│   ├── BattleAi.kt                  # Offline AI (Easy / Normal / Hard)
│   ├── BattleEffectsRegistry.kt     # Items, abilities & move hook registry
│   ├── BattleMultiModels.kt         # 2v1 & 2v2 Multi battle structures
│   ├── BattlePuzzles.kt             # Tactical puzzle scenarios
│   ├── BattleRngState.kt            # Seeded deterministic RNG
│   ├── BattleRuleset.kt             # Mainline & Champions rulesets
│   ├── GameMasterState.kt           # Live tabletop battle overrides
│   ├── HeldItemCatalog.kt           # Held item definitions
│   ├── MoveEffectsCatalog.kt        # Move effect definitions
│   ├── MainlineMechanics.kt         # Core mainline formulas
│   ├── CompetitivePresets.kt        # Preset competitive builds
│   ├── MetaGauntlet.kt              # 1vAll matchup runner
│   ├── TeamAnalyzer.kt              # Coverage & legality analyzer
│   ├── LocalStatsCalculator.kt      # Local win/usage analytics
│   ├── WorldMapModels.kt            # 20 biomes, silhouettes, pins, FogMask, RLE codec
│   ├── WorldNamingEngine.kt         # 6 authentic Pokémon naming cultures
│   ├── WorldAtlasGenerator.kt       # Silhouettes, lakes, piers, Victory Road, routes
│   ├── PokemonEcologyEngine.kt      # Biome-to-Pokémon habitat matching (Gens 1–9)
│   ├── WorldTravelPlanner.kt        # Weighted A* pathfinding & encounter rolls
│   ├── LocationLoreEngine.kt        # Gym Leaders, Champions, badges & Town Services
│   ├── WorldAtlasCodec.kt           # Portable dextactics-atlas-v1 JSON codec
│   ├── ShowdownCodec.kt             # Pokémon Showdown import/export
│   ├── ReplayCodec.kt               # Replay JSON codec
│   ├── BackupCodec.kt               # Full local backup/restore codec
│   ├── QrMatrixEncoder.kt           # Pure Kotlin QR code generator
│   └── PokemonModels.kt             # Shared UI/domain models
└── ui/
    ├── DexTacticsViewModel.kt       # Central StateFlow state holder
    ├── map/
    │   └── RegionBitmapRenderer.kt  # Terrain, 3-band ocean contours, previews & Fog bitmaps
    ├── components/
    │   ├── GameMasterDialog.kt      # Mid-battle GM override console
    │   ├── QrCodeDialog.kt          # Scannable team QR dialog
    │   ├── TacticalComponents.kt    # Shared cards, chips, badges & meters
    │   └── UnitSetupDialog.kt       # Battle combatant editor
    ├── screens/
    │   ├── PokedexScreen.kt         # Dex search, filters & Light/Dark toggle
    │   ├── PokemonDossierScreen.kt  # Species stats, moves, abilities & evolution
    │   ├── TeamsScreen.kt           # Team list & TeamDetailScreen
    │   ├── TeamMemberEditorScreen.kt# Individual Pokémon build editor
    │   ├── BattleScreen.kt          # 1v1 / 2v2 / 2v1 / Multi simulator UI
    │   ├── AtlasScreen.kt           # World Overview, map canvas, Fog, Travel & Pins
    │   ├── AtlasDialogs.kt          # World creation & naming style dialogs
    │   ├── AtlasLocationDialogs.kt  # Location Dossier & searchable Directory dialogs
    │   ├── ToolsScreen.kt           # Host for 7 tactical tool sub-tabs
    │   ├── DamageCalcSection.kt     # 16-roll damage calculator UI
    │   ├── MetaAndReplaysSection.kt # 1vAll Meta Gauntlet & Replay viewer UI
    │   ├── ExtrasSection.kt         # Puzzles, Draft, Stats, Backup & A11y UI
    │   └── TypesScreen.kt           # Interactive 18×18 type matrix
    └── theme/
        ├── Color.kt                 # LightDexColors & ObsidianDarkDexColors
        ├── Theme.kt                 # DexTacticsTheme & LocalDexColors
        └── Type.kt                  # Bundled Space Grotesk / Inter / JetBrains Mono
```

---

## Database Schema & Migrations

Room database (`dextactics.db`) is at **version 7** with **15 entities** and **4 explicit non-destructive migrations** — existing Pokédex caches, teams, replays, and saved worlds are preserved across every upgrade.

| Group | Entities |
| --- | --- |
| **Pokédex Cache (8)** | `PokemonIndexEntity`, `PokemonDetailEntity`, `PokemonUserMetaEntity`, `EvolutionChainEntity`, `MoveCacheEntity`, `MoveIndexEntity`, `AbilityIndexEntity`, `AbilityCacheEntity` |
| **Teams & Battles (4)** | `TeamEntity`, `TeamMemberEntity`, `BattleReplayEntity`, `BattleLogEntity` |
| **World Atlas (3)** | `TtrpgWorldEntity`, `TtrpgRegionEntity`, `TtrpgPinEntity` |

| Migration | Summary |
| --- | --- |
| `MIGRATION_3_4` | Enriched move metadata (ailments, multi-hit, flinch, drain/healing, crit rate, stat changes), team folders/tags/favorites/W-L, member gender/shiny/form/Champions stat points, and deterministic replay snapshots |
| `MIGRATION_4_5` | Added `ttrpg_worlds`, `ttrpg_regions`, and `ttrpg_pins` tables with foreign-key cascades and indexes |
| `MIGRATION_5_6` | Added `namingCultureName`, `silhouetteName`, and `routeLabelsSerialized` columns to `ttrpg_regions` |
| `MIGRATION_6_7` | Added `fogEncoded`, `partyX`, and `partyY` to `ttrpg_regions`, plus `dossierJson` to `ttrpg_pins` |

---

## Tech Stack

| Category | Library / Version |
| --- | --- |
| **Language & Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Java `11` |
| **Android SDK** | `minSdk 24`, `compileSdk 37`, `targetSdk 37` |
| **UI** | Jetpack Compose BOM `2026.06.01`, Material 3, Material Icons Extended, Activity Compose `1.10.1` |
| **Architecture** | Lifecycle / ViewModel Compose `2.8.7`, Kotlin Coroutines `1.10.2` |
| **Persistence** | Room `2.7.0` (`runtime`, `ktx`, `compiler`) |
| **Networking & Media** | Retrofit `2.12.0`, Moshi `1.15.2`, OkHttp `4.10.0`, Coil Compose `2.7.0` |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Compose UI Test |
| **Typography** | Bundled `space_grotesk.ttf`, `inter.ttf`, `jetbrains_mono.ttf` |

---

## Getting Started

1. **Clone the repository**
   ```bash
   git clone <your-repo-url>
   cd DexTactics
   ```
2. **Open in Android Studio** (supports AGP `9.1.1` / JDK `17+` Gradle runner with Java `11` target compatibility) or build from the command line.
3. **No API key required** for core features — PokéAPI v2 is public and requires no authentication. *(If building via GitHub Actions or configuring optional environment placeholders, copy `.env.example` to `.env`.)*
4. **Build the debug APK**
   ```bash
   ./gradlew assembleDebug
   ```
5. **First-launch sync**: Open the **Dex** tab with an internet connection once to cache the Pokémon roster and enable instant offline search, team building, battles, and biome-matched World Atlas encounters.

> **CI Note**: `.github/workflows/build.yml` automatically builds the debug APK on every push and manual dispatch and uploads it as a downloadable workflow artifact.

---

## Testing

All **11 test suites** run locally on the JVM (unit tests + Robolectric) — no emulator or physical device required:

```bash
./gradlew :app:testDebugUnitTest
```

| Test Suite | Coverage |
| --- | --- |
| `ExampleUnitTest` | Baseline unit sanity checks |
| `ExampleRobolectricTest` | Robolectric runtime smoke test |
| `MainlineMechanicsTest` | Core mainline stat, type, and damage calculations |
| `Phase1EngineTest` | Battle engine fundamentals, effects, and turn resolution |
| `Phase2SkipTest` | Turn-skip mechanics and edge cases |
| `Phase3MultiBattleTest` | 2-vs-1 asymmetric and 2-vs-2 multi-battle logic |
| `Phase4TeamBuilderTest` | Team Builder Pro, legality, analysis, and codecs |
| `Phase5ArenaAndGmTest` | Arena rulesets, Undo/RNG, AI, and Game Master overrides |
| `Phase6ExtrasTest` | Battle Puzzles, Draft, Meta Gauntlet, Backup, and QR encoding |
| `RoomMigrationTest` | Non-destructive Room migrations (`v3→v7`, `v4→v7`, `v5→v7`, `v6→v7`) |
| `WorldAtlasEngineTest` | Naming rules, silhouettes, route labels, Fog of War, A* planner, dossiers, and JSON codec |

---

## README Improvement Roadmap

Ideas to take this repository documentation even further as the project grows:

1. **Add Real Visuals & a Short GIF**: Capture 4–6 screenshots (Light Dex, Obsidian Dark Battle Arena, World Atlas Overview, Fog of War + A* route, Gym Leader Dossier) and a 10-second pan/zoom GIF in `docs/screenshots/`, then uncomment the preview table above.
2. **Run Unit Tests in CI + Add Build Badge**: Extend `.github/workflows/build.yml` to run `./gradlew :app:testDebugUnitTest` alongside `assembleDebug`, and add a live GitHub Actions workflow status badge at the top of this README.
3. **Add a `LICENSE` File & Contribution Guide**: Include a `LICENSE` (e.g., MIT or Apache 2.0) and a concise `CONTRIBUTING.md` covering coding conventions, Room migration rules, and pull-request checks.
4. **Publish Tagged APK Releases**: Add a release workflow to attach signed/debug APKs to GitHub Releases and add a Downloads/Release badge.
5. **Split Deep Dives into `docs/`**: Move detailed TTRPG Game Master guides, battle formula references, and `dextactics-atlas-v1` JSON schema docs into `docs/` so the main README stays scannable.

---

## Attribution & Disclaimer

- Pokémon data and artwork are fetched from **[PokéAPI](https://pokeapi.co/)**, an open, free-to-use Pokémon data API.
- **Unofficial Fan Project**: DexTactics is an unofficial, non-commercial fan companion app. Pokémon, Pokémon character names, and related trademarks are the property of Nintendo, Game Freak, and The Pokémon Company. This project is not affiliated with, endorsed by, or sponsored by any of them.
