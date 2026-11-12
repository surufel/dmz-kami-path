# DMZKamiProg — "DMZ Addon: Kami Path"

This repository is an **addon** for DragonMineZ (DMZ), not DragonMineZ itself.

- Mod id `kamipath`, main package `com.kamipath`, Forge 1.20.1 (47.4.10), Java 17, Gradle wrapper.
- Depends on DragonMineZ 2.2.1 (`libs/dragonminez-2.2.1.jar`, not committed; see `libs/README.md`).
- Version: `mod_version` in `gradle.properties` (patch = small commit, minor = feature, major = huge change).
- The files under `AI/` were written for DragonMineZ. Their working rules apply here (staging, git safety,
  player-editable JSON, verification); their repo facts (mod id `dragonminez`, `DMZCommon`, `NetworkHandler`...)
  describe DMZ, which this addon only calls into.

@AI/Agents.md
@AI/Memory.md
@AI/Skills.md

Reference (read when working on quests / FTB Quests compat): `AI/QuestAddonAPI.md`

## Commands

```powershell
.\gradlew.bat test build     # unit tests + jar in build/libs/kamipath-<version>.jar
.\gradlew.bat runServer      # dedicated server in run/ (logs every Kami Path hook as enabled / NOT applied)
.\gradlew.bat runClient      # client in run/ (loads the patched DMZ screens at startup, see probeClientHooks)
```

## What the addon does

A Namekian-only progression in five ranks (Attendant → Kami). Rank 5 plus the world's single "seat" makes the
player **the Kami**, which upgrades Shenron (extra wishes; two wishes after the Frieza Saga, three after the
Buu Saga) and gives the Kami powers. When the Kami dies the Earth Dragon Balls turn inert until a successor
takes the seat. A player who stops being Namekian loses everything the path gave
(`KamiSeatService.leavePathIfNotNamekian`).

## Architecture

Two layers. Keep them apart when adding code:

1. **Rule classes** — pure Java, no Minecraft or DMZ imports, unit-tested in `src/test`. Names end in
   `Rules` (`ReuniteRules`, `TerrainRules`, `WishUpgradeRules`, `RankRules`...), plus `ClothingSets`,
   `KamiWishGate`, `PendingChoices`, `KamiWishFile`, `KamiConfigIO`.
2. **Adapters** — thin Forge/DMZ glue that reads game state, calls a rule and applies the result.

DMZ internals are reached only through `dmz/` (public API calls) and `mixin/` (private hooks). Every mixin is
`remap = false`, optional (`required: false`, `defaultRequire: 0`) and reports to `hook/MixinHealth`; a missing
hook disables its feature and logs it instead of crashing.

The server is the authority: every C2S packet is re-validated (`power/PowerValidator`, `UsePowerC2S`).

## Where things are (`src/main/java/com/kamipath/`)

| Package | Holds | Start reading at |
|---|---|---|
| (root) | Mod entry and server start/stop wiring | `KamiPath`, `ServerLifecycle` |
| `config/` | Server config (`config/kamipath/kamipath-server.json`: commented JSON, written once, never rewritten, no version), client TOML | `KamiServerConfig`, `KamiConfigComments` (the comment for every option), `KamiConfigIO`, `KamiClientConfig` |
| `rank/` | Per-player rank capability, alignment bands, cooldown store, name titles | `KamiCapability`, `KamiPlayerData`, `RankRules`, `AlignmentRules`, `KamiTitles` |
| `seat/` | The world's Kami seat: who holds it, death/grace/succession, wish unlocks, world flags sent to clients | `KamiSeatData` (SavedData), `KamiSeatService`, `SeatRules`, `SuccessionRules`, `KamiWorldFlags` |
| `power/` | Kami powers (one class per power) and their rules | `KamiPower`, `PowerRegistry`, `PowerValidator`; `KiLocateService` (radar sessions), `ReunitePower`, `CreateClothingPower`, `CreateWeightsPower` |
| `quest/` | Addon quest objective/reward types, and seeding of the saga into the world folder | `KamiQuestTypes`, `KamiQuestSeeder`, `KamiObjectiveTracker`, `KamiWishUnlockReward` |
| `wish/` | Kami wishes appended to Shenron, their unlock gate, the wish file; the improved Senzu wish; ground restoring | `KamiWishLoader`, `KamiWishFile`, `KamiWishGate`, `KamiWishTypes`, `KamiWish`/`GatedWish`, `WishEvents`, `WishUpgradeRules`, `TerrainRestorer` |
| `wish/types/` | One class per addon wish type | `ReviveAllWish`, `RestoreEarthWish`, `HarvestWish`, `CommandWish` (server-owner wishes that run a command)... |
| `network/` | Packet channel; `c2s/` and `s2c/` packets | `KamiNetwork.register` (append new packets at the END) |
| `client/` | Screens, HUD overlay, keybinds, client copies of synced state | `KamiMenuScreen`, `ClothingPickerScreen`, `KamiClientEvents`, `ClientHooks`, `ClientKami*` |
| `mixin/`, `mixin/client/` | Hooks into DMZ (listed in `resources/kamipath.mixins.json`) | `WishManagerMixin`, `DragonDefinitionMixin`, `DragonBallsHandlerInvoker`, `QuestEventsInvoker`, `BaseMenuScreenMixin`, `QuestTreeScreenMixin` |
| `hook/` | Health tracking of the mixin hooks | `MixinHealth` |
| `dmz/` | The only place that calls DMZ's stats/actions API | `DmzStats`, `DmzActions` |
| `item/`, `init/` | The Kami Staff, item/effect registration | `KamiStaffItem`, `KamiItems`, `KamiEffects` |
| `command/` | `/kamipath rank, set, revoke, wishes, seat, reload, restoreground` admin commands | `KamiPathCommand` |

Resources (`src/main/resources/`):

- `assets/kamipath/lang/en_us.json` — every user-visible string.
- `assets/kamipath/models/item/` — `kami_staff.json` (Forge `separate_transforms`: 3D in the world, flat icon
  in the GUI), `kami_staff_3d.json` (the Java model, opens in Blockbench), `kami_staff_icon.json`.
- `assets/kamipath/textures/` — `item/kami_staff.png` (icon), `item/kami_staff_wood.png` (3D model),
  `gui/menu_button.png` (the Kami tab in DMZ's menu, a 256x256 sheet). The 3D model, the wood texture and the
  button are **generated** by `scripts/gen_staff_assets.py` (needs DMZ's `menubuttons.png` as an argument).
- `data/kamipath/default_quests/` — the saga manifest, its quests and side quests, **generated** by
  `scripts/gen_quests.py`; `index.txt` lists the files the seeder copies.
- `data/kamipath/default_wishes/kamipath-wishes.json` — the default Kami wish list, hand-written with its
  comment header; copied to the config folder once.
- `kamipath.mixins.json`, `META-INF/mods.toml`.

## Runtime files (player-editable, never overwritten once they exist)

| File | Written by | Notes |
|---|---|---|
| `config/kamipath/kamipath-server.json` | `KamiConfigIO` | commented JSON (`//`); every option has a comment with its default; a missing option takes its default |
| `config/kamipath/kamipath-wishes.json` | `KamiWishFile` | commented JSON list of the Kami wishes: `name`, `description`, `levelRequirement`, `unlock` (`life`, `land`, `soul`, `fortune`), `enabled`, and either `type` or a `command` starting with `/` |
| `config/kamipath-client.toml` | Forge | HUD/radar position, menu click options, title display |
| `<world>/dragonminez/sagas/kami_path.json`, `quests/saga_kami_path/`, `sidequests/kami_saga/` | `KamiQuestSeeder` | read by DMZ's own quest loader; needs DMZ story mode |
| `<world>/kamipath/oldBackup/` | `KamiQuestSeeder` | retired default quest files go here, nothing is deleted |

Config files have **no version and no backups** (the user removed them on 2026-11-12): never rewrite or
migrate an existing config file. Add an option by giving it a default in its getter and a line in
`KamiConfigComments`; a renamed or removed option is simply ignored in old files.

World state lives in `KamiSeatData` (overworld SavedData); player state in the `KamiCapability`.

## How the main flows run

- **Rank**: quest reward `KamiStageReward` → `KamiCapability` → `KamiCapability.sync` → `KamiPlayerSyncS2C`
  and `KamiTitles.refresh`.
- **Becoming the Kami / dying / succession**: `KamiSeatEvents` → `KamiSeatService` (rules in `SeatRules`,
  `SuccessionRules`) → `KamiSeatService.broadcastWorldState` → `KamiWorldStateS2C` and
  `KamiWishLoader.refreshIfUnlocksChanged`.
- **Powers**: `KamiMenuScreen` → `UsePowerC2S` → `PowerValidator` → `KamiPower.use`.
- **Wishes**: DMZ loads its wishes → `WishManagerMixin` → `KamiWishLoader` appends the unlocked Kami wishes at
  the end of Shenron's list (never inserted, so DMZ's list indexes stay stable on both sides). A DMZ wish may
  be improved in place (the Senzu wish, `senzuWishCount`) but never added, removed or moved. Every Kami wish
  goes through `KamiWish.refuse` (living Kami, unlock learned, `levelRequirement` met). Shenron's wish count
  is `KamiWishGate.kamiWishCount` (unlock keys `two_wishes`, `three_wishes`) through `DragonDefinitionMixin`.
- **Restore the Earth**: `RestoreEarthWish` → `TerrainRestorer.schedule` → a few chunks per server tick are
  regenerated off-world (noise + surface) and only missing ground below the original surface is filled.
- **Reunite**: `ReunitePower` → `ReuniteRules.plan` → balls DMZ has only assigned a spot are placed first
  through `DragonBallsHandlerInvoker`, then every ball is taken by removing its block.
- **Client input**: `KamiClientEvents` — `K` opens the menu, `.` toggles right-click opening
  (`rightClickOpensMenu` in the client config).
- **Quests**: `ServerLifecycle` → `KamiQuestSeeder` copies missing default files into the world before DMZ
  loads quests; `QuestTreeScreenMixin` hides the saga from non-Namekians.

## Rules of thumb for changes

- New gameplay rule → a `*Rules` class with a unit test first, then the adapter.
- New packet → append to `KamiNetwork.register`; validate on the server.
- New mixin → add to `kamipath.mixins.json`, give it a `MixinHealth` key, keep it optional.
- Changing default quests → edit `scripts/gen_quests.py` and run
  `python scripts/gen_quests.py src/main/resources/data/kamipath/default_quests --post-kami`; do not edit the
  JSON by hand (the script also writes `index.txt`).
- Changing a default quest file → give it a new file name and add the old one to `KamiQuestSeeder.RETIRED`
  (moved to `oldBackup/`, never deleted). Config files are never touched once they exist.
- Chat: only the ascension of a new Kami is announced to the server. Rank-ups and learned wishes are silent,
  and a wish tells only the wisher.
- New user-visible text → `en_us.json`.
- Manual checks that cannot be automated go in `docs/manual-test-checklist.md`.
- Server-side behaviour can be tried without a client: enable RCON in `run/server.properties` for the run,
  drive `runServer` with commands (`/fill`, `/kamipath restoreground 24`...), then put the file back.
