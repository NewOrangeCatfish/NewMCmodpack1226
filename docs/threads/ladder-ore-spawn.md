# Thread: how often the ladder ores should spawn (branch `claude/project-thread-7w2mbd`)

Test branch for the proposed pickaxe ladder. **Not to be merged into `dev`**: the ladder is not approved. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Verdict

Every new ore can be met after about 200 to 300 blocks of tunnel, and one vein gives the 2 ore blocks for a head 95 to 98 times in 100. That is less digging than gold or diamond. The new ores do not crowd out the old ones (ran).

## Numbers to use

Each is a normal `minecraft:ore` feature, uniform height, no discard on air exposure.

| Ore | `size` | tries per chunk | y | blocks per vein (mean) | vein has 2+ | dug per 2+ vein | best y (ran) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| tin | use Mekanism's, add none | | -23 to 63 | 4.8 | 92 % | 108 | about 20 |
| manganese | 8 | 3 | -58 to -40 | 5.5 | 98 % | 208 | -53 |
| deep iron | 7 | 4 | -40 to -16 | 4.7 | 98 % (92 % have 3+) | 215 | -21 |
| mithril | 8 | 2 | -58 to -40 | 5.3 | 97 % | 310 | -53 |
| ardite (Nether) | 7 | 7 | 10 to 58 | 4.5 | 95 % | 234 | anywhere 10 to 50 |
| adamantium (Nether) | 6 | 3 | 8 to 24 | 3.9 | 97 % | 209 | 13 |
| ancient debris, extra feature (optional) | 4 | 1 | 8 to 24 | vanilla + extra: 1.9 | 57 % | 567 (was 1216) | 14 |

Unchanged: copper, iron, gold (vanilla), cobalt (Tinkers).

For comparison, existing ores on the same terrain, dug per 2+ vein (ran): iron 122, redstone 142, cobalt 188, copper 239, lead 308, zinc 345, diamond 368, lapis 389, gold 400.

## Chores and "too common"

- **Ancient debris is the one chore.** 1.4 blocks per chunk; about 750 blocks of netherrack for the 2 debris of a netherite head. With the extra feature it is about 370. Netherrack is quick to mine, and the extra also makes netherite armour cheaper. Recommended: add the extra.
- **Ardite at all heights is a chore** (first try, y 10 to 117: 765 blocks per vein). Keep it at y 10 to 58.
- **Nothing new is far too common.** Mekanism tin is very common (84 blocks per chunk, more than iron), which suits a metal that is only half of bronze.
- **Mithril is the scarcest new ore** on purpose, still under diamond.
- Open in caves: manganese 0.17, mithril 0.12, deep iron 0.32, ardite 0.31 veins per chunk. Adamantium is never open and 11 % of its veins touch lava.

## Crowding (same seed, with and without the new ores, ran)

Every existing ore changed by less than 1 % (coal 0.6 %, all others 0.3 % or less), except ancient debris, which the extra feature raises from 1.4 to 3.06 blocks per chunk. Ore features only replace plain rock and the new ones run after the vanilla ones.

## Found on the way (for other threads)

- **Tin already exists.** Mekanism generates tin in the overworld (ran). A second tin of our own would be a duplicate. The mod without Mekanism has no tin.
- **Nightmare "Steel Ore" skips the whole ladder.** `btcf:nm_steel_ore` and its exposed variant (y -53 to -22) drop 5 to 9 soulforged steel nuggets, and 9 nuggets craft an ingot (read). The pack turns Nightmare on (`tools/modpack/btcf-server.toml`). It needs a diamond-level tool today.

## How it was measured

- Real 1.20.1 terrain in the headless GameTest server: a test dimension with the vanilla overworld generator, and the vanilla Nether. All four mods loaded. 768 chunks per dimension in 12 areas. Seeds 1218 and 77 (manganese, deep iron, mithril, ardite, adamantium held on both, within 3 %). No EULA.
- New ores were marker blocks placed by ordinary ore features, so no blocks, art or loot were added.
- "Dug per find" is a model: a straight 1 wide, 2 high tunnel at the best height, seeing its own blocks and the six that touch floor, roof and walls. It counts solid blocks per new vein.
- Rerun: `tools/ore_probe/run.sh base all` or `ladder all`, then `tools/ore_probe/analyze.py build/ore_probe/<mode>` (needs numpy and scipy). Numbers are in `tools/ore_probe/ores.json`.

## Not tested (unknown)

- Nobody played it. Real digging with caves, branch mines or the vein hammer is not modelled.
- Ore yield: assumed 1 ore block gives at least 1 ingot. Drops, tool levels, heat and recipes belong to other threads.
- Deep-layer ore textures (the new ores need a variant or a texture that fits the third rock).
- The seed 77 run used a larger debris extra (3 tries); the final extra (1 try) ran on seed 1218 only.
- The full GameTest suite and the `--check` tools were not run: this branch is not for merging.
- New ores appear only in newly generated chunks.
