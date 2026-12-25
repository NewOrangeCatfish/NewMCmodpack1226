# Underworld port (Nightmare Mode, branch uw-dev)

Owner decision (2026-12-25): port it now from the author's unreleased branch, with credit. See `CREDITS.md`. The honey ball stays unavailable.

Source: `uw-dev` commit 16ca62ff of elmi2305's Nightmare Mode (MIT). On the released 1.1.6 the Underworld cannot be entered.

## Plan
1. Dimension, ground, altar ritual, rift both ways. (done)
2. Biomes, caves, ravines, plants, trees, structures, loot. (done)
3. Mobs and bosses.
4. Ores and items, then sanity and the sky.

## Slice 1
- How to get in (Nightmare on): craft a Portal Core (4 obsidian shards, 4 soulforged steel, 1 Nether star), set it on the steel altar under open sky, use a Wither soul on its top, survive the storm and three mob waves (65 seconds). A rift opens above the core. Walking into it leads to `btcf:underworld`, and a second rift leads back.
- Ground: Blightlands only, with our own noise settings.
- (ran) Build, 611 JUnit tests, 1185 GameTests, `check_obtainable` (btcf alone) and the `--check` tools pass.
- (ran) Seen in a real client: the ground, the altar, the storm and rift particles, arrival and the landing pad.
- (unknown) Not checked with Create, Mekanism, Tinkers and Ice and Fire loaded. Not played by hand.

## Slice 2 (biomes, plants, trees, structures)
- Five biomes with their own ground, plants and trees, caves and ravines, water and lava lakes.
- Ribcages on the highlands and giant mushrooms in the flower fields, with the source's spacing. The mushroom holds five blood chests with loot, 14 pig spawners (a 1.6 spawner that is never told what to hold makes pigs), and rooms of machines.
- Unstable mushroom innards look like ordinary ones and blow up when dug, as in the source.
- Three loot items are not in the mod yet, so the chests do not give them: Mycelial Core, Clarity Draught, Blood Moon Bottle. The Disenchantment Table is not in the mod either, so its two places are empty.
- The mushroom blocks drop nothing: they need the tungsten tool of slice 4. The mushroom bookshelf cannot be broken.
- Ribcages and mushrooms only appear in land generated after this change.
- (ran) Build, 615 JUnit tests, 1203 GameTests, `check_obtainable` (btcf alone), the `--check` tools and the client start check pass.
- (unknown) Not checked with the big mods loaded. Not played by hand.

## Fixes from the bug hunt
- Coming back to an end of a rift that had been unloaded could add a second rift there. Now a twin is made on the first crossing, or when it is seen to be missing.
- A ritual resumed before its mobs were loaded counted them as dead. It now waits for them.
- (ran) Both were reproduced by a test that fails without the fix.
- The ritual test that left Nightmare's world stage empty, which could break later tests in a filtered run, is fixed.

## Choices that differ from the source
- Terrain roughness is 4, the source profile says 8. Its noise is different, so the numbers do not map one to one. (inferred)
- Sky colour 0x141419 is our own pick.
- Terrain shape and the biome bands are our own design; void stone and hellstone take 25 hardness. (inferred)
- A structure sits on the height of its middle point; the source takes the middle value of five points.
- Candle colours and counts, vase colours and machine facings in the mushroom are picked once, so every mushroom has the same ones.
- The quartz pieces in the mushroom are a bench and a top moulding; their 1.6 block numbers leave the exact shape open. (inferred)
- Underrock and Understone drop nothing: the tool that harvests them comes in slice 4.

## Left out on purpose
- No recipes for the titanium and tungsten tools and armour until the owner decides (they would sit beside Tinkers).
- The honey slime will have no spawn, as in the source, so there is no honey ball.

No Tinkers, Create, Mekanism or Ice and Fire gate changes.
