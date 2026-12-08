# DMZ Addon: Kami Path

An addon for [DragonMineZ](https://github.com/DragonMineZ/dragonminez) (Minecraft Forge 1.20.1) that gives
Namekians a road to the Guardian's seat: climb from Pilgrim to **Kami, Guardian of Earth**, learn the
Guardian's powers and make Shenron grant more, and more varied, wishes.

> This is an unofficial addon. It needs DragonMineZ and does nothing on its own.

## Requirements

| | Version |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.x (built against 47.4.10) |
| DragonMineZ | 2.2.x (built against 2.2.1), with its own dependencies |

Install the jar on both the server and every client. The quests need DragonMineZ's story mode.

## The path

Only Namekians can walk the path. It is a saga in DragonMineZ's quest tree, with five ranks:

| Rank | Title | How you earn it |
|---|---|---|
| 1 | Pilgrim | Climb to Kami's Lookout, then win the Sacred Water from Korin |
| 2 | Popo's Apprentice | Mr. Popo's trials: stillness, sensing ki blind, a spar |
| 3 | Kami's Disciple | Face your dark half, hold the Lookout through a vigil |
| 4 | Guardian Candidate | The Old Kai's trials, call Shenron, defend the Lookout |
| 5 | Kami, Guardian of Earth | Dende's counsel and the ascension ceremony |

Rank 5 makes you **the Kami** only if the world's single seat is free. A Kami can pass the title to a Guardian
Candidate (level 5000+, good alignment) from the Kami menu.

- Your rank shows as a title on your name. The Kami's whole name turns yellow, and only the ascension of a
  new Kami is announced to the server.
- A Kami whose heart turns dark has their powers sealed, and loses the title if they don't return to a good
  alignment in time.
- When the Kami dies, Earth's Dragon Balls turn to inert stone until someone takes the seat.
- A player who stops being Namekian loses everything the path gave them.

## Powers

Open the Kami menu with **K**, or right-click while holding Kami's Staff. **.** (period) switches the
right-click opening on and off. The menu is also a tab in DragonMineZ's own menu.

| Power | From rank | What it does |
|---|---|---|
| Ki Locate | 2 | Sense Earth's Dragon Balls without a radar (the Kami sees them all) |
| Heal Others | 3 | Spend ki to heal a player, or everyone close to you |
| Create Weights | 3 | Create a training weight of the type and heaviness you choose |
| Create Clothing | 4 | Create any outfit, for you or the selected player |
| Claim the Guardian's Seat | 4 | Take the seat after the ceremony, when it is free |
| Kami's Blessing | 5 (Kami) | Bless a player with the Guardian's favour |
| Reunite Dragon Balls | 5 (Kami) | Call the Dragon Balls to your hands; gathering all seven drains your ki |

**Kami's Staff** is a strong melee weapon, 3D in the hand and flat in the inventory.

## Shenron

While a living Kami with a good heart holds the seat, Shenron offers extra wishes, appended after his own.
The Kami learns them in four groups through side quests:

| Group | Wishes |
|---|---|
| Wishes of Life | Revive the Good and the Neutral, Revive the Evil |
| Wishes of the Land | Restore the Earth (fills craters and scars in the ground), Bless the Harvest |
| Wishes of the Soul | Restore a Lost Technique, Purify Heart, Find Balance, Pure Evil, Change Race |
| Wishes of Fortune | Divine Boon, Training Growth, Power Surge, and a larger Senzu wish |

Two more side quests raise the number of wishes per summoning: **two** after the Frieza Saga and **three**
after the Buu Saga.

## Configuration

The files are written once with their defaults and never overwritten. Apply changes with `/kamipath reload`.

| File | What it holds |
|---|---|
| `config/kamipath/kamipath-server.json` | Server rules. Every option has a comment with its default. |
| `config/kamipath/kamipath-wishes.json` | The Kami wishes: rename them, change their description, level requirement and unlock group, switch them off, or add your own. |
| `config/kamipath-client.toml` | HUD and radar position, menu click options, name titles. |

A custom wish runs a command as the server. The command must start with `/`, and `@s` is the wisher:

```jsonc
{
  "name": "A Feast",
  "description": "Receive 16 golden carrots.",
  "levelRequirement": 0,        // 0 = any level
  "unlock": "fortune",          // life, land, soul or fortune
  "command": "/give @s minecraft:golden_carrot 16"
}
```

## Admin commands

All commands need operator permission (level 2).

| Command | Does |
|---|---|
| `/kamipath rank <player> <rank>` | Set a player's rank (0-5) |
| `/kamipath set <player>` / `revoke <player>` | Make a player the Kami, or remove the title |
| `/kamipath wishes unlock\|lock <player> <key>` | Teach or remove a wish group (`life`, `land`, `soul`, `fortune`, `two_wishes`, `three_wishes`) |
| `/kamipath wishes list <player>` | List what a player has learned |
| `/kamipath seat info` / `seat clear` | Show or empty the Guardian's seat |
| `/kamipath restoreground <radius>` | Restore the ground in a radius of chunks around you |
| `/kamipath reload` | Reload the server config and the wish file |

## Building

DragonMineZ is not on a Maven repository, so the build compiles against a local jar. See
[`libs/README.md`](libs/README.md) to produce `libs/dragonminez-2.2.1.jar`, then, with Java 17:

```powershell
.\gradlew.bat test build     # unit tests + build/libs/kamipath-<version>.jar
.\gradlew.bat runClient      # test client in run/
.\gradlew.bat runServer      # test server in run/
```

Contributors: [`CLAUDE.md`](CLAUDE.md) maps the code, and [`docs/manual-test-checklist.md`](docs/manual-test-checklist.md)
lists the checks that need the game.

## License

Copyright (C) 2026 surufel.

Kami Path is free software, licensed under the [GNU General Public License v3.0](LICENSE). You may use, study,
share and modify it. If you distribute it or a work built on it, you must:

- credit the original author (keep this copyright notice and link back to this repository),
- say what you changed,
- release your version under the same license, with its source code.

### Credits

- [DragonMineZ](https://github.com/DragonMineZ/dragonminez) (GPL-3.0): the addon builds on its API. The menu
  button reuses its button plate, and the guides in `AI/` come from its repository.
- Dragon Ball and its characters belong to their respective owners. This is a fan-made addon with no
  affiliation.
