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

## Still open (nm rows left `wip` in `docs/features/nightmare.tsv`)
Each row's note says what is missing: Blood Moon spawn-anywhere and block breaking (nm015), eclipse daylight spawns (nm018), shadow and blood zombie extras (nm022, nm023), Merchant 5th level trades (nm024), Mush Worm cloud (nm043), witch throwing (nm055), enderman teleport (nm056), ghast distance and overworld spawns (nm057), Wither teleport and block breaking (nm059). Creeper skins for Obsidian, Nitro, Lightning, Gel and Dung are still vanilla.

## Questions for the owner
1. Obsidian Fish and Mush Worm speed (nm040, nm043) is copied raw from 1.6.4, so they are likely too fast. a) Scale against the silverfish (about 0.21 and 0.17, inferred). b) Keep 0.5 and 0.4. Recommendation: a.
2. In the add-on, standing within 7 blocks of a calm enderman gives slowness, weakness, mining fatigue and blindness (nm056). a) Port it. b) Skip it. Recommendation: a.
