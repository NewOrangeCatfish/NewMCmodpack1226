# NIGHTMARE: Nightmare Mode and M.E.A. for the 1.20.1 port

Goal (owner, 2026-12-19): play BTW Nightmare Mode on 1.20.1, then publish the finished modpack to the BTW community with new tech paths on the existing Nightmare advancements. Rule list: `docs/features/nightmare.tsv` (118 rows). Tags: (read) read from a public page, (inferred) reasoning, (unknown) not checked.

## What the two add-ons are and their licences

| Add-on | What | Licence | What we may do |
|---|---|---|---|
| Nightmare Mode (elmi2305), v1.1.6 for BTW CE 3.1.1 | Big difficulty add-on: 4 world stages, Blood Moon, eclipse, about 30 new mobs, bosses, items, 100+ achievements, 27 configs | MIT since 1.1.4 (CC0 before) (read: Modrinth, README) | Read source, translate pieces with credit. Assets reusable with credit (MIT). |
| M.E.A., Mobs Enhancement Addon (Pot_Tx, BTW-Community org), 0.3.1 | Smarter, scaling vanilla mobs | **MIT** as declared in its `fabric.mod.json`; no LICENSE file in the repo (read) | Source read 2026-12-19 after the owner's OK; new code, no code or assets copied. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask. |

Nightmare Mode itself says it draws on M.E.A. and on BTW CE Hostile Difficulty (Arminias), so many NM mob rules overlap M.E.A. (read: README).

## Status of the port (first slice, branch `claude/project-thread-p7m6au`)

Switch: server config `nightmare.enabled` (default **false**, so a normal BTW world is unchanged), plus `nightmare.bloodmare` (challenge). Code: `core/nightmare/` (pure rules, JUnit) and `nightmare/` (Forge wiring, GameTests).

Done and tested (ran: `./gradlew build` green, 8 new JUnit tests, `tools/run_gametests.sh` "All 655 required tests passed", 7 of them new in `NightmareGameTests`):
- World stage (pre-hardmode, hardmode, post-wither, post-dragon) from the world milestones; the dragon kill is a new flag in `WorldProgressData`.
- Hostile mob cap: 100, and 130 while a Blood Moon or a solar eclipse is on (owner, 2026-12-27). The add-on raises it by stage instead: 100, 110, 120, 130.
- New world starts at tick 18000 (night).
- Blood Moon schedule (Nether reached, overworld, night, full moon, day count 9 mod 16) and eclipse schedule (post-dragon, even days). The clock refresh is tested; the effects of an eclipse are not ported.
- Stage-scaled base stats for new zombies, zombified piglins, skeletons, wither skeletons, creepers, spiders, jungle spiders, endermen; Blood Moon multipliers.

Slice 2 (same branch family, ran: 662 GameTests, build green): death lightning and the delayed explosion that destroys the dropped items (`nightmare.death-explosion`, default on while Nightmare Mode is on); creeper rules (blast radius by stage, fuse range, charged chance, speed effect, one fifth explosion damage, shear detonation, fire priming, no drowning on a Blood Moon); Blood Moon experience (20, 40 after the Wither); wither skeletons replacing skeletons; invisible spiders. Two mixins (`CreeperMixin`, `SwellGoalMixin`) and two accessors.

Slice 3 (ran: 665 GameTests, build green, `verifyMixinJar` ok): zombified piglin notice range with gold armour, gloom nights after the Wither, Blood Moon rain, Blood Moon spawn exclusion radius 5 (`NaturalSpawnerMixin`). The Twins boss is skipped by owner decision.

Slice 4 (ran: 684 GameTests, build green): zombie lunge goal, sun-killed zombie turns into a skeleton, witch and enderman stats.

Slices 5 to 21 (ran: 739 GameTests, 366 JUnit, build green; see `docs/STATE.md` for each): Fire, Nitro, Obsidian, Lightning, Gel, Dung and Void Creepers (variants behind `nightmare.more-variants`), Creeper Ghast, Blood and Shadow Zombies, Fire Spider, Black Widow, Radioactive Enderman, Stone Zombie, skeleton variants, spider venom, ghast rage, Wither rules (hit cap, one revival, minions), 25 material items, blood armour, Bandage, Crimson Bottle, Star of the Blood God, golden apple stack of 1, staged xp, grace period, configs `evolved-mobs`, `unkillable-mobs`, `total-eclipse`, `perfect-start`, `extra-armor`. Blood tools exist as items but have no recipe on purpose (they join the Tinkers chain, owner decision). Everything is `wip` (tested headless, not yet seen in a game).

Not done: see `nightmare.tsv` rows with status `missing`: blood blocks, Blood Moon tint and HUD, the other challenge and QoL configs, aggro, reach and armour-ignore rules, eclipse mobs, Day of Reckoning, achievements, mob regeneration (the last four need numbers from the BTW Discord). Speed numbers are scaled relative to vanilla because 1.6.4 and 1.20.1 base speeds differ (inferred).

Slice 54 (zombie variants and Inferno, ran: 542 JUnit, 916 GameTests): new plain zombies roll a loadout (bone club, wooden sword, cave raider, piglin, tank, steel sword, diamond armour, pumpkin head) or are swapped for a crystalhead (End crystal on its head) or a Shadow Zombie (1 in 4 from hardmode on, as in the source), server config `nightmare.zombie-variants` (default on). Inferno is the add-on's melted skeleton (a zombie that dies in lava) and is now its own entity `btcf:inferno` with a spawn egg, like `btcf:drowned_skeleton`. Rows nm039 and nm049 `wip`.

Source read (MIT, `elmi2305/Nightmare-Mode-CE-3.x` v1.1.6, cloned shallow into the gitignored `work/nm-src`, never committed): `NMUtils`, `NMFields`, `MinecraftServerMixin`, `EnumCreatureTypeMixin`, the zombie, skeleton, creeper, spider, enderman, pigman and player mixins. The wiki and guide differ from the source in places (mob cap 105/115/130/140 in the guide, 100/110/120/130 in the source); the source wins.

## How the list was made

From public text only: Modrinth page, README, GitHub release notes (M.E.A. 0.1.0 to 0.3.1, NM 1.1.5 to 1.1.6), the NM wiki (Mobs, Configurations, Achievements, Versions), and a community changelog guide. Rows were first written from the public pages only. After the owner's yes the Nightmare Mode source was read for the numbers of the ported slice (see Status). M.E.A. followed the same way: its rows (nm101 to nm118) were first written from the public README and releases, when we had found no LICENSE file and took it to have no licence. On 2026-12-19 (23:21 UTC) the owner said to port everything anyway and to ask for permission before sharing the pack; the M.E.A. source was then read, the code was written from it, and the MIT line in its `fabric.mod.json` was found. Where a number is in the table it came from those pages. The owner approved reading the MIT Nightmare Mode source on 2026-12-19.

## Compared with `dev`

- Already on dev, usable as the base (read, code on dev): `WorldProgressData` (Nether, Wither, End flags, only used by the hardcore spawn ring), gloom ladder, difficulty modes, hardcore spawn, BTW mob AI (dire wolf, squid hunt, zombie barricade break behind a flag, skeleton mount), death drops, vessel, beacons, advancements engine with 150 BTW achievements.
- Not on dev: every row marked `missing` in the table. In short: stage scaling of mob stats, mob cap by stage, spawn at night, Blood Moon, eclipse, every-night gloom after the Wither, death lightning and item explosion, all MEA and NM mob AI changes, about 30 new mobs, 12 new items and blocks, the Nightmare achievements, 23 configs.
- Counts by tier: T1 engine and stages 8 rows, T2 mob rules 36, T3 new mobs and items 46, T4 events, trades, achievements 5, T5 configs 23.

## Proposed order (config-selectable, off by default)

1. T1: one `NightmareMode` config switch, a world stage (pre-hardmode, hardmode, endgame, post-dragon) stored with `WorldProgressData`, stage-scaled mob attributes, mob cap, night start, sense range. Pure logic gets JUnit, wiring gets GameTests.
2. T2: MEA/NM rules on vanilla mobs (creeper, zombie, skeleton, spider, witch, ghast, wither, enderman, passive mobs), each behind its own flag.
3. Blood Moon, gloom nights after the Wither, eclipse.
4. T3 new mobs and items, bosses last.
5. T4/T5 achievements, trades, challenge configs.

Exception from the owner: hand-dug clay stays 1 clay + 4 dirt piles (already so on dev), the Nightmare rule is not ported.

## Open questions

1. Numbers still needed from the BTW Discord or the NM author are listed in the thread report (eclipse mob modifiers, Day of Reckoning, the Twins and Bloodwither fights, achievement list).
2. M.E.A.: its `fabric.mod.json` declares MIT, there is no LICENSE file. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask.
3. Fabric and the big new bosses (Twins, Bloodwither) are far off; propose T1 to T2 first, then playtest.

## Recorder add-on (for the missing numbers)

`tools/nm-recorder/` builds a small add-on the owner drops into their real BTW Nightmare install. It logs mob stats, eclipse and Blood Moon state, boss damage, achievement triggers and mob regen side to a JSON-lines file. See `tools/nm-recorder/README.md` and `docs/threads/nm-recorder.md`. Built, not yet run in a game (EULA).

Answers to the open numbers (eclipse, Day of Reckoning = achievement for the Hell event, Twins = two Ender Dragons, Bloodwither, achievements, mob regen) and the End fight rules: `docs/NIGHTMARE_DATA.md`, achievement table `data/nightmare/achievements.tsv`.

## Bloodwither (final boss, ported 2026-12-20)

Code: `nightmare/bloodwither/` (entity, minion, chicken, ritual, events, command, client renderers), numbers in `core/nightmare/bloodwither/BloodWitherRules` (JUnit), tests in `gametest/BloodWitherGameTests` (18, one batch each). Source: NM 1.1.6 `EntityBloodWither.java`, `EntityFallingChicken.java`, `EntityNightmareGolem.java` (MIT, read).

- Call it: build the wither pattern from three infused skulls on four `btcf:nm_blood_bones` (the NM Blood Bones, new block) and hit it with a soul urn (overworld, Nightmare Mode on), or `/bloodwither summon [y]` (op), or the spawn egg. It hangs at height 200, moves players within 25 blocks to its first platform and counts as the End reached.
- Fight: 240 tick intro (invulnerable, lays a 60 by 60 obsidian/crying obsidian floor in a spiral, lightning, heals), then 3 phases on one 500 health bar. Hits go through `damage()` (divided by 1.5, capped at 15, 30 when armoured). At 1 health in phases 0 and 1 the hit becomes a 600 tick revival (heals 2 a tick, hides, jumps time to a Blood Moon or eclipse in phase 1, throws out helpful potion effects in phase 1 and golden apples in phase 2). Attack every 700 ticks (600, then 450) from nine: anvils, TNT rain, lightning, horde, crystal storm (Falling Chickens carrying end crystals), dragon, five blazes, Wither Minions, skull laser (50 damage skulls). A random mob wave every 120 ticks 1 in 8. Players cannot place or break blocks while it hides. Items dropped during the fight burn. Arena blasts never break the floor.
- Drops: Star of the Blood God and a water bucket (to clutch down from height 200), 34678 xp.
- Not ported or changed (inferred): the music (`nmWither`), the leave-game block, squids rising during the fight, the 80 explosion telegraph of the lightning attack (particles and a sound instead), melee (the source call is a no-op), the dragon is the vanilla Ender Dragon set to strafe the player and is removed quietly when it would die, so no dragon-kill rule fires for it. Helpers (tracked mobs, crystal heads) are removed when the boss dies; the horde and scattered mobs stay.
- Needs a playtest: everything visual and the balance (`needs-playtest` rows nm025, nm026, nm027).
