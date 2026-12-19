# NIGHTMARE: Nightmare Mode and M.E.A. for the 1.20.1 port

Goal (owner, 2026-12-19): play BTW Nightmare Mode on 1.20.1, then publish the finished modpack to the BTW community with new tech paths on the existing Nightmare advancements. Rule list: `docs/features/nightmare.tsv` (118 rows). Tags: (read) read from a public page, (inferred) reasoning, (unknown) not checked.

## What the two add-ons are and their licences

| Add-on | What | Licence | What we may do |
|---|---|---|---|
| Nightmare Mode (elmi2305), v1.1.6 for BTW CE 3.1.1 | Big difficulty add-on: 4 world stages, Blood Moon, eclipse, about 30 new mobs, bosses, items, 100+ achievements, 27 configs | MIT since 1.1.4 (CC0 before) (read: Modrinth, README) | Read source, translate pieces with credit. Assets reusable with credit (MIT). |
| M.E.A., Mobs Enhancement Addon (Pot_Tx, BTW-Community org), 0.3.1 | Smarter, scaling vanilla mobs | **No licence found**: no LICENSE file in the repo (raw URLs 404), none on the releases page (read) | Use the public feature list as an idea only. Do not read its source, do not copy assets. Ask the author for a licence before publishing. |

Nightmare Mode itself says it draws on M.E.A. and on BTW CE Hostile Difficulty (Arminias), so many NM mob rules overlap M.E.A. (read: README).

## How the list was made

From public text only: Modrinth page, README, GitHub release notes (M.E.A. 0.1.0 to 0.3.1, NM 1.1.5 to 1.1.6), the NM wiki (Mobs, Configurations, Achievements, Versions), and a community changelog guide. No source code of either add-on was read, so most **numbers** are (unknown). Where a number is in the table it came from those pages. CLAUDE.md says never read another repo: reading the MIT-licensed Nightmare Mode source for exact numbers needs the owner's yes (open question 1).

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

1. May I read the MIT-licensed Nightmare Mode source for exact numbers (health by stage, reach, fuse, spawn weights)? Without it the port guesses numbers.
2. M.E.A. has no licence: either ask Pot_Tx for one, or rely on NM (MIT) for the same behaviours. NM already carries most of them.
3. Fabric and the big new bosses (Twins, Bloodwither) are far off; propose T1 to T2 first, then playtest.
