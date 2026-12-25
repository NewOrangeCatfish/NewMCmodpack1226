# Thread: Nightmare mobs, AI, spawning, bosses and events (item 2 of the finish-everything order, first half)

Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.
Numbers come from the Nightmare Mode CE source (MIT), read in a clone outside this repo. The code is new.

## Built (ran: `gradlew build`, 584 JUnit, 981 GameTests, four `--check` tools)
- Squids and witches (nm054, nm055).
- Eclipse drops, missing Blood Moon orbs, zombie gear kept when a zombie sinks into a skeleton.
- Random Events: Slime Rain, Jelly Slimes, Great Harvest, Spider Rain (nm013).
- Skeletons: fire rate and bow range by stage, jump shot, bow hit, Blood Moon volley. Spiders: fireballs. Ghasts: fire rate, reflected fireball 5 damage. Creeper Ghast dive. Eclipsed piglin notice range. Wither kills golems that hunt players.
- Hell swaps and piglin hunting now run in the Nether too, as the add-on does.
- One in ten overworld creepers charged by chance is named Terrence (the achievement thread looks for that name).
- Folded the items/M.E.A. thread's row changes into `nightmare.tsv`.

## Test notes
- New batches change the order GameTests run in, which showed a leaked Wither flag (fixed on dev with `WitherFlag`).
- One spawned spider in six is swapped for a jungle spider. Tests that keep the mob they spawned now switch the swap off (ran: 19 of 120 swapped with it on, 0 with it off).
- `verifyMixinJar` now accepts a mixin that names its target class as a string (class names are not remapped).

## Never seen on a real client
Slime rain, all new attacks in real play, variant skins.

## Second batch (ran: `gradlew build`, 591 JUnit, 998 GameTests, four `--check` tools)
- Blood Moon and eclipse spawning: any light, any block, daytime in an eclipse, despawn of monsters nobody is near.
- Zombies break walls on a Blood Moon or with a pickaxe, with a speed build-up. Long weapons reach further. Zombies and skeletons strike again after 13 to 7 ticks.
- Witch, creeper, ghast (overworld spawns too), Wither, Shadow Zombie, Blood Zombie, Mush Worm, enderman aura, charged creeper drops.
- Obsidian Fish and Mush Worm speed: source 0.5 and 0.4 scaled from the 1.6.4 silverfish (0.6, read from the jar) to today's 0.25.
- Fixed: an eclipsed creeper lit by hand would have blown up over and over after surviving.

## Still open
- nm018: creeper pig jump, and the eclipse drops whose items do not exist (creeper chop, water and shadow rod, blood milk, calamari, magic arrow).
- nm024: the Merchant's 5th level trades have no price in the source.

## Questions for the owner
1. Merchant 5th level trades (nm024): the source gives no price. a) Leave them out. b) You give prices. Recommendation: a.

## Third batch (eclipse animals, blazes, items)

Built from the Nightmare Mode source (ran: build, 602 JUnit, 1095 GameTests, all --check tools).

- Eclipsed animals: pigs chase, leap and explode; sheep headbutt; chickens shoot lightning at their attacker and can be ridden and flown.
- Silverfish bites slow and can poison or wither. Eclipsed slimes split when they jump. Eclipsed zombies you kill can burst into silverfish or jungle spiders.
- Blazes get variants: in an eclipse half are water blazes; otherwise half are invisible shadow blazes that do not shoot.
- New items: calamari (raw, roast, fried), blood milk, creeper chop, magic arrow. Their recipes are Nightmare-only. Five achievements now unlock.
- Fixed: the Bloodwither "boss is active" flag was shared between worlds and tests; Blood Moon despawning removed shulkers and wardens. Both have tests.
- Not tested: the look and feel of all of it in a real client. No new renderers or client mixins.

Questions (my pick is used until you decide):

1. nm024: the Nightmare Merchant's special level 5 trades have no price in the source. a) Leave them out (pick). b) You give prices.
2. Invisible shadow blazes and splitting slimes are source behaviour but in no row. a) Keep (pick). b) Turn them off.
