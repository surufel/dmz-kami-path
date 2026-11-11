# DMZ Addon: Kami Path — Design Spec

- Date: 2026-11-11
- Status: awaiting user review
- Target: Minecraft 1.20.1, Forge 47.4.x, Java 17, DragonMineZ `[2.2.1, 2.3)`
- Mod id: `kamipath`, base package `com.kamipath` (final name confirmable at planning)

## 1. Goal

A Namekian-only progression addon for DragonMineZ (DMZ) that takes a player from pilgrim to
**Kami, Guardian of Earth**. The path is a DMZ-native questline (journal, HUD, parties) that ends
in a role with unique powers tied to Earth's Dragon Balls.

Success criteria:

- A Namekian with GOOD alignment can complete 5 ranks of quests, ending at level >= 5000.
- The Kami role grants all powers in §5, the Shenron upgrade in §6, and follows the seat and loss
  rules in §4.
- All quest, wish, and power tuning is editable JSON / config, following DMZ conventions.
- The addon never overwrites user-edited files and fails safely (logs, disables a feature) instead of
  crashing when DMZ internals change.

Non-goals: the Kai ladder (King Kai / Grand Kai / Supreme Kai), Namek Dragon Balls / Porunga,
block-damage restoration, a staff with gameplay stats.

## 2. Lore basis

"Kami" is the title of Earth's Guardian, not a race. The Guardian lives on the Lookout above Korin
Tower, is served by Mr. Popo, creates and sustains Earth's Dragon Balls (they die with him), and is
chosen from the pure-hearted (Kami had to expel his evil half, King Piccolo). Succession passes the
title (Kami → Dende). These facts drive the stages, the GOOD-alignment rule, the dark-half trial, the
inert-balls rule, and succession.

## 3. Progression

Ranks are stored in the addon player capability (`rank` 0–5). Each stage is 2–4 DMZ sidequests
seeded to `<world>/dragonminez/sidequests/kami_path/<stage>/*.json`. The last quest of each stage
grants the custom `KAMI_STAGE` reward, which raises rank by exactly one (and never skips).
Every stage quest has prerequisites `RACE namekian` + `ALIGNMENT` (GOOD band) + `LEVEL` + `QUEST`
(previous stage's final quest).

| Rank | Stage | Min level | Quests | Unlocks on completion |
|---|---|---|---|---|
| 0→1 | Pilgrim | 500 | Reach Kami's Lookout (`STRUCTURE dragonminez:kamilookout`); `TALK_TO master_karin`; spar Karin (`SPAR dragonminez:master_karin`, stats scaled to band) for the Sacred Water | Cosmetic Staff (dormant look) |
| 1→2 | Popo's Apprentice | 1200 | `TALK_TO master_popo`; `SENSE_KI` (custom) ×N; `MEDITATE` (custom) at the Lookout; spar Popo | Ki Locate |
| 2→3 | Kami's Disciple | 2200 | Trial of heart: spar your dark half `dragonminez:saga_piccolo_daimao_young`; `SURVIVE_WAVES` at the Lookout | Heal Others, Create Weights |
| 3→4 | Guardian Candidate | 3500 | **Ultimate unlock**: `SKILL ultimate 1` (DMZ Old Kai 5-stage minigame challenge, restart on any failure; DMZ gates it behind Guru's Potential Unlock); `DRAGON_SUMMON shenron`; guard the Lookout (`SURVIVE_WAVES`) | Create Clothing; succession eligibility |
| 4→5 | Ascension | 5000 | `TALK_TO master_dende`; `TALK_TO master_popo` (ceremony); final quest completes only if the seat can be granted (§4) | Kami title + all Kami powers |

Spar/wave stats are set per stage to match DMZ quest stats at comparable power; they live in the
seeded JSON, so servers retune freely. The addon config documents that servers with a lowered DMZ
`maxValue` should scale the `LEVEL` gates.

Custom quest types (registered via `QuestObjectiveRegistry` / `QuestRewardRegistry`):

- `SENSE_KI {count}` — while the player is blinded (applied by the quest step), hit marked hidden
  target mobs spawned around the Lookout. Server-authoritative progress.
- `MEDITATE {seconds}` — stay crouched and still within the Lookout structure bounds; progress resets
  on damage or movement beyond 1 block.
- `KAMI_STAGE {rank}` reward — sets rank to `rank` only if current rank is `rank - 1`; rank 5 goes
  through the seat service (§4) and fails with a message (quest stays turn-in-able) if the seat is
  taken.

Seeding: on `ServerAboutToStartEvent` (fires before DMZ's `QuestRegistry.loadAll` in
`ServerStartingEvent`), write each default file only if absent (DMZ convention: existing files are
never overwritten).

Progress for custom objectives uses DMZ's package-private `QuestEvents.updateProgress` /
`checkAndComplete` / `isFirstUncompleted` through a static `@Invoker` mixin, so addon objectives
fire the same DMZ progress/completion events as built-ins.

`SENSE_KI {count}` (refined): while the objective is the active one, the addon keeps Blindness on the
player (refreshed every 5 s, Overworld only) and counts kills of hostile mobs; Blindness stops when
the objective completes or the quest is dropped.

## 4. Kami seat, succession, loss

World `SavedData` `KamiSeatData`:

- `mode`: `UNIQUE` (default) | `UNLIMITED` — from server config.
- `kamis`: list of `{uuid, name, since, alive, good, suspendedUntil}`. In `UNIQUE` at most one entry.
- `pendingRevives` (§6 wish 4).

State `alive`/`good` is refreshed from DMZ `StatsData` on login, logout, death/revive, alignment
change, and every 20s for online Kamis, so offline Kamis keep their last known state.

Rules:

- **Ascension**: `UNIQUE` → only when `kamis` is empty; `UNLIMITED` → always.
- **Succession** (abdication): Kami picks an online target in the Kami tab: Namekian, rank 4,
  level >= 5000, GOOD. Target must accept within 60s. Old Kami → rank 4 (keeps cosmetic staff);
  target → rank 5; server-wide announcement.
- **Alignment loss**: leaving the GOOD band immediately **suspends** powers and the Shenron upgrade.
  If GOOD is restored within `alignmentGraceDays` (default 3 in-game days), the title is restored;
  otherwise the player is stripped to rank 4 and the seat opens.
- **Race change** away from Namekian (via wish 11) strips the title immediately.
- **Floor**: a stripped or abdicated Kami never drops below rank 4.
- **Admin**: `/kamipath rank <player> <0-5>`, `/kamipath set <player>`, `/kamipath revoke <player>`,
  `/kamipath seat clear`, `/kamipath seat info` (op level 2).

Derived world state:

- **Upgrade active** = at least one Kami with `alive && good && !suspended`.
- **Earth balls inert** (default ON, config toggle) = at least one Kami exists and no Kami is alive.
  With no Kami at all, Earth balls behave as vanilla DMZ.

## 5. Kami powers

Activation: a **Kami tab** — a `KamiMenuScreen extends BaseMenuScreen` reached by a 7th navigation
button injected at the tail of DMZ `BaseMenuScreen.initNavigationButtons` (visible to rank >= 2;
DMZ's `CharacterTabs` API only targets the character-customization screen, so it is not used) —
listing powers, cooldowns, and succession controls, plus one configurable **keybind** opening a quick
power menu. The **Kami Staff** is a cosmetic-only item (held/back render, no stats, no power gating).

All powers go through one C2S packet `UsePowerC2S {powerId, target?, args}` validated server-side:
rank, title, alive, GOOD/not suspended, cooldown, range, line of sight, ki cost, string/collection
caps, finite numbers, and rate limiting via DMZ `PacketRateLimiter`. Cooldowns are stored in the
capability as real-time `readyAtEpochMillis` per power (no ticking, so the 7-day Reunite cooldown
and offline time behave the same as short cooldowns).

| Power | Min rank | Effect | Default cooldown |
|---|---|---|---|
| Ki Locate | 2 | HUD compass to the nearest tracked Earth Dragon Ball (`DragonBallSavedData.getAllKnownPositionsForRadar("earth")`, Overworld only), distance bands, 60s duration | 10 min |
| Heal Others | 3 | Full HP/ki/stamina to one targeted player (16 blocks, LOS) or all players within 8 blocks; costs 25% max ki | 2 min |
| Create Weights | 3 | Choose `TURTLE_SHELL` / `WORKOUT_WEIGHTS` / `PICCOLO_CAPE` and a value; gives a real DMZ weight item via `WeightItem.setWeight`. Max value = DMZ `gravity.maxWeightRequestable` × rank share (rank 3: 25%, rank 4: 60%, Kami: 100%); server clamps. Ki cost scales with value | 20 min |
| Create Clothing | 4 | Choose a DMZ outfit set from config allow-list; gives the real armor set to self or a targeted player (8 blocks) | 30 min |
| Kami Bless | Kami | Applies DMZ `kami_bless` effect (DMZ config duration/multiplier) to a targeted player | 30 min |
| Reunite Dragon Balls | Kami | For each star 1–7, takes one tracked active Earth ball block (force-loading its chunk briefly), removes it, gives the ball item to the Kami. Balls in other players' inventories are skipped and reported. Cooldown is consumed only if >= 1 ball was collected | 7 real days |

Passive (Kami): Shenron upgrade and inert balls (§4, §6).

## 6. Shenron upgrade and Kami wishes

- **Wish count**: while upgrade is active, `shenron`'s wish count is 3 (DMZ default 1) for every
  summoner. Implemented by a mixin on `DragonDefinition.getWishCount()` for id `shenron`, reading a
  `KamiWorldState` flag that is server-authoritative and synced to clients (`KamiStateSyncS2C`) so
  `WishesScreen` shows 3 slots.
- **Kami wish list**: `<world>/kamipath/wishes/shenron.json` (addon folder — files in DMZ's
  `wishes/` folder are treated as separate dragons by filename). On DMZ `WishManager.loadWishes`
  tail, the addon appends these to the `shenron` list and records the index where Kami wishes start.
  Kami-only indices are hidden client-side and rejected server-side in `GrantWishC2S` when the
  upgrade is inactive. Index stability is preserved because the list never shrinks.
- **Inert balls**: mixin at `DragonBallBlock.use` head; for ball set `earth`, when inert, show a
  message and return `PASS`.
- **Custom wish types**: DMZ hardcodes types in `WishTypeAdapterFactory.classForType`; the addon
  injects at its head to resolve `kamipath:*` types (both sides, for sync). Recommended follow-up:
  upstream a `WishTypeRegistry` to DMZ and drop the mixin.

Default Kami wishes (each entry editable/removable; unknown fields preserved):

| # | Wish | Type | Behavior |
|---|---|---|---|
| 1 | Revive All | `kamipath:revive_all` | Revives every dead online player (DMZ `BabaReviveService.reviveFully`); offline dead players are queued like wish 4 |
| 2 | Restore the Earth | `kamipath:restore_earth` | Clear weather, set time to dawn, regrow grass/flowers and fill missing leaves within radius 64 of the summon point |
| 3 | Divine Boon | `kamipath:divine_boon` | All online GOOD players get `kami_bless` amplified (TP ×1.5) for 30 min |
| 4 | Bring Back the Departed | `kamipath:revive_named` | Revive one chosen player now if online, else queued in `KamiSeatData.pendingRevives` and applied on next login |
| 6 | Restore a Lost Technique | `kamipath:restore_technique` | Wisher picks one learned skill level or ki technique; it is removed and its TP cost refunded (cost source from DMZ `SkillsConfig`/`TechniqueConfig`) |
| 7 | Fresh Start | `kamipath:fresh_start` | Players within 16 blocks of the summon: DMZ cooldowns cleared, HP/ki/stamina full |
| 8 | Safe Passage | `kamipath:safe_passage` | One teleport for the wisher to the nearest instance of a chosen DMZ structure whose discovery advancement they have (config list structure → advancement) |
| 9 | Bless the Harvest | `kamipath:harvest` | Grows crops and DMZ stat plants to max age within radius 32 |
| 10a | Purify Heart | `kamipath:alignment_set` | Sets alignment to configured value (top of GOOD) |
| 10b | Find Balance | `kamipath:alignment_set` | Sets alignment to middle of NEUTRAL |
| 10c | Embrace Darkness | `kamipath:alignment_set` | Sets alignment to EVIL value; **shipped disabled** (`"enabled": false`) |
| 11 | Race Change | `kamipath:race_change` | Opens the addon's race picker (races from DMZ `ConfigManager.getLoadedRaces()`, current race excluded). On confirm the server sets `Character.setRace`, runs DMZ `RacialReset.reset`, clears racial forms and tail state, keeps stats/TPs/level (new race multipliers apply), then grants DMZ's re-customize flow so the player adjusts appearance. If the wisher is a Kami and picks non-Namekian, the picker warns first; the title is stripped on confirm (§4). Server validates the race and a 15-min pending token |
| — | Data-only | existing DMZ types | Larger `tps`/attributes grants, Senzu stack, rare items, `revive` ×3 |

## 7. Config

`config/kamipath/kamipath-server.json` with semver `configVersion`; outdated files are backed up to
`config/kamipath/oldBackup/` then regenerated (DMZ convention). Keys: seat mode, grace days, inert
balls toggle, every power cooldown/range/cost, weight rank shares, clothing allow-list, Safe Passage
structure list, wish radii/durations. Client config: keybind default, HUD position.

## 8. Architecture

Packages under `com.kamipath`:

| Package | Responsibility |
|---|---|
| `rank` | Player capability (rank, cooldowns, suspension), save/load/clone, sync to owner |
| `seat` | `KamiSeatData`, state refresh, ascension/succession/loss rules, `KamiWorldState` sync |
| `quest` | Default JSON seeding; `SENSE_KI`, `MEDITATE`, `KAMI_STAGE` |
| `power` | One class per power behind a `KamiPower` interface; `UsePowerC2S` |
| `wish` | Wish types, Kami wish file loading, wish-count/index gating, inert balls |
| `mixin` | Only these DMZ mixins: `DragonDefinition`, `WishManager`, `GrantWishC2S`/`WishesScreen` gating, `DragonBallBlock`, `WishTypeAdapterFactory`, `QuestEvents` invoker, `BaseMenuScreen` nav button (client) |
| `client` | Kami tab, keybind menu, Ki Locate HUD, staff renderer, sync handlers |
| `command` | `/kamipath` |
| `config` | Server/client config with versioning |

Networking: packets appended in a fixed order in the addon's own channel; every C2S validated per
DMZ's C2S rule. Client code reads only synced state, never server managers.

## 9. Error handling

- Malformed user JSON: log file + entry, skip entry, keep the rest.
- DMZ version outside `[2.2.1, 2.3)`: refused by `mods.toml`.
- Mixin target missing: mixins marked `required: false`; a startup self-check disables the dependent
  feature (upgrade, inert balls, custom wishes) and logs an error.
- Power or wish failure server-side: no cooldown/ball/wish consumed, player gets a reason message.

## 10. Testing

- Unit tests (pure logic, no Minecraft bootstrap): rank transitions, seat rules (both modes),
  grace timer, upgrade/inert derivation, weight clamp, Kami-wish index gating.
- `gradlew build` must pass.
- Manual `runClient` checklist: full questline at each level gate, each power, each Kami wish,
  succession, alignment suspension/strip, inert balls on Kami death.
- `runServer` dedicated-server start + one power and one wish to catch client-class leaks.
