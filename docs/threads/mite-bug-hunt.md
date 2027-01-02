# Thread: MITE mobs bug hunt

Goal (owner, 2027-01-02): the part of the full check before release that covers the 18 mobs after MITE ([`../MITE.md`](../MITE.md)). A second pair of eyes on the work in [`mite-mobs.md`](mite-mobs.md).

## Broken, now fixed

Each of the first nine has a test in `MiteHuntGameTests` that failed without the fix. (ran)

1. Fire Elementals could never spawn naturally: the monster light test refused every lava spot.
2. Wood Spiders could not spawn in the shade they were made for, for the same reason.
3. A Vampire Bat went back to the same animal after its "one bite". It now leaves animals alone for 5 minutes. (inferred number)
4. BTW skeletons could ride Wood and Phase Spiders (only with the mount-seeking rule on).
5. Earth Elementals broke obsidian, and the rock they dug dropped as items.
6. M.E.A. could turn a Jelly into a slime core, and cores could call acid cubes.
7. Wood and Phase Spiders gave Blood Moon orbs.
8. The soulforged Battle Axe and Mattock passed through Wights and were worn by acid.
9. Acid wore a creative player's weapon.
10. Earth Elementals showed no amber eyes: the repainted skin filled the hat layer, a second head around the first. (ran, dev client)
11. Warped forest had no calm left: the mite mobs would have been most of its spawns. They no longer spawn there. (inferred)

## Passed

- All walking and flying mobs pass every natural spawn check in a dark room; all 18 keep their health, kind, size and summons through save and load; none drops an item on a player kill. (ran)
- The big mods: all GameTests passed with Tinkers, Create, Mekanism and Ice and Fire installed, before the last merges of dev. None of them tests these mobs next to Create, Mekanism or Ice and Fire. (ran)
- Real Tinkers: a plain Tinkers sword passes through a Wight, a Smite sword bites; ooze wears a Tinkers weapon to its last point and no further. With Tinkers and the ladder pack, an Earth Elemental of stone needs an iron pickaxe, of deepslate a bronze one, of obsidian a cobalt one. (ran)
- Server cost: 90 mite mobs cost about what 90 vanilla monsters cost (mean server tick 2.4 to 3.5 ms against 3.0 to 3.8 ms, one machine, no players fighting). (ran)
- Mob limit: all are ordinary monsters, so they share the monster limit and cannot pass it. About 1 overworld monster pick in 10 is a mite weight, before the depth and roof rules. (read, inferred)
- Off switch `mite.enabled`: covered by `MiteGameTests.spawnRulesFollowDarknessAndTheSwitch`. (ran)
- Two real clients on one LAN world: the guest saw the right rock kind, size and eyes; a guest's iron sword passed through a Wight and a Pudding, showed the message, and the Pudding wore it by 2. (ran)

## Also fixed

- The "weapon passes through" message was clipped in a small window; it is shorter now. (ran)
- `MiteGameTests.spawnRulesFollowDarknessAndTheSwitch` could leave `mite.enabled` off for the rest of a test run (a config autosave race), which failed other threads' runs. It now overrides the switch in memory (`BtcfConfig.forceMiteEnabled`). `ConfigWiringGameTests` still toggles config values the same way. (ran, inferred mechanism)

## Left as it is

- Without an enchantment, soulforged steel or Smite, only the surroundings hurt these: Wight and Shadow take fire, falls, cactus and suffocation; the Fire Elemental takes water (bucket, rain) and magic; the Pudding takes fire or lava; the Ooze takes lava only. No early weapon works on any of them. (read)
- The message on a blow that passes through names enchanted and soulforged weapons, not fire.
- Nightmare's experience scaling applies to these mobs, as to any monster.

## Not checked

- No person has fought them; health, damage and spawn weights are guesses. (inferred)
- Two players beyond a short LAN session, a dedicated server, lag. (unknown)
- Sounds, looks in the production client and beside other mods, and Create, Mekanism or Ice and Fire play with these mobs. (unknown)
