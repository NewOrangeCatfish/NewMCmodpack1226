# Full check: Bloodwither, Underworld, Nightmare villager trades, M.E.A. (2027-01-02)

Compared with the sources (read): Nightmare Mode (elmi2305, MIT, master `4c90cff`, plus `uw-dev` `16ca62ff` for the Underworld) and Mobs Enhancement Addon 0.3.1 (Pot_Tx, MIT). Nothing was played by hand.

## Results

(ran) 1459 of 1459 GameTests, the generator `--check` tools and `check_obtainable.py` pass after merging `dev`. The client start check could not run locally (four Forge installer files are not on any allowed host); CI runs it.

## What was wrong, now fixed

### M.E.A.
- Zombie villager health, witch and wither shot range, flee speeds.
- Villagers now run from the things M.E.A. makes them run from.
- A pushed animal no longer attacks the player.
- Mining charges are feared. Zombies only break blocks they can reach ahead. Which item counts as a tool.
- Mobs hold fire at low health. With Nightmare Mode also on, its arrow spread and potion speed apply.
- Mobs aim ahead using the player's real movement.
- Enderman pull, and a 40 tick warning before the Wither summons.
- Core slimes, slime health and XP.
- With M.E.A. alone, skeletons shoot every 60 ticks from 20 blocks.
- M.E.A. Wither changes no longer apply to the Awakened Wither or the Bloodwither.

### Bloodwither
- Ritual players within 25 blocks are now pulled up into the arena.
- It had an extra head shot and an extra collision rule.
- Storm chickens, eclipsed blazes, falling chicken damage.
- It neither heals nor shoots its normal skulls outside the fight. Squids under the arena are removed.
- Arrows hurt it in phase 2, and hitting it no longer breaks blocks.
- Its skulls break blocks (not obsidian).
- The blocks taken for the arena come back even if the boss is removed.

### Underworld
- A rift from above lands only in the Blightlands. It could drop the player into any biome.
- Only melee kills restore sanity.
- Pollen clouds spare every Nightmare creeper.

### Nightmare villagers
- The Merchant now buys Potions of Healing II, and ink sacs instead of black dye. It makes a sound when hit.
- Villagers are lured by a refined diamond ingot (breeding stays diamond or diamond ingot).
- No noises or jumping while villagers breed.
- A flaky cure test counted neighbouring tests' villagers.

## Passed as ported (read against the source)
- M.E.A.: health table, creeper fuse and blast, bone drops, bow durability, skeleton melee, sun death, pigman anger, ghast, blaze fireballs, magma cube, silverfish, spider potion, web camera slow, squid view lock, gloom, spawner curse, animals fighting back, villagers refusing trade, dried crystals, Wither approach and melee.
- Bloodwither: health 500, armour, XP, damage caps, phases, revival, potion wipe and golden apple ejection, every attack, arena, intro, time jumps, minion, drops.
- Underworld: ritual, waves, timings, storm, sanity numbers, flower mobs, grub, spore arrow, Awakened Wither, Void Squid, spawn lists.
- Trades: every added, removed and re-counted trade of the five professions.

## Left different, or not ported
- Nightmare villagers forget and re-roll their trade list every 2 days (1 after the Wither, 4 times a day with Fast Villagers). Ours only restock. Owner question.
- Golden apples and ender pearls are sold by the stack in the source (8 to 16, 32 to 64). Ours cap at the stack size (1 and 16).
- Merchant: fire, portal and powered axle blocks have no 1.20 item.
- Villager orb (a dispenser swallowing a villager) is not ported.
- Bloodwither: no boss music, quitting is allowed, the intro explosion makes no fire. Horde mobs' equipment and the chase movement are approximate.
- M.E.A.: core slimes have no visual mark. Skeletons below Y32 turn into wither skeletons only after the first portal (the source code does not wait). Zombified piglins do not break blocks (the M.E.A. README says they do, its code does not). Reputation is per villager, not per village.
- M.E.A. small items: sight cone, level difficulty gates, pig and cow fight-back speed, torch search rate, sheep fight-back, drops from broken blocks. Side skulls during Wither special attacks: noticed, not checked.

## Not tested
- Anything by hand, and how it looks.
- The Bloodwither fight and the Underworld played from start to end by a player.
- With the other big mods installed (`REAL_MODS`).
