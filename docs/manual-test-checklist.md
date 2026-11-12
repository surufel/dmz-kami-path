# Kami Path — manual test checklist

Automated tests cover the rules (ranks, seat, cooldowns, weights, wish gating, refunds, choice tokens,
config and file handling). Everything below needs a running game. Use a creative/cheats world unless noted.

Useful commands: `/kamipath rank <player> <0-5>`, `/kamipath set <player>`, `/kamipath revoke <player>`,
`/kamipath seat info`, `/kamipath seat clear`, plus DragonMineZ's own stat/alignment/level commands.

## Startup
- [ ] Client reaches the title screen; Mods list shows DragonMineZ and DMZ Addon - Kami Path.
- [ ] Server log shows `Kami Path hook '<name>': enabled` for wish_types, wish_list, wish_count, wish_gate, inert_balls, quest_progress.
- [ ] New world: `<world>/dragonminez/sidequests/kami_path/` holds 12 quest files; `<world>/kamipath/wishes/shenron.json` exists.
- [ ] `config/kamipath/kamipath-server.json` is created with every key.
- [ ] DMZ's log reports no errors for `kami_path` quest files.

## Questline (Namekian, GOOD alignment)
- [ ] A non-Namekian, or a Namekian who is not GOOD, cannot see/start the Kami Path quests.
- [ ] Stage gates: quests unlock at level 500 / 1200 / 2200 / 3500 / 5000 and only after the previous quest.
- [ ] Pilgrim: reach the Lookout, talk to Korin, win the spar -> staff received, rank 1.
- [ ] Apprentice: MEDITATE counts only while crouched, still and unhurt on the Lookout; moving more than 1 block or taking damage resets it.
- [ ] Apprentice: SENSE_KI keeps you blinded in the Overworld and counts hostile kills; blindness ends when the objective completes.
- [ ] Apprentice spar -> rank 2, Ki Locate usable.
- [ ] Disciple: Dende talk, King Piccolo spar, wave defence -> rank 3 (Heal Others, Create Weights).
- [ ] Candidate: Ultimate skill objective completes after the Old Kai 5-minigame challenge; Shenron summon; wave defence -> rank 4 (Create Clothing).
- [ ] Ascension with a free seat -> server-wide announcement, rank 5, all powers.
- [ ] Ascension while another Kami exists (UNIQUE mode) -> "seat is taken" message, rank stays 4; after the seat frees, "Claim the Guardian's Seat" in the Kami menu works.
- [ ] Spar/wave difficulty feels right for each level band (tune the JSON if not).

## Kami menu and keybind
- [ ] Rank 1: no 7th button in DMZ's menu; rank 2+: the K button appears and opens the Kami menu.
- [ ] The keybind (default K) opens the same menu; rank 0 shows "not on the path".
- [ ] Locked powers show which rank they need; cooldowns count down.
- [ ] Looking at a player before opening the menu sets them as the target.

## Powers
- [ ] Ki Locate: HUD arrow/band points at the nearest Earth Dragon Ball for 60 s; refuses outside the Overworld and when no balls exist (no cooldown spent).
- [ ] Heal Others: targeted player fully restored; with no target, nearby players restored; costs ki; refuses with too little ki.
- [ ] Create Weights: type and value honoured; value is capped at 25% / 60% / 100% of DMZ's max weight for rank 3 / 4 / Kami; a huge typed value is clamped.
- [ ] Create Clothing: cycles the allow-list; gives the real set to self or the target.
- [ ] Kami's Blessing: target (or self) gets DMZ's Kami Bless effect.
- [ ] Reunite: balls lying in the world arrive in the inventory; balls carried by another player are reported missing; with no balls found the 7-day cooldown is NOT spent; the radar shows none left afterwards.
- [ ] Every power refuses while dead, while not GOOD, and during cooldown.
- [ ] Staff: shows on your back when carried and not held; has no effect on powers.

## Seat rules
- [ ] UNIQUE (default): only one Kami; `/kamipath set` replaces the current one.
- [ ] UNLIMITED (config `seatMode`): several Kamis can coexist.
- [ ] Succession: Kami looks at a rank-4, level 5000+, GOOD Namekian, offers; target accepts within 60 s -> titles swap, old Kami is rank 4. Offer to an ineligible player is refused. Expired offer is refused.
- [ ] Alignment: Kami drops out of GOOD -> powers sealed, Shenron upgrade off. Back to GOOD within 3 in-game days -> restored. Left dark for 3 days -> stripped to rank 4, seat free.
- [ ] A Kami who logs out dead keeps the Dragon Balls inert while offline.

## Shenron and wishes
- [ ] No Kami: Shenron grants 1 wish and shows no Kami wishes; Earth balls work normally.
- [ ] Living GOOD Kami: Shenron grants 3 wishes to any summoner and shows the Kami wishes.
- [ ] Kami dead: right-clicking Earth Dragon Balls shows the "cold stone" message and does not summon. Namek balls are unaffected.
- [ ] Revive the Good and the Neutral revives dead players with alignment above 40 only; Revive the Evil revives those at 40 and below only (online dead players, and an offline player who is revived on next login).
- [ ] Divine Boon: GOOD players get the effect and more TP per gain for 30 min.
- [ ] Restore the Earth: weather clears, time jumps to dawn, dirt regrows grass nearby.
- [ ] Bless the Harvest; Fresh Start.
- [ ] Restore a Lost Technique: skill drops one level and its TP cost returns.
- [ ] Purify Heart / Find Balance set alignment to 100 / 50; Embrace Darkness is absent unless enabled in the wish file.
- [ ] Change Race: stats, level and TPs kept; racial forms/skill reset; DMZ's re-customize screen opens. As Kami choosing a non-Namekian race: warning shown, title lost.
- [ ] Data-only wishes (TPs, attributes, Senzu) work.
- [ ] `/dmz reload` (DMZ's reload command) keeps the Kami wishes at the end of Shenron's list.

## Server owners' files
- [ ] Editing or deleting a quest file in `sidequests/kami_path/` survives a restart (deleted files are re-seeded; edited ones are kept).
- [ ] A broken entry in `kamipath/wishes/shenron.json` is skipped with a log line; a fully broken file disables Kami wishes without a crash and is left untouched.
- [ ] A broken `kamipath-server.json` is moved to `oldBackup/` and defaults are written.

## Dedicated server
- [ ] `runServer` starts with no client-class errors; a client can join, use a power and make a Kami wish.

## Round 2 changes (todo.md)

- [ ] Create Weights can be used again after 3 s, Create Clothing after 30 s, Reunite after 3 Minecraft days (60 min); changing the values in `config/kamipath/kamipath-server.json` takes effect after a restart.
- [ ] Create Clothing opens a grid with every DragonMineZ outfit; clicking one gives the whole set to you, or to the selected player.
- [ ] As Kami, Ki Locate switches on and off from the menu with no timer, and the radar (dark box, grey grid, upper right) shows the Earth Dragon Balls and turns with you.
- [ ] Below Kami, Ki Locate shows the pointer for the rank's duration and then goes on cooldown (`kiLocate.ranks`).
- [ ] With `kiLocate.kamiCooldownEnabled: true`, the Kami has to wait `kamiCooldownSeconds` before switching it on again.
- [ ] Chat reads `<Name, Kami-sama> message`; the same title shows above the head (seen from a second client) and in the player list, in light green.
- [ ] Right-clicking a player with an empty hand opens the Kami menu with that player selected; right-clicking with the Kami Staff opens it anywhere.
- [ ] The Kami menu looks like DragonMineZ's own menus (side panels, player model, bottom buttons) and the K button switches to it.
- [ ] As a Namekian, the Quest Tree lists "Kami Path" as its own saga; as any other race it is not listed.
- [ ] Fights are winnable at level 3000 (about 3000 per attribute). Note which ones feel too easy or too hard.
- [ ] A new Kami sees no Kami wishes at Shenron and gets one wish. Each "Wishes of ..." quest adds its group; "The Third Wish" side quest raises Shenron to three wishes.
- [ ] When the Kami dies, the unlocked wishes and the third wish disappear again until they are revived.
- [ ] `/kamipath wishes unlock|lock|list <player> [key]` changes and shows a player's unlocks (keys: life, land, soul, fortune, three_wishes).

## Round 3 changes (todo.md)

- [ ] A titled player's whole name is light green in chat, above the head and in the player list; "Kami-sama" is Dragon Ball orange-yellow, the lower titles stay light green.
- [ ] `showRankInNames: false` in `config/kamipath/kamipath-server.json` followed by `/kamipath reload` puts the normal Minecraft names back everywhere; `true` restores the titles.
- [ ] `showTitles = false` in `config/kamipath-client.toml` hides the titles above heads on that client only (after rejoining).
- [ ] In a fresh world (balls scattered, none visited), Reunite Dragon Balls brings all seven at once; the DragonMineZ radar shows none left afterwards.
- [ ] Shenron no longer offers Safe Passage, Fresh Start or Senzu Harvest.
- [ ] With the Wishes of Fortune unlocked and the Kami alive, Shenron's own "Senzu Beans" wish gives 32 beans (`senzuWishCount`); without them, or with the Kami dead, it gives DragonMineZ's 16 again.
- [ ] Blast a crater, then wish Restore the Earth nearby: within a few seconds the crater is filled back to the original ground (grass or sand on top). A house standing in the area is untouched, and nothing is removed anywhere.
- [ ] `/kamipath restoreground <radius>` does the same without a wish.
- [ ] Pressing `.` shows "Right click opens the Kami menu: OFF"; right-clicking a player or using the staff no longer opens the menu and blocking works. Pressing `.` again turns it back on. The K key opens the menu either way, and the choice survives a restart.
- [ ] The Kami Staff is a 3D wooden staff in the hand (first and third person), on the back and dropped on the ground; in the inventory and hotbar it still shows the old flat icon. Note any view where it sits wrong (too high, too big, turned).
- [ ] The staff's tooltip shows the same attack damage and attack speed as the Power Pole, and it hits as hard.
- [ ] At rank 2 and above, DragonMineZ's menu (V) has a seventh button at the bottom, drawn like the other six with the Kami Staff on it; it lights up when hovered and opens the Kami menu. The Kami menu shows the same row of buttons.

## Round 4 changes (todo.md)
- [ ] The Kami's whole name and title ("Name, Kami-sama") are Dragon Ball yellow in chat, above the head and in the player list; lower ranks stay light green.
- [ ] Reuniting all seven Dragon Balls leaves the Kami with 0 ki; gathering fewer than seven does not.
- [ ] As Kami, change race to anything but Namekian (the race wish or DragonMineZ's own re-customize): within a few seconds the title, the Kami menu powers, the rank and the unlocked wishes are gone, the name is plain again, and the seat is free. Changing back to Namekian does not bring them back.
- [ ] The Kami Staff tooltip reads "The staff carried by Earth's Guardian." and "Right-click to open the Kami menu..."; it no longer mentions the Power Pole. Shenron lists "Power Surge" (attributes) and "Training Growth" (training points).
- [ ] Finishing a rank quest or a wish quest writes nothing in chat; granting Restore the Earth or a revive wish tells only the wisher. The one server-wide line left is "<name> has ascended as Kami, Guardian of Earth!".
- [ ] Delete `config/kamipath/kamipath-server.json` and start the server: the new file has a `//` comment above every option with its default in parentheses, no `configVersion`, and no `oldBackup` folder appears. Editing a value and running `/kamipath reload` applies it; the file is never rewritten.
- [ ] `config/kamipath/kamipath-wishes.json` is created with a commented header and lists every addon wish in plain text. Renaming a wish there, then `/kamipath reload`, renames it at Shenron.
- [ ] Adding `{ "name": "A Feast", "description": "...", "levelRequirement": 0, "command": "/give @s minecraft:golden_carrot 16" }` offers the wish (with a living Kami) and granting it gives the carrots. A command without the leading "/" is skipped with a line in the log.
- [ ] A wish with `"levelRequirement": 3000` shows "Requires level 3000" (red below it, green at or above) and is refused below that level.
- [ ] "Pure Evil" is offered once the Wishes of the Soul are learned and sets the wisher's alignment to 0.
- [ ] A new Kami gets Shenron's normal number of wishes. "The Second Wish" appears only after the last Frieza Saga quest and raises Shenron to two wishes; "The Third Wish" appears only after the last Buu Saga quest and raises him to three. `/kamipath wishes unlock <player> two_wishes` does the same for testing.
