# NIGHTMARE_DATA: numbers and rules for the Nightmare port

Sources, with tags. (ran) = measured in the owner's game by `tools/nm-recorder` (two logs of 2026-12-19: run A, 528 s, one world with both dragons killed and a real eclipse; run B, 103 s, `/state 3` then `/event eclipse true` and summoned mobs). (read) = read from the Nightmare Mode v1.1.6 source (MIT, `elmi2305/Nightmare-Mode-CE-3.x`, gitignored clone in `work/nm-src`). (inferred) = reasoning. (unknown) = not checked.

The owner's install: BTW CE 3.1.1, Nightmare Mode v1.1.6, Less Grind 1.0.2, Master Of Time 1.6.0, Nightmare Stat Recorder 0.1.0 (ran: title screen and chat in the screenshot). The v1.1.6 source clone is the same version, so it answers most of the open questions. Less Grind and Master Of Time were not read.

## What the recorder logs cover

- (ran) **Run A** (`20261219-232713`): 5535 lines, 528 s. Day 1 to day 3. World state 0, then 2 (tick 1520), then both dragons killed (t 295 s and 321 s), state 3 at world time 23600, **eclipse on at world time 23640** (day 2, even day, matches the source rule) and off at 66010 (day 3). 20 achievement unlocks, 45 hits on dragons, 2147 mob rows.
- (ran) **Run B** (`20261219-234552`): 1767 lines, 103 s. `/state 3` at tick 180, eclipse flag at tick 500, summoned 5 Zombie, 3 Skeleton, 3 Creeper, then a note. 358 mob spawns, 29 `manual` snapshots.
- (ran) All five hooks attached in both runs. Player took no damage in either run (no damage line has the player as victim), so there is no data on dragon, lightning or fireball damage **to the player**. No Blood Moon and no Hell event in either run.
- What this means: the eclipse column below is now measured. Dragon HP, arrow damage, crystal healing and the dragon-death sequence are measured. Lightning on crystal break, damage to the player and the Bloodwither are still source-only.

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

**Measured, stage 3 normal vs eclipse (ran, runs A and B, overworld, spawned mobs only).** The eclipse flag is true for the whole eclipse; mobs spawned before it that are still around get their stats changed in place (a mob row with `reason: changed`).

| Mob | Stage 3, no eclipse | Stage 3, eclipse | Matches source? |
|---|---|---|---|
| Zombie | HP 38, damage 4 (6 with armor/food buff), armor 5 to 9 | HP **58** (+20), damage 4 to 8, armor 7 to 12 | yes (+20 HP) |
| Skeleton | HP 36 or 37 (damage 7 or 11), 48 to 52 for variants | HP **51 or 52** (+15), damage 8 or 12 | yes (+15 HP) |
| Spider | HP 34, damage 10, speed 0.85 | HP **54** (+20), damage **11** (+1), speed **0.9** | yes |
| Creeper | HP 38, speed 0.28 or 0.336 | HP **58** (+20), speed 0.38 or 0.456 | yes (speed +0.1 and +0.12, so the 0.28 base stays and the potion factor scales) |
| Fire Creeper (NM) | HP 38, speed 0.29 or 0.348 | HP **58** | yes (+20) |
| Obsidian Creeper (NM) | HP 42, armor 12 | HP **62**, armor 12 | yes (+20) |
| Enderman | HP 100, damage 13, speed 0.38 | speed **0.45** (+0.07), HP and damage unchanged | yes |
| Shadow Zombie (NM) | HP 41, damage 10, armor 4 | same (no eclipse change) | n/a |
| Squid | HP 36 or 48 | HP **48** | partly (see source: squid are flying and bigger) |
| Ghast | n/a | HP 44 | n/a |
| Chicken | HP 10 | HP **40** (x4) | yes |
| Cow | HP 30 | HP **75** (x2.5) | yes |
| Pig | HP 25 | HP **60** (x2.4) | yes |
| Sheep | HP 23 | HP **57.5** (x2.5) | yes |
| Horse | HP 24, speed 0.225 | HP **36** (x1.5), speed **0.4** | yes |
| Bat, Wolf | 6, 20 | unchanged | yes |

- (ran) A mob that was eclipsed keeps its numbers after the eclipse ends only if it carries the marker. In run A the chickens, cows, pigs and sheep went back down (60 to 25, 75 to 30, 57.5 to 23, 40 to 10) when the flag turned off at world time 66010, so **animal numbers follow the flag, not a marker**.
- (ran) Zombies that ate loose food during the eclipse reached damage 9.2 and 41.4 (Shadow Zombie variant had 18 before), speed 0.322. That is the food buff (Strength, Speed), not the eclipse itself.
- (ran) Monster HP stage numbers (stage 2): Zombie 32, Skeleton 30, Spider 27, Creeper 32, Enderman 80 HP damage 11, Shadow Zombie 36 HP. Stage 3 adds 6 (zombie, creeper) and 7 (skeleton, spider), 20 to the Enderman (100, damage 13). Matches `HP = base + stage x step`.
- (ran) Mob counts: 188 Squids in one eclipse window (all HP 48), so squids spawn far more often during an eclipse, as the source says.
- (unknown) Witch, Blaze, Pig Zombie, Slime eclipse numbers: none spawned in the logs.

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

(ran) Unlocks seen and what fired them (every unlock appears 2 to 3 times in the log: client and server thread; count once). Time is seconds into run A.
- 90 s "The All Seeing Eye": ItemEvent, a trade for Eyes of Ender (data: the item stack).
- 121 s "The End?": DimensionTravelEvent, data Integer 1 (the End).
- 125 s "That Was The Easy Part?" (Enter Hardmode): MiscPlayerEvent, fires when stage 2 is reached.
- 129 s "Greed": MiscPlayerEvent.
- 171 s "Head In The Clouds": SkybaseScoreEvent.
- 198 s "There Will Be Bloodshed!": ItemEvent, craft a Blood Sword (`item.nmBloodSword`).
- 200 s "Absolute Cinema": ItemEvent, craft the rifle (`item.nmRifle`).
- 333 s "Free the End": `BTWAchievementEvents$EnderDragonKilledEvent`, fires 12 s after the **second** dragon's death (321 s), at world time 23645, day 2, stage 3.
- 352 s "And So It Begins...": TimeEvent.
- 364 s "Slaughter Under the Dark Sun": EntityKilledEvent (kill an animal in an eclipse).
- 423 s "Eldritch Horrors": ItemEvent with 1 x `item.nmVoidSack` (the Eclipse Squid drop).
- 428 s "No More Punching": ItemEvent with a log.
- 444 s "Eclipse Conqueror": `NMAchievementEvents$EclipseEvent`, data Boolean false = fires when the eclipse ends (world time 66010).
- 465 s "Now That's Just Unnecessary": DamageSourceEvent (hit by a skeleton's flaming arrow).

## Q5 Mob health regen

(read) `EntityMobMixin.manageHealingOverTime` runs at the end of the mob living update and heals 1 HP every `120 - 10 x stage` ticks (age based), if the last hit was more than 140 ticks ago, but only inside `if (worldObj.isRemote)`.

(ran, run A, 7389 heal calls, regen log sample) **Hostile mobs heal only on the client copy; animals heal on the server.**
- Client only (never server): Enderman 1187 calls, Shadow Zombie 611, Skeleton 595, Creeper 343, Fire Creeper 135, Spider 93, Zombie 53, Obsidian Creeper 18, Jungle Spider 8. Each call heals exactly 1.0 HP, 100 ticks apart at stage 2.
- Server side: Pig 1361, Chicken 1157, Sheep 917, Cow 489, Wolf 380 calls of 1.0 HP (animals have their own regen that runs on the server), and Zombie 34 calls of 4.0 HP and Shadow Zombie 2 calls of 4.0 (loose food), Witch 2 calls of 6.0 (potion), Horse 4.

Result: the NM hostile-mob regen rule never runs on the real (server) mob, only on the display copy. That is a bug in the source (the check is the wrong way round). **Decision for the port: implement the intended rule on the server** (1 HP per `120 - 10 x stage` ticks after 140 ticks without being hit). It does not change a fight in 3 minutes, but it matters for mobs left alone for a day.

(ran + read) Zombie loose food: eating dropped food heals 4 HP, gives Strength I for 80 ticks and Speed II for 160 ticks (seen on zombies: speed 0.322, damage 9.2 or 13.8).

## End fight (for the End thread)

(read unless marked)

**Setup**
- Two dragons, 200 HP each (times the nite multiplier). Portal and the "dragon defeated" flag (stage 3) only after the **second** dragon is killed; the first kill only sets a flag. After the first kill the retarget timer is 15 ticks shorter.
- Crystals: Nightmare Mode does not change how many spawn. (ran, run A) 22 crystal entities were logged: **18 within about 110 blocks of the dragons**, y 70 to 100, random x/z (not a circle): (-30,80,-8), (-10,72,-30), (-20,74,-20), (4,92,-20), (22,76,-6), (14,71,-50), (-44,80,10), (-50,73,64), (72,91,8), (72,91,-22), (16,75,-58), (50,74,72), (64,70,46) at world generation, then (-74,99,32), (-62,100,40), (-96,84,38), (-104,70,12), (-94,86,-26) when farther chunks loaded. 4 more at y 13 to 23 are far out on the island edge (-78,23,182), (-86,13,248), (4026,20,1794), (4066,18,1874). So the count grows with the area loaded: the owner's "about 20" is right and there is no fixed ring. For the port: spawn a random spike per chunk with chance 0.2 until 20 in a 120-block area, random height 70 to 100, any x/z on the island.
- (ran) Crystals heal the dragon: 188 to 189 and 155.25 to 167.25 (+12 in 8 s) while its crystals were alive, about 1 HP every 10 ticks per beam, as in vanilla.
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
- (ran) **Both dragons spawn together** at t 124 s (ids 4446 and 4454, at (0,118,4) and (3,73,-3)), both 200 HP, flying independent paths (positions up to 100 blocks apart). Total fight 124 s to 321 s: **the owner killed the first at 295 s and the second at 321 s**, the second dragon had been left alone in the meantime and healed from crystals.
- (ran) Damage the dragons took, 45 hits: arrows (`fcInfiniteArrow`) 12.0 to 12.5 per hit and 24.2 to 24.3 for a full-power hit, plus 0.17 to 0.5 scraps (the body-part divide), explosions 10.0 (twice per dragon, TNT riders) and 1.5. A dragon with 200 HP died in about 17 arrow hits inside 10 s.
- (ran) Dragon fireballs hit Skeletons 23 times for 6.0 each (fire, projectile) and a Creeper once; one TNT rider lit at the fireball hit (fuse 60); 129 arrow entities and 88 fireballs were in the world in 8.7 minutes.
- (ran) **Dragon death makes Shadow Zombies:** 93 Shadow Zombies appear within 10 s after the first dragon died (t 300 to 309 s), 10 more after the second (330 s); Enderman spawns stop at the same moment. Matches the source rule (each death converts nearby Endermen).
- (ran) The End held 301 Endermen spawns (HP 80 at stage 2, 100 at stage 3), 36 Creepers (HP 32), 23 Skeletons, 5 Dire Wolves, and Wither Skeletons riding fireballs.
- (ran) 5 Wither Skeletons and 17 Creepers spawned in the End inside 3 minutes; Endermen: 116 (stage 2: 80 HP, damage 11, speed 0.38).

**Charged creepers (read).** In the End every creeper is charged when the difficulty buffs mobs and stage is 1 or more (the Nether too, any difficulty). Elsewhere charge chance `0.15 + 0.03 x (stage - 1)` at stage 1+.

**Wither skulls.** (read) Not found in the dragon code. The only skull throwers in the source are the Wither and the Bloodwither (and Wither Skeletons riding fireballs do not throw them). (ran) No skull appeared in the log. (unknown) The owner saw them: need a time or a screenshot.

**Darkness and the Ender Spectacles.** (read) Client only: in the End the fog is forced to black; with Night Vision active the End gets its own bright lightmap, everywhere else Night Vision is full bright. Night Vision (2 minutes) comes from golden apples and one food item (`ItemFoodMixin`, not read further). Ender Spectacles on the head: remove BTW gloom (`isInGloom` false), keep Endermen from auto-aggro in the End (without them or with any other helmet, every Enderman targets you in the End on buffed difficulty), +1 steel point against lightning, longer durability. (unknown) Whether the black End is BTW's own gloom or just fog: gloom is removed by the spectacles in source, so for the port treat "spectacles + night vision" as the owner described.

## Items the owner named

- **Ender Flesh** = `nmCharredFlesh`, Nightmare Mode item. Drops from Shadow Zombies during an eclipse (stage 3). New item, not in the port yet.
- **Ender Slag, Ocular of Ender, Ender Spectacles** are **base BTW CE items**, already in the port (`docs/features/items.tsv`: Ocular done, Ender Slag done, Spectacles needs-playtest). Nightmare Mode only changes how they are used: Ender Slag is a new fourth ingredient of the stoked-crucible Soulforged Steel recipe (iron ingot + coal dust + soul urn + ender slag); Ocular of Ender melts to 3 gold nuggets and Spectacles to 5 in a stoked crucible (old recipes removed); a priest trades an Ocular of Ender (`nmPriestOcular`, level 2); Spectacles rules as above.

## What is still missing, and the next in-game run

(unknown) Everything about damage **to the player**: dragon body hit, charge, fireball explosion, lightning from a broken crystal and its status effects. The recorder logs every mob, fireball or lightning hit on a player (read: `Recorder.onDamage`), and none came, so the player was probably in creative mode or never hit (inferred). Play in survival for the next run. Also the Hell event, the Bloodwither numbers and wither skulls in the End. Next run, in the same world, with the recorder on:

```
/nmrec note about to break crystal
```
Then break one crystal with an arrow and one by hand, get hit once by a dragon fireball and once by the charge, wait for `/event hell true` or run `/day 100` then `/night` if the command exists, then `/nmrec summon NmBloodWither 1` and fight it for a minute. Then `/nmrec note done`. Zip the whole `nm-recorder` folder (every launch makes a new folder) and send it. 
