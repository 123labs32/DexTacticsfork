# DexTactics

**DexTactics** is an offline-first tactical Pokémon companion and two-sided battle simulator for Android, built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. Designed for competitive players, VGC/OU theorycrafters, and tabletop RPG sessions, it combines a complete 1,025-species Pokédex with exact mainline stat/damage math, a playable 1v1 Singles and 2v2 Doubles Battle Arena, a 16-roll damage calculator, a 1vAll meta gauntlet, team building, replay playback, and searchable ability/move encyclopedias—all stored **100% locally on-device** with no account or sign-in required.

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.06.01-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Design-Material%203%20Daylight-6750A4)
![Room](https://img.shields.io/badge/Storage-Room%20v3%20(SQLite)-003B57)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-brightgreen)
![Target SDK](https://img.shields.io/badge/Target%20SDK-37-blue)

---

## Table of Contents

- [Highlights](#highlights)
- [Features](#features)
  - [1. Pokédex & One-Time Full Offline Sync](#1-pokédex--one-time-full-offline-sync)
  - [2. Pokémon Dossier](#2-pokédex-dossier)
  - [3. Team Builder & Squad Management](#3-team-builder--squad-management)
  - [4. Two-Sided Battle Arena (1v1 Singles & 2v2 Doubles)](#4-two-sided-battle-arena-1v1-singles--2v2-doubles)
  - [5. Tactical Tools Suite](#5-tactical-tools-suite)
  - [6. Type Matchup Matrix](#6-type-matchup-matrix)
- [Battle Engine & Mainline Mechanics](#battle-engine--mainline-mechanics)
- [Performance & Offline-First Caching](#performance--offline-first-caching)
- [Architecture & Project Structure](#architecture--project-structure)
- [Room Database Schema (v3)](#room-database-schema-v3)
- [Tech Stack](#tech-stack)
- [Getting Started](#getting-started)
- [Testing](#testing)
- [Adaptive & Accessible UI](#adaptive--accessible-ui)
- [Data Source & Attribution](#data-source--attribution)

---

## Highlights

- **1,025-Species Pokédex with One-Time Offline Sync**: Automatically downloads all 1,025 Pokémon details (plus Move and Ability indexes) once on first launch in the background with resumable progress, pause/resume/retry controls, and zero re-downloading on subsequent launches.
- **Playable Two-Sided Battle Arena**: Control both Blue and Red teams directly like the mainline games in either **1v1 Singles** or **2v2 Doubles**, complete with live move damage previews, entry hazards, screens, Tailwind, Trick Room, weather/terrain animations, ability triggers, Terastallization, **Undo Turn** (up to 40 snapshots), and a **Battle Replay Library**.
- **Exact Mainline Gen 5–9 Math**: Implements the real level 1–100 stat formula (including Shedinja's fixed 1 HP), 16-roll damage distribution, OHKO/2HKO probability odds, Doubles `0.75×` spread scaling, entry hazard fractions, held items, Tera STAB boosts, and competitive abilities.
- **Zero Sign-In & Local Durability**: Every team, EV/IV spread, favorite, strategy note, cached species, evolution tree, and battle replay lives locally in Room (`dextactics.db`).
- **Clean Daylight Reference UI**: High-contrast daylight Material 3 palette inspired by modern reference databases (Bulbapedia, Serebii, PokémonDB, Pokémon Showdown), with JetBrains Mono numeric readouts and adaptive rail/bottom navigation.

---

## Features

### 1. Pokédex & One-Time Full Offline Sync
- **Full National Dex (1–1025)**: Large artwork gallery grid with shiny toggle, favorite hearts, personal note indicators, BST badges, and cached status badges.
- **Automatic One-Time Full Sync**:
  - On first app open, after loading the 1,025-species index, DexTactics launches a bounded concurrent background download (`Semaphore(8)`) fetching every Pokémon's stats, types, abilities, learnsets, genus, flavor text, evolution chain ID, and alternate forms—plus warming up the Move and Ability indexes.
  - Saves records in batched Room transactions (`batchSize = 16`) so scrolling and navigation stay fluid throughout the sync.
  - Shows a compact progress banner with live `completed / 1025` count, percentage, **Pause / Resume / Retry** actions, and dismiss control when paused or on partial error.
  - If interrupted, subsequent launches seamlessly resume **only the missing IDs**.
  - Once complete, a persistent `SharedPreferences` flag (`full_pokedex_sync_done_v1` in `dextactics_sync_prefs`) guarantees future launches skip re-downloading completely.
- **PokémonDB-Style Filtering & Sorting**:
  - Real-time debounced search by name or National Dex `#ID`.
  - Generation filter pills, **dual-type** intersection filtering, Favorites-only and Saved-only toggles.
  - Minimum stat range sliders for **BST**, **Speed**, **Attack**, and **Sp. Atk**.
  - Sort by `#ID`, `A–Z`, `Saved`, `BST`, `Speed`, `Atk`, `SpA`, or `HP`.
- **Recent History Strip**: Quick horizontal jump bar for the last 12 viewed Pokémon.

### 2. Pokédex Dossier
- **Hero Showcase & Global Shiny Toggle**: High-resolution official artwork with instant shiny sprite switching (`artworkUrlFor(id, shiny)`).
- **Alternate Forms & Regional Toggles**: Switch seamlessly between Base, Mega, Mega X/Y, Gigantamax, Alolan, Galarian, Hisuian, and Paldean varieties loaded from species metadata.
- **Interactive Evolution Tree**: Visual branching evolution chain with trigger labels (level, item, friendship, trade, time of day, known move) and tap-to-navigate nodes.
- **Live Stat Calculator (Lv 1–100)**: Adjust Level, Nature, IVs (0–31), EVs (0–252 per stat / 508 total), Held Item, and Tera Type with real-time stat bars.
- **Competitive EV Spread Presets**: Built-in curated Smogon/VGC spreads for iconic species (e.g., Charizard, Gengar, Tyranitar, Garchomp, Incineroar, Dragapult, Flutter Mane, Kingambit, Gholdengo) **plus** automatic legal role-based templates (Physical/Special Sweeper, Choice Scarf, Bulky/Trick Room 0 Spe IV) for all 1,025 Pokémon.
- **Serebii-Style Grouped Learnset**: Prioritizes the latest mainline version group (`Scarlet & Violet` → `Indigo Disk` → `Teal Mask` → `Sword & Shield` → earlier gens) and groups moves into **All**, **Level Up**, **TM**, **Egg**, and **Tutor** tabs with version badges and searchable filtering.
- **Personal Strategy Notes & Quick Shortcuts**: Save per-species notes locally, favorite/unfavorite, send straight to the **16-Roll Damage Calc**, add to any saved Team, or deploy directly to Blue/Red side in the Battle Arena.

### 3. Team Builder & Squad Management
- Create, rename, annotate, and delete up to 6-Pokémon squads persisted in Room.
- **Team Member Editor**: Customize nickname, level, nature, ability, held item, Tera type, IVs, EVs, moveset (4 slots), and current HP.
- One-tap **Heal Squad**, quick HP steppers for tabletop play, **Load Team to Battle Arena** (Blue or Red), and **Export Team to Speed Tracker**.

### 4. Two-Sided Battle Arena (1v1 Singles & 2v2 Doubles)
- **Format Lobby**: Toggle between **1v1 Singles** and **2v2 Doubles**, populate both sides from saved squads or the quick Pokédex picker, and assign Held Items & Tera Types per unit before starting.
- **Playable Stadium UI**:
  - Daylight battle arena backdrop with animated **Weather particle overlays** (Sun radial glow, Rain streaks, Sandstorm drift, Snowfall).
  - Visual hit-shake, attack-lunge offsets, Terastallization aura rings, status badges, and live ability activation banners.
  - Per-side **Hazard & Screen Chip Rows** showing `SR`, `SPK`, `TSPK`, `WEB`, `REF`, `LS`, `VEIL`, and `TW` turn counters.
- **Full Two-Sided Control Deck**:
  - Active slot tabs (`A1`, `B1` in Singles; `A1`, `A2`, `B1`, `B2` in Doubles) with ready checkmarks.
  - Target selector for single-target moves in Doubles plus automatic `¾× ALL` spread badges.
  - 2×2 move cards with PP counters, priority badges, and **live damage range + type effectiveness previews**.
  - Forced-switch bench selector when a unit faints.
  - **Tabletop Quick Field/Hazard/Status Drawer**: Override Weather, Terrain, Trick Room, entry hazards (`SR`, `SPK`, `TSPK`, `WEB`, `CLEAR`), and status conditions (`BRN`, `PAR`, `PSN`, `TOX`, `SLP`, `FRZ`) mid-battle.
- **Turn Undo & Replay Saving**:
  - Maintains an immutable snapshot stack (up to 40 turns) so you can instantly rewind any turn.
  - Save any battle log to the local **Replay Library** for step-by-step review later.

### 5. Tactical Tools Suite
Six scrollable tool tabs inside the **Tools** destination:

| Tab | Capability |
| --- | --- |
| **Calc** | Showdown-style **16-roll damage calculator** with bar chart visualization, exact **OHKO% / 2HKO%** probabilities, quick competitive move presets, stat stages (-6 to +6), Stealth Rock & Spikes chip integration, Reflect/Light Screen, Doubles `¾×` spread toggle, weather, terrain, burn, crit, held items, abilities, and Tera boosts. |
| **1vAll** | Offline **Meta Gauntlet** evaluating any attacker & move against **24 benchmark OU & VGC threats** (Flutter Mane, Incineroar, Rillaboom, Urshifu, Gholdengo, Kingambit, Great Tusk, Dragapult, Landorus, Chien-Pao, Chi-Yu, Raging Bolt, Iron Valiant, Dragonite, Gliscor, Corviknight, Toxapex, Amoonguss, Heatran, Ting-Lu, Pelipper, Tyranitar, Garchomp, Volcarona) with OHKO/2HKO summary counts, speed checks, OHKO-only filter, and one-tap **Open in Calc**. |
| **Compare** | Side-by-side stat-by-stat comparator for any two Pokémon with level steppers (`-10`/`+10`), dual progress bars, BST totals, and initiative speed winner banner. |
| **Speed** | Live **Speed Tier & Initiative Tracker** supporting individual adds, full squad imports, Choice Scarf (`1.5×`), Paralysis (`0.5×`), Tailwind (`2×`), stat stages (`-6` to `+6`), and **Trick Room** reversal. |
| **Replays** | Local **Battle Replay Library** with turn stepper (`Prev`/`Next`), slider scrubbing, auto-play playback, color-coded event log tones, and delete controls. |
| **Wiki** | Searchable **Ability & Move Encyclopedia** powered by locally cached PokéAPI indexes with on-demand detail inspection modals (BP, Acc, PP, category, generation, short & full effect text). |

### 6. Type Matchup Matrix
- Interactive offensive type selector showing super-effective (`2×`), resisted (`½×`), and immune (`0×`) targets across all 18 types.
- Dual-type defensive calculator returning combined multipliers (`4×`, `2×`, `1×`, `½×`, `¼×`, `0×`).

---

## Battle Engine & Mainline Mechanics

All combat rules live in pure, unit-tested Kotlin inside `domain/`:

- **Stat Calculation** (`MainlineMechanics.calculateStats`): Exact mainline Gen 3+ HP and non-HP formulas across levels 1–100 with Nature multipliers (`1.1×`/`0.9×`), IV clamping (0–31), EV clamping (0–252), and Shedinja (`#292`) hardcoded to `1 HP`.
- **18 Held Items** (`HeldItemCatalog.kt`): Choice Band, Choice Specs, Choice Scarf, Life Orb, Leftovers, Focus Sash, Assault Vest, Eviolite, Expert Belt, Muscle Band, Wise Glasses, Rocky Helmet, Black Sludge, Sitrus Berry, Weakness Policy, Light Ball (Pikachu `#25`), Heavy-Duty Boots, and Flame Orb.
- **Entry Hazards & Removal**:
  - **Stealth Rock**: Rock-type scaled fractions (`½×` → `1/16`, `1×` → `1/8`, `2×` → `1/4`, `4×` → `1/2` max HP).
  - **Spikes**: 1/2/3 layers (`1/8`, `1/6`, `1/4` max HP), skipped by Flying-types and `Levitate`.
  - **Toxic Spikes**: 1 layer Poison / 2 layers Toxic; absorbed by grounded Poison-types; Steel-types immune.
  - **Sticky Web**: `-1` Speed on grounded switch-ins.
  - **Heavy-Duty Boots & Magic Guard** negate hazard damage; **Rapid Spin** / **Mortal Spin** clear user hazards (+1 Spe for Rapid Spin); **Defog** clears hazards and screens.
- **Ability Triggers & Multipliers** (`BattleEffectsRegistry.kt`):
  - Switch-in: `Intimidate`, `Drought`, `Drizzle`, `Sand Stream`, `Snow Warning`, `Electric/Grassy/Psychic/Misty Surge`, `Regenerator` (1/3 HP on switch-out).
  - Immunities & Absorbs: `Levitate`, `Earth Eater`, `Flash Fire` (absorbs Fire and boosts defender's future Fire moves by `1.5×`), `Water Absorb`, `Storm Drain`, `Dry Skin`, `Volt Absorb`, `Lightning Rod`, `Motor Drive`, `Sap Sipper`, `Well-Baked Body`.
  - Damage & Utility: `Technician`, `Huge Power`, `Pure Power`, `Sheer Force`, `Tough Claws`, `Iron Fist`, `Guts`, `Multiscale`, `Sturdy`, `Magic Guard`, `Prankster` (+1 priority on status moves), and more.
- **Move Special Effects**:
  - **Recoil** (`Flare Blitz`, `Brave Bird`, `Double-Edge`, `Wood Hammer`, `Wave Crash`, `Volt Tackle`, `Head Smash`, `Wild Charge`, etc.) skipped by `Magic Guard`.
  - **Drain** (`Giga Drain`, `Drain Punch`, `Horn Leech`, `Leech Life`, `Bitter Blade`, `Draining Kiss`, `Oblivion Wing`, `Matcha Gotcha`, etc.).
  - **Protect Variants** (`Protect`, `Detect`, `Spiky Shield`, `King's Shield`, `Baneful Bunker`, `Burning Bulwark`, `Silk Trap`).
  - **Self Stat Drops** (`Close Combat`, `Draco Meteor`, `Overheat`, `Leaf Storm`, `Make It Rain`, `Superpower`, `V-create`, etc.).
  - **Doubles Spread Moves** (32+ registered spread moves like `Earthquake`, `Surf`, `Heat Wave`, `Rock Slide`, `Make It Rain`, `Astral Barrage`, `Expanding Force`, `Glacial Lance`, `Bleakwind Storm`, etc. applying `0.75×` when targeting 2+ foes).

---

## Performance & Offline-First Caching

- **Coil Image Caching (`DexTacticsApplication.kt`)**:
  - **25% RAM memory cache** with strong references enabled.
  - **100 MB disk cache** (`sprite_disk_cache`) with `respectCacheHeaders(false)` because PokéAPI official artwork URLs are immutable.
  - Hardware bitmaps + smooth 160ms crossfade.
- **OkHttp Network Cache (`PokeApiService.kt`)**:
  - **20 MB disk HTTP cache** with a 7-day `Cache-Control` caching policy.
  - Connection pooling and keep-alive used during the concurrent initial sync and batch arena move loading (`getMovesConcurrently`).
- **Debounced Background Filtering**:
  - All Pokédex search, dual-type, stat slider, favorite, and sort pipelines run through `debounce(80)` and `.flowOn(Dispatchers.Default)` so the UI thread stays locked at 60/120 fps over all 1,025 entries.
- **Precomputed Stats & Indexed Room Tables**:
  - `TeamMemberModel.calculatedStats`, `SpeedTrackerEntry.rawSpeed`, and `MetaThreat.statsAt50` are precomputed rather than recalculated during Compose recomposition.
  - SQLite indexes speed up lookups on `pokemon_index`, `move_index`, `ability_index`, `pokemon_user_meta`, and `battle_replays`.

---

## Architecture & Project Structure

DexTactics follows clean **MVVM** with unidirectional `StateFlow` updates and lifecycle-aware collection (`collectAsStateWithLifecycle`).

```text
app/src/main/java/com/example/
├── DexTacticsApplication.kt          # Coil ImageLoaderFactory (RAM + 100 MB disk cache)
├── MainActivity.kt                   # Edge-to-edge host, adaptive NavRail/BottomBar, state wiring
├── data/
│   ├── DexRepository.kt              # Offline-first repo, one-time sync, batched saves, CRUD
│   ├── local/
│   │   ├── DexDatabase.kt            # Room v3 database ("dextactics.db")
│   │   ├── DexDao.kt                 # Indexed queries, Flow observers, batch transactions
│   │   └── DexEntities.kt            # 12 Room entities
│   └── remote/
│       └── PokeApiService.kt         # Retrofit + Moshi + 20 MB cached OkHttp client
├── domain/
│   ├── BattleEffectsRegistry.kt      # Abilities, spread, recoil, drain, protect, hazard rules
│   ├── BattleEngine.kt               # 1v1 Singles & 2v2 Doubles turn resolver + AI-free dual control
│   ├── CompetitivePresets.kt         # Curated & auto-generated legal EV/IV spread presets
│   ├── HeldItemCatalog.kt            # 18 competitive HeldItem definitions & MajorStatus enum
│   ├── MainlineMechanics.kt          # Stat formula, type chart, 16-roll damage, OHKO/2HKO, hazards
│   ├── MetaGauntlet.kt               # 24 offline OU/VGC benchmark threats
│   └── PokemonModels.kt              # Pure domain models & shiny-aware artwork URL helper
└── ui/
    ├── DexTacticsViewModel.kt        # Central state holder, debounced filters, undo stack, sync job
    ├── components/
    │   └── TacticalComponents.kt     # Reusable M3 cards, stat bars, HP bars, type badges, artwork
    ├── screens/
    │   ├── BattleScreen.kt           # Setup lobby, animated stadium, dual action deck, quick picker
    │   ├── DamageCalcSection.kt      # 16-roll damage chart & OHKO/2HKO calculator
    │   ├── MetaAndReplaysSection.kt  # 1vAll Meta Gauntlet & step-through Replay Library
    │   ├── PokedexScreen.kt          # Gallery grid, one-time sync banner, advanced filters, recents
    │   ├── PokemonDossierScreen.kt   # Forms, evo tree, EV presets, notes, grouped learnset
    │   ├── TeamMemberEditorScreen.kt # Per-member IV/EV/nature/move/item/Tera editor
    │   ├── TeamsScreen.kt            # Squad list & squad detail view
    │   ├── ToolsScreen.kt            # 6-tab tools container (Calc/1vAll/Compare/Speed/Replays/Wiki)
    │   └── TypesScreen.kt            # Interactive 18-type offensive/defensive matrix
    └── theme/
        ├── Color.kt                  # Clean daylight reference color tokens
        ├── Theme.kt                  # Centralized Material 3 theme
        └── Type.kt                   # Typography with bundled JetBrains Mono readouts
```

---

## Room Database Schema (v3)

Database file: `dextactics.db` (`DexDatabase`, `version = 3`).

| Entity / Table | Purpose |
| --- | --- |
| `PokemonIndexEntity` | Master index for `#1–#1025`, cached flag, types CSV, BST, and base stats |
| `PokemonDetailEntity` | Full species record: stats, dimensions, abilities, normalized learnsets, version group, genus, flavor text, evolution chain ID, and alternate forms |
| `PokemonUserMetaEntity` | Per-species `isFavorite`, `personalNote`, and `lastViewedAt` timestamp |
| `EvolutionChainEntity` | Serialized branching evolution trees |
| `MoveIndexEntity` / `MoveCacheEntity` | Full searchable move index + cached BP, Accuracy, PP, priority, target, and effect text |
| `AbilityIndexEntity` / `AbilityCacheEntity` | Full searchable ability index + cached generation, short, and full effect text |
| `TeamEntity` / `TeamMemberEntity` | Saved squads (up to 6 units each) with IV/EV spreads, moves, held items, Tera types, and HP |
| `BattleReplayEntity` | Saved battle replays with format, participants, winner, turn count, and serialized event log |
| `BattleLogEntity` | Legacy battle log storage |

---

## Tech Stack

| Layer | Library / Version |
| --- | --- |
| **Language** | Kotlin `2.4.21` (Java 11 bytecode target) |
| **Build System** | Android Gradle Plugin `9.1.1`, KSP `2.3.14` |
| **UI** | Jetpack Compose (`BOM 2026.06.01`), Material 3, Material Icons Extended |
| **Architecture** | `androidx.lifecycle` `2.8.7` (`ViewModel`, `collectAsStateWithLifecycle`), Kotlin Coroutines `1.10.2` |
| **Persistence** | Room `2.7.0` (`room-runtime`, `room-ktx`, `room-compiler`) |
| **Networking** | Retrofit `2.12.0`, Moshi `1.15.2`, OkHttp `4.10.0` (20 MB disk cache) |
| **Images** | Coil Compose `2.7.0` (25% RAM + 100 MB disk cache) |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, `kotlinx-coroutines-test` `1.10.2`, Compose UI Test |

**Application ID**: `com.aistudio.dextactics.vqrxmk` (`namespace = "com.example"`).

---

## Getting Started

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.1.1` / Kotlin `2.4.21`)
- **JDK 11+** (or Android Studio bundled JBR)
- **Android SDK 37** (`minSdk = 24`, `targetSdk = 37`)
- Internet connection on **first launch** to run the one-time PokéAPI sync (offline afterwards)

### Build & Run
1. Clone the repository:
   ```bash
   git clone <your-repo-url>
   cd DexTactics
   ```
2. Open the project in Android Studio and let Gradle sync, **or** build from the command line:
   ```bash
   ./gradlew assembleDebug
   ```
3. Install onto an emulator or physical device (API 24+):
   ```bash
   ./gradlew installDebug
   ```
4. No API key or Firebase account is required to use the Pokédex, Team Builder, Battle Arena, Damage Calculator, Meta Gauntlet, Speed Tracker, Replay Library, or Wiki.

> **First Launch Note**: Upon opening the app for the first time, the Pokédex loads the 1,025-species index and automatically begins a one-time background download of all Pokémon data. You can keep using the app normally while it syncs, pause/resume at any time, or let it finish to unlock complete offline browsing.

---

## Testing

DexTactics uses fast **local JVM unit tests** and **Robolectric** (no emulator required):

```bash
./gradlew :app:testDebugUnitTest
```

`app/src/test/java/com/example/MainlineMechanicsTest.kt` covers:
- Mainline level 100 stat calculations (Garchomp benchmark) and Shedinja's fixed 1 HP rule
- Dual-type effectiveness multipliers (`4×`, `2×`, `1×`, `½×`, `¼×`, `0×`)
- Held items (Choice Band, Life Orb, Focus Sash survival) and Tera STAB boosts
- Effective speed modifiers (Choice Scarf, Paralysis, Tailwind stacking)
- Stealth Rock & Spikes fractions and Flying / Levitate / Heavy-Duty Boots immunities
- Doubles `0.75×` spread scaling, `Multiscale`, `Technician`, and residual hazard chip into OHKO%
- Switch-in hazards, `Intimidate`, `Protect` blocking, and full **2v2 Doubles** 4-slot resolution with `Sturdy`
- EV spread preset legality (`total <= 508`, per-stat `0..252`) across curated and auto-generated species

---

## Adaptive & Accessible UI

- **Edge-to-Edge**: Proper `enableEdgeToEdge()` daylight status/navigation bar styling and `WindowInsets.safeDrawing` padding.
- **Responsive Navigation**: Automatically switches between bottom `NavigationBar` on phones and side `NavigationRail` on expanded screens (`>= 720dp` width for foldables, tablets, and desktop windows).
- **Accessibility**: Descriptive `contentDescription` labels on interactive icons/images, minimum `48dp` touch targets on controls, and consistent `testTag` identifiers for automated UI testing.

---

## Data Source & Attribution

- Live Pokémon species, stats, learnsets, evolution chains, moves, abilities, and artwork sprites are sourced from [**PokéAPI**](https://pokeapi.co/).
- Competitive benchmark EV spreads and meta threats are curated for offline analysis.
- **Disclaimer**: DexTactics is an unofficial fan-made utility project and is not affiliated with, endorsed by, or sponsored by Nintendo, Game Freak, Creatures Inc., or The Pokémon Company. Pokémon and Pokémon character names are trademarks of Nintendo.
