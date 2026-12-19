# NIGHTMARE_DATA: numbers and rules for the Nightmare port

Sources, with tags. (ran) = measured in the owner's game by `tools/nm-recorder` (log of 2026-12-19, about 3 minutes, one test world). (read) = read from the Nightmare Mode v1.1.6 source (MIT, `elmi2305/Nightmare-Mode-CE-3.x`, gitignored clone in `work/nm-src`). (inferred) = reasoning. (unknown) = not checked.

The owner's install: BTW CE 3.1.1, Nightmare Mode v1.1.6, Less Grind 1.0.2, Master Of Time 1.6.0, Nightmare Stat Recorder 0.1.0 (ran: title screen and chat in the screenshot). The v1.1.6 source clone is the same version, so it answers most of the open questions. Less Grind and Master Of Time were not read.

## What the recorder log covers

- (ran) 806 lines, 183 s of play. Day 1, world time 18020 to 20690. World state 0 for the first 1520 ticks, then 2 (set by command, not earned). Player was in the End from about tick 1100 on, with both dragons alive and untouched (all dragon samples at 200/200 health).
- (ran) The log has no Blood Moon, no eclipse, no Hell event, no boss kill, no crystal breaking and no hit on the player. The eclipse screenshot is from another run that was not recorded (the sun shows a bright ring in a dark day sky).
- (ran) All five hooks attached: server tick, heal, damage, achievement event, achievement unlock (heartbeat counters: 1200 ticks, 145 events, 3 unlocks; later 56 damage calls, 46 heals).
- What this means: the recorder works. The eclipse, Day of Reckoning, regen and dragon answers below come mostly from the source and are checked against the log where the log has the same situation.

## Q1 Eclipse: which mobs get modifiers, exact values

**When it is on (read).** Stage must be 3 (dragon defeated; `worldState` 3), it is daytime (world time % 24000 not in 12541..23459), and the day count is even. Day count = `ceil(time / 24000)` plus 1 from tick 23459 of the day. Config `totalEclipse` makes every day an eclipse (and works at any stage). The server checks every 32 ticks. Command `/event eclipse true|false` forces it.

**World effects while it is on (read).**
- The sky is dark, the sun is drawn as a ring (client render). Daylight counts as night for mob spawning: hostile mobs spawn in any light level and in the open.
- Animals wander about 4 times more often. Squids spawn on land and fly; they avoid animals and chase the player.
- Eclipse drops (below) only drop at stage 3, or with `totalEclipse`.

**What "eclipsed" means for one mob (read).** A mob is eclipsed if the global eclipse flag is on when its stats are set, or it carries the marker potion (`Potion.field_76443_y`, infinite duration, amplifier 0, apparently the vanilla Saturation id, (inferred)). Without the flag, a mob can get the marker at spawn with chance 1 in N, but only if config `evolvedMobs` is on (off in the owner's log). The End never counts as eclipsed. The marker is permanent, so such a mob stays eclipsed after the eclipse ends.

**Numbers (read). p = world stage 0 to 3, n = "nite" multiplier (1 unless config `nite`).** Normal value, then what the eclipse changes.

| Mob | Normal | Eclipsed |
|---|---|---|
| Zombie | HP 20 + 6p (Blood Moon 24 + 8p), damage 3 (4 from stage 1), knockback resistance p/10 | HP +20 (40, 46, 52, 58); armor 2 + p plus 2 to 4 (random); every hit has a 1 in 3 chance to poison the target for 40 ticks |
| Pig zombie | HP 16 + 4p | HP +10; aggro range +3 |
| Skeleton | HP 16 + 7p (hostile), damage 3 + (p+1) | HP +15 (wither type +15, ender type 24 + 8p); damage +1; follow range 24 (also on Blood Moon); eclipse skeleton variants (list in `EntitySkeletonMixin`, not read) |
| Spider | HP 13 + 7p, damage floor(4 + 2p), speed 0.85 | HP +20, damage +1, speed 0.9, always aggressive, webs 1 in 4 instead of 1 in 200 |
| Creeper | HP 20 + 6p, speed 0.28, blast radius 3.375 at stage 0, 3.6 at stage 1, 4.2 at stage 2 and 3 (3.0 on non-buffed difficulty), Blood Moon +0.25 | HP +20, speed 0.38 (0.28 + 20 x 0.005), blast +0.15, 1 in 6 charged |
| Enderman | speed 0.35 (0.38 from stage 1), damage 6 + 2p + 1, HP 40 + 20p | speed +0.07 |
| Witch | HP 20 + 4p | HP +30, throws every 5 ticks instead of 10, minions 300 ticks sooner |
| Blaze | HP 16 + 10p (hostile) | HP +10 (aqua blaze +20), fire timer threshold 80 instead of 200 (rest of its rules not read) |
| Cow | base HP | HP x 2.5, kick knockback bigger, hungry (eats more) |
| Pig | base HP | HP x 2.4, jumps at the player from 1.5 to 7 blocks with a fuse sound ("Creeper Pig") |
| Sheep | base HP | HP x 2.5, fur regrows faster |
| Chicken | base HP | HP x 4, rideable flight |
| Horse | base HP | HP x 1.5 (flag only), speed 0.4 instead of 0.225 |
| Squid | see squid rules | reach 12 instead of 7, flies, no gravity |
| Slime | splits 3 times | splits 1 time, bigger |

(read) Eclipse mob drops (stage 3 only): Eclipse Shard (any hostile killed), Blood Milk (cow), Creeper Chop (pig), Void Sack (squid), **Ender Flesh** (Shadow Zombie, item id `nmCharredFlesh`), Spider Fangs, Hellfire Rod (blaze), Water Rod (aqua blaze), Sulfur (creeper), Creeper Tear (creeper ghast), Silver Lump (silverfish), Withered Bone (wither skeleton), Void Membrane (witch), Decayed Flesh (zombie, pig zombie). The item list with descriptions is in `en_US.lang` (`nm.*.info`).

(ran, stage 2, no eclipse, checks the "normal" column) Zombie 32 HP (20 + 12), Skeleton 30 (16 + 14), Spider 27 (13 + 14) with damage 8, Creeper 32 (20 + 12), Enderman 80 HP and damage 11, Pig 20, Cow 25, Sheep 18, Chicken 8 (about double the stage 0 values 10, 15, 8, 4), Shadow Zombie 36 HP, damage 8, armor 4, knockback resistance 1.0. All match the source formulas. (unknown) The eclipse column is not measured yet: no eclipse was recorded.

## Q2 "Day of Reckoning"

(read) It is an **achievement**, not an event: `achievement.nm.surviveHell` is named "Day of Reckoning", description "Survive Hell and earn a Hell Gem". The event behind it is `SimpleEvent.HELL` ("The air feels warmer... Hell will break loose tonight").

(read) Schedule: a night (not daytime) on which the day count is a multiple of 100, at stage 1 or higher (the event table says hardmode), never at tick 0 of a day. Rain is cleared. While Hell is active: pig zombies spawn in the overworld, faster and with new rules (speed 0.22 + random 0.1, they hunt), magma cubes and skeletons and spiders and creepers get Hell variants, mob wander chance 1 in 3, spawning ignores light (same rule as Blood Moon), the sky and fog are red. Other events in the same table: Slime Rain (day count ends in 33, stage 1+), Jelly Slimes (ends in 76, any stage), Great Harvest (every 37th day, crops grow faster), Tree Harvest (every 50th day, any stage), Spider Rain (night, ends in 42, rain, more spiders).

(ran) The state lines list all six event flags (`event.HELL` etc.), all false in this log, so the recorder will show it when it happens. The 100th day needs `/day 100` then `/night` to test.

## Q3 The Twins and the Bloodwither

**The Twins are the two Ender Dragons (read + ran).** Chat line when you enter the End: `<The Twins> Your journey ends here.` (key `bosses.dragons.journeyEnd`, purple). There is no entity named Twins: entities.json has 124 registered entities and the End boss is plain `EnderDragon`. (ran) Two dragons exist (ids 4446 and 4454), both 200 / 200 HP, speed attribute 0.1, follow range 16, attack damage attribute 2.0 (unused, the dragon deals its own damage). (read) The second dragon is spawned by the End decorator (only when the difficulty buffs mobs) at (0, 64, 0) after the vanilla one.

Full End fight rules are in the next section.

**Bloodwither (read, not run): entity `NmBloodWither` (2304), extends the vanilla Wither.**
- HP 500, armor 12 (a normal NM Wither: armor 8, vanilla HP).
- Damage taken: divided by 1.5, then capped at 30 per hit while armored (phase 2) and 15 otherwise (a hit below the cap is multiplied back up, capped at 30).
- 3 phases (0 to 2). At each of the first two phases' "death" it revives: health timer 600 ticks, heals 21, then a 240 tick vulnerable period at 1/16 health; while reviving it heals 20 every 8 ticks.
- Regenerates 1 HP per second in the quiet state, 2 HP when disengaged. Big attack every 700 ticks (base interval) plus lightning strikes at 10 random spots within 3 to 28 blocks, mob waves (pool of NM mobs with speed, strength and resistance effects scaled by a weight that grows with ticks and phase), skull barrages, golem and chicken spawns from the sky (y 200+), heals the dragon (1 HP, 1 in 6 per second at phase 1+).
- (unknown) Exact damage numbers of its skulls and mob waves; the class is 1250 lines. A dedicated reading task or a recorder run (summon `NmBloodWither` at stage 2 and 3, `/nmrec summon NmBloodWither 1`) gives them.
- NmAwakenedWither (2341) exists too (unknown, not read).

## Q4 Achievements

(read) 110 achievements in `NMAchievements.java` (109 have a lang name and description). Full table with names, descriptions, trigger event class, tab and parents: `data/nightmare/achievements.tsv`.

Spread by tab: End Game 37, Iron Age 32, Getting Started 23, Automation 17, Extras 1. By trigger event: ItemEvent 51 (craft, get or smelt an item), BeaconEvent 11, EntityKilledEvent 10, MiscPlayerEvent 7 (checked every 32 ticks), EntityInteractedEvent 5, then singles (time, blood moon, eclipse, sleep, damage source, arrow hit, skybase, poison, merchant, lust, armor-less, ...).

(ran) Unlocks seen and what fired them: "The All Seeing Eye" (ItemEvent with 64 Eyes of Ender), "The End?" (DimensionTravelEvent, data 1), "That Was The Easy Part?" (MiscPlayerEvent, stage 2 reached = "Enter Hardmode"), "Greed" (MiscPlayerEvent), "Head In The Clouds" (SkybaseScoreEvent). Unlock fires on the client and the server thread, so every unlock appears 2 to 3 times in the log; count it once.

## Q5 Mob health regen

(read) `EntityMobMixin.manageHealingOverTime` runs at the end of the mob living update and heals 1 HP every `120 - 10 x stage` ticks (age based), if the last hit was more than 140 ticks ago, but only inside `if (worldObj.isRemote)`.

(ran) 213 heals by this method, **all on the client copy**: Enderman 184, Creeper 25, Skeleton 4, each +1.0 HP, at exact intervals of 100 ticks at stage 2 (ages 200, 300, 400, 500). **Zero** of them on the server world. The only server-side mob heals were 4 HP per bite from zombies eating loose food (see below).

Result: the regen rule never runs on the real (server) mob. The client copy is only a display copy, so it does nothing for gameplay (inferred; not tested by hitting a mob and watching it for 3 minutes). It is almost certainly a bug (the check is the wrong way round). **Decision for the port: implement the intended rule on the server** (1 HP per `120 - 10 x stage` ticks after 140 ticks without being hit), or leave it out and say so. Tell the owner which; default in the port: server side, because that is what the code was written to do.

(ran + read) Zombie loose food: eating dropped food heals 4 HP, gives Strength I for 80 ticks and Speed II for 160 ticks (seen on zombies: speed 0.322, damage 9.2 or 13.8).

## End fight (for the End thread)

(read unless marked)

**Setup**
- Two dragons, 200 HP each (times the nite multiplier). Portal and the "dragon defeated" flag (stage 3) only after the **second** dragon is killed; the first kill only sets a flag. After the first kill the retarget timer is 15 ticks shorter.
- Crystals: Nightmare Mode does not change how many spawn. (ran) 16 crystals were seen within 48 blocks of a dragon in 3 minutes, at heights 70 to 100 (Y 70, 71, 72, 73, 74, 74, 75, 76, 80, 80, 84, 91, 91, 92, 99, 100) and random x/z (not a circle), 13 of them already at world generation and 3 more as farther chunks loaded. The count therefore grows with the area loaded (inferred: vanilla 1.6.4 End decorator puts one random obsidian spike with a crystal in about 1 of 5 End chunks; not verified). For the port: place a random spike per chunk with chance 0.2 until about 20, random height 70 to 100, any x/z on the island.
- Crystal rules: hitbox 1.8 x 3.2; a fire block under it; immune to explosions (no chain reaction); explodes (power 6, with fire) when a player comes within 2 blocks (1 if riding); **when a player destroys it (melee, arrow or thrown), lightning strikes the player's position** (not in the overworld, not with `noHit`, buffed difficulty only). Outside the End, crystals vanish after 3000 ticks unless riding.
- Lightning on a player: magic damage `2 x stage + rand(0..3) + 3`, no fire damage. Then Slowness `110 - 10s` ticks at level `max(10 - s/2 - stage, 0)`, Mining Fatigue `800 - 79s` ticks amplifier 3, Nausea and Blindness `260 - 25s` ticks amplifier 0, Weakness `800 - 75s` ticks amplifier 1. s = steel armor points: boots 1, leggings 3, chestplate 5, plate helmet or Ender Spectacles 1.
- Arena blocks `specialObsidian` and `cryingObsidian` cannot be broken by the dragon.

**Dragon behaviour**
- Targets: picks a random player half the time on each retarget (not if that player changed dimension in the last 600 ticks), else flies to a random point 70 to 120 high within 60 blocks of the center. Forces the target to the closest vulnerable player within 80 blocks whenever the force-timer (starts 50, then 30 + (3 to 16) x 3 ticks) runs out.
- **Fireball every 26 ticks** while its target is a player (25 ticks in buffed difficulty, 40 otherwise). (ran) Observed gaps 25 and 30 ticks (5 tick sampling). Large fireball explosion damage on a skeleton in the log: 6 (fire, projectile).
- **Rider on each fireball:** 20% Wither Skeleton (half have a stone sword), 20% invisible creeper (charged, see below), 10% Dire Wolf, 10% TNT with a 60 tick fuse, 3% Witch, 37% nothing. (ran) Seen: Wither Skeletons (32 HP, damage 6 or 10) and one TNT rider.
- **Charge:** starts only at the moment the attack timer equals 25, with a 1 in 20 chance, when not charging and the charge cooldown is over (starts 100 + rand(400), reset to 200 + rand(200) after a charge). Lasts until it is within about 2.2 blocks of the player or has overlapped the player's box for 12 ticks. While charging it takes damage from players and explosions only, is not interrupted, knocks back by 0.15 and breaks obsidian (as glass).
- **Damage cap:** a single hit above 20 counts as `20 + (damage - 20) / 6`. Head hits full, body parts `damage / 4 + 1`, explosions `/ 3`.
- On death: every Enderman within 200 x 150 x 200 blocks becomes a Shadow Zombie (HP 20 + 3 x rand(0..9)).
- (ran) 5 Wither Skeletons and 17 Creepers spawned in the End inside 3 minutes; Endermen: 116 (stage 2: 80 HP, damage 11, speed 0.38).

**Charged creepers (read).** In the End every creeper is charged when the difficulty buffs mobs and stage is 1 or more (the Nether too, any difficulty). Elsewhere charge chance `0.15 + 0.03 x (stage - 1)` at stage 1+.

**Wither skulls.** (read) Not found in the dragon code. The only skull throwers in the source are the Wither and the Bloodwither (and Wither Skeletons riding fireballs do not throw them). (ran) No skull appeared in the log. (unknown) The owner saw them: need a time or a screenshot.

**Darkness and the Ender Spectacles.** (read) Client only: in the End the fog is forced to black; with Night Vision active the End gets its own bright lightmap, everywhere else Night Vision is full bright. Night Vision (2 minutes) comes from golden apples and one food item (`ItemFoodMixin`, not read further). Ender Spectacles on the head: remove BTW gloom (`isInGloom` false), keep Endermen from auto-aggro in the End (without them or with any other helmet, every Enderman targets you in the End on buffed difficulty), +1 steel point against lightning, longer durability. (unknown) Whether the black End is BTW's own gloom or just fog: gloom is removed by the spectacles in source, so for the port treat "spectacles + night vision" as the owner described.

## Items the owner named

- **Ender Flesh** = `nmCharredFlesh`, Nightmare Mode item. Drops from Shadow Zombies during an eclipse (stage 3). New item, not in the port yet.
- **Ender Slag, Ocular of Ender, Ender Spectacles** are **base BTW CE items**, already in the port (`docs/features/items.tsv`: Ocular done, Ender Slag done, Spectacles needs-playtest). Nightmare Mode only changes how they are used: Ender Slag is a new fourth ingredient of the stoked-crucible Soulforged Steel recipe (iron ingot + coal dust + soul urn + ender slag); Ocular of Ender melts to 3 gold nuggets and Spectacles to 5 in a stoked crucible (old recipes removed); a priest trades an Ocular of Ender (`nmPriestOcular`, level 2); Spectacles rules as above.

## What is still missing, and the next in-game run

(unknown) eclipse column in real play, dragon damage to the player (body, charge, fireball explosion on a player), lightning damage and effects measured, the second-dragon kill sequence, Bloodwither damage numbers, Hell event. All can be read from the source, a run only confirms them. Run to do, in a new world with cheats:

```
/state 3
/nmrec snap 40
/event eclipse true
/nmrec summon Zombie 5
/nmrec summon Skeleton 3
/nmrec summon Creeper 3
/nmrec snap 40
/nmrec note eclipse on, mobs summoned
```
Then fight one dragon in the End and break one crystal with an arrow, then `/nmrec note crystal broken`. Zip the whole `nm-recorder` folder (every launch makes a new folder) and send it.
