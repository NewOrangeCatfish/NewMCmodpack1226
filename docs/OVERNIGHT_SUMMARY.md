# Overnight summary (2026-12-19 22:00Z to 2026-12-20 03:00Z)

Written 2026-12-20 04:30Z. Tags: (ran) tested, (read) read from a file, (inferred) reasoning, (unknown) not checked.

> **Update 2026-12-25 (docs clean-up thread).** This summary is from 2026-12-20 and its facts are kept as written. Status changes since: more PRs merged into `dev` (to PR 266), the owner played test 2 and playtest 2 fixes are in, the repo is public, and the owner's 2026-12-25 finish order is running (see `docs/STATE.md`). Section 2 below has a **Status** tag on every question. Where a question is still open, the default written in it is what the work uses. Sections 3 and 4 are outdated where marked.

**Short version:** PRs 199 to 247 are all merged into `dev` (ran, GitHub). No PR is open. `main` is untouched. Last full run on the merged tree: 482 JUnit and 859 GameTests passed (ran, Nightmare thread, at PR 247). Almost nothing from the night has been seen in a real client, so most of it needs your playtest.

## 1. Done (merged into dev)

**Tech tree and mods**
- Tech tree v2 (PR 199): Tinkers-only tools, 1:1 ores, iron chunk tiers, dragon lairs only after the Ender Dragon dies.
- Ice and Fire CE 1.2.7 lair gate fixed (PR 211). Worlds with Ice and Fire no longer fail the registry load. Tested in GameTests only (ran).
- Tinkers (PR 209, 219): shovel head (2 units) and shovel, blood material (`btcf:nm_blood_ingot`), dragon bone material, dragon bone club. Own art, nothing copied from Tinkers.
- Create (PR 207, 222): stone and andesite hand cranks, kinetic dynamo (shaft to FE for Mekanism), Create powered hopper, turntable and pulley. BTW axle, gear box, clutch, windmills and water wheel are switched off and hidden when Create is loaded. Create gearboxes need 2 hemp rope. Create shafts power bellows, vessel, loom, screw pump and arcane vessel. Hopper, turntable and pulley draw a shaft stub. The butcher buys the Create saw.
- Mekanism: only the dynamo needed Java. The blueprint gate and recipes are in the tech tree pack.

**End fight (PR 170, 218)**
- Fire, ice and lightning dragons fight together, with 5 special attacks plus Convergence. Then the Ender Dragon comes with Nightmare rules: fireballs with riders, charge, lightning when a crystal breaks. The dragons do not fight each other. Your death rule is the default: killed dragons stay dead, wounded ones heal after everyone has left the End for about 2.5 minutes.
- Doc: `docs/END_FIGHT.md`.

**Nightmare Mode and M.E.A. (slices 18 to 53, PRs 195 to 247)**
- Nightmare: Void Creeper, Creeper Ghast, Wither rules, four variant mobs, Bandage, Crimson Bottle, Blood Star, material items, grace period, eclipse mob and animal bonuses, mob regen, End darkness and gloom, Ender Flesh, 109 Nightmare advancements (`btcf_nightmare`), Dark Stormy Night, NoHit, Blood Moon tint, Hell event, Obsidian Fish, Mush Worm, Merchant, 100000 XP dragon vessel, cheaper anvil repairs, deep skeletons become wither skeletons, Blood Moon Skeleton, Faux Villager, Zombie Imposter, mooshroom 30 HP and no milk, Drowned and Melted Skeletons, skeleton skins.
- Toggles (all default off, pack turns Nightmare and M.E.A. on): Buffed Squids, Magic Monsters, No Skybases, Real Time, Fast Villagers, Full Bright, baby zombies.
- M.E.A. (MIT): senses, view cone, xray, flee, torch breaking, predictive aim, spawner curse, block breaking, blaze fireballs, pig and cow counterattack, villager reputation, keep distance, Wither dash, End gloom, core slimes, silverfish worldgen.
- Bloodwither boss, Wither Minion and Falling Chicken (PR 243). Ritual: 3 infused skulls on 3 `nm_blood_bones` plus 1 under the middle.
- NITE, Cancer Mode and Horde Mode (PR 244). Horde Mode is built from a tooltip only, NM has no code for it.
- Glitch Creeper (PR 225): no kick, no health change. A 2 second garbled screen and fake "Connection Lost" overlay, you keep control.
- Measured recorder numbers (eclipse, dragons, regen) are in `docs/NIGHTMARE_DATA.md` (PR 205).

**Bugs and art**
- Playtest 1 bugs (PR 208): respawn always at least 128 blocks from the last one, spiders hostile in daylight, skeletons do not burn, cows and horses kick back, creeper leap, status words and date HUD, chewed log texture.
- Siding, moulding, bench, wall, column, pedestal and table rebuilt to BTW numbers (PR 224). The JEI problem was 346 models missing the `minecraft:block/block` parent. Fixed, and a test keeps it fixed.
- Playtest zip: opens at 1600x900, Nightmare on for new worlds (PR 194, 196).

## 2. Needs your opinion

1. **Zombie lunge** works in tests but the hop is small (0.2 sideways, 0.34 up). Default: keep. Say "bigger" and I make it bigger. **Status: answered by playtest 2.** Lunge is now 0.8 horizontal (PR 254, `NightmareRules.LUNGE_HORIZONTAL`). (read)
2. **Kick damage and creeper leap numbers** are guesses, not from NM code. Default: keep until you feel them. **Status: partly answered.** The creeper hop now uses the NM source numbers (8 ticks before the blast, 0.54 horizontal, 0.6 up; PR 254). Cow kick is 7 damage, still (inferred). Never seen in a client (unknown).
3. **Fat indicator on the hunger bar:** not drawn, nobody knows what BTW shows. A screenshot from BTW would settle it. Default: leave. **Status: still open**, no screenshot in the repo. Stays on the question list.
4. **Master of Time:** only its clock and timer block were copied, not the add-on. Default: leave. **Status: answered.** `/tick` world speed and the Hell event with Day of Reckoning were added (PR 259, CC BY 4.0, credited). (read)
5. **Blood Bones** has no recipe or trade. Default: leave it as ritual-only for now, or tell me a recipe. **Status: still open**, default in force.
6. **Create machines on a shaft cost no stress.** Default: free. They would need the hopper treatment to cost stress. **Status: still open**, default in force. Related balance since then: dynamos on one network count 75 percent each beyond the first (PR 257, 266), stress still taken in full.
7. **Horde Mode and NITE** have inferred parts (Horde numbers, NITE regen share and HUD stretch). Default: keep. **Status: still open**, default in force.
8. **M.E.A. publishing:** MIT, but you wanted to ask the author before sharing the pack. Not done by me. **Status: asked, waiting.** The owner posted the permission request to Pot_Tx as a GitHub issue on the M.E.A. repository (2026-12-25). Update 2026-12-25: Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask. M.E.A.'s source was read on 2026-12-19 after the owner's OK; its `fabric.mod.json` declares MIT, there is no LICENSE file.
9. **Dragon XP and advancements for the three trial dragons** are not built. Default: later. **Status: still open**, `DragonXp` only covers the Ender Dragon (read, 2026-12-25).
10. **Wiki:** `wiki.btwce.com` answered 403 earlier. The host is now on the allow list, retry may work. **Status: unchanged.** Host is allowed (and `forum.btwce.com`); no thread has retried yet (unknown).

## 3. Needs your review

- **Open PRs: none.** Everything was merged into `dev` overnight (you allowed it).
- **`dev` to `main` merge.** Not done on 2026-12-20. **Outdated:** the owner approved one `dev` to `main` merge on 2026-12-25, once finish-order items 1 to 7 are green (`docs/DECISIONS.md` Decision 6).
- **CI:** GitHub showed red on many merged PRs (an Actions limit while the repo was private, and flaky tests). I could not read the run list from here, so CI status of the last `dev` commit is (unknown). Local builds were green. **Update 2026-12-25:** the repo is public, so Actions run again; the CI thread is making it run on `dev` and green.
- **Merges with thin testing (read, thread reports):** PR 222 (Create round 2) had a build after the last dev merge but no second GameTest run. PR 224 merged while its CI build was still running. PR 209 and 219 passed one rerun of `asidewayssawhalvesthecube`.
- **Unseen in a client (unknown):** every look and feel item below. The rows are `needs-playtest` or `wip` in `docs/features/*.tsv`.
- Feature rows (ran, count): Nightmare 129 rows: 2 done, 4 needs-playtest, 102 wip, 20 missing, 1 skip. Blocks 513: 416 done, 22 needs-playtest. Items 230: 207 done, 15 needs-playtest.

## 4. Playtest list

**Outdated (2026-12-20):** later zips exist in `/mnt/project-files/modpack/` (the owner played test 2 on one of them) and a new one is built at the end of the 2026-12-25 finish order with a change list. As written then: newest zip was `btcf-playtest-0.0.1-9aec4443.zip` (built 22:56Z). **It does not have** the Bloodwither, NITE/Cancer/Horde, Glitch Creeper, part models, Create round 2 or slices after about 40. A new zip is needed first. Old zips `41a8d3f7` and `f6912296` are stale.

Create, Tinkers and Mekanism are not in the zip: add those jars yourself (Create 6.0.8) for the Create list.

```
Install: close the launcher, extract the NEW zip, run Install-BetterThanCatfish.bat
(Install-BetterThanCatfish-WithIceAndFire.bat for the dragon fight)
Profile: "Better Than Catfish (playtest)", window 1600x900

Nightmare is on in new worlds (defaultconfigs/btcf-server.toml). Create a NEW world with cheats on.

/endfight status        (End fight; skip = release Ender Dragon, reset = restart trial)
/endfight skip
/endfight reset
/kill @e[tag=btcf_trial]
/bloodwither summon     (add y for a height; /bloodwither clear removes it)
/day 100                (for eclipse and Blood Moon checks)
```

Look at, in this order:
1. Game starts, `latest.log` has no btcf errors, with and without Create.
2. Siding, moulding, bench, wall, column, pedestal and table in the world and in JEI. Plank and chewed log textures.
3. HUD above the hotbar: Blood Moon line, Day or Night, clock, status words.
4. Respawn spot changes every time. Spiders hostile by day. Skeletons do not burn.
5. Glitch Creeper scare overlay, Nightmare skeleton skins, rainbow fog and warped drawing (Cancer Mode), stretched food bar (NITE).
6. End fight: three dragons, attacks, Ender Dragon, crystal lightning, Shadow Zombies.
7. Bloodwither ritual and fight.
8. Create: stone and andesite cranks, hopper, turntable, pulley, shaft stubs, gearbox needs rope, BTW axles gone from the creative tab. Removing Create keeps BTW machines.
9. Tinkers: shovel head and shovel look, blood and dragon bone club.
10. Ice and Fire lairs appear after the Ender Dragon dies.
11. Optional: a survival run with the recorder (`/nmrec note about to break crystal`, get hit by a fireball and a charge, `/day 100`, `/nmrec summon NmBloodWither 1`) to fill the damage numbers.

## 5. Known flaky tests

All pass on rerun (ran, thread reports). Cause is the GameTest batch order: new batch names change which tests overlap, and other tests leave 70+ creepers and 40 skeletons standing.
- `bandageHealsAndCrimsonBottleMovesTheClock`, beacon meat, snow rework, `skeletonsDoNotBurnInDaylight` ("test spot sees the sky").
- `realzombielungeswithitsgoal`, `corpseeyefliesanddropswithmoredamage`, wheat once per day, `blockdispenser`.
- `asidewayssawhalvesthecube` (failed once, passed on rerun).
- `enderAntennaRollSpawnsAnEndermanOnTheRolledSpot`: fixed by passing the monster count in.

Rules that stop most of it: every new GameTest sets its own `batch`, use `NightmareToggles.forceModes` and never force `NightmareState` globally, filter entity counts to what the test added, run `tools/run_gametests.sh` as its own command.

## 6. Still running or not started

- The Nightmare thread was still on QoL configs (Config on HUD, Potion Particles, Fishing Alerts), squid tentacles through walls, zombie variants and blood blocks at 02:58Z. It said nothing needs you.
- Not ported: Bloodwither music, Cancer world generation, creeper ball soup (no item), Wither AI range, arrow duplication, Flint and Steel recipe, two Wandering Trader recipe swaps (recipes load before config).
- Not built: Mekanism blueprint playtest, Ice and Fire next to Create and Tinkers together.
