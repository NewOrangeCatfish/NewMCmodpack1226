# Underworld port (Nightmare Mode, branch uw-dev)

Owner decision (2026-12-25): port it now from the author's unreleased branch, with credit. See `CREDITS.md`. The honey ball stays unavailable.

Source: `uw-dev` commit 16ca62ff of elmi2305's Nightmare Mode (MIT). On the released 1.1.6 the Underworld cannot be entered.

## Plan
1. Dimension, ground, altar ritual, rift both ways. (done)
2. Biomes, caves, ravines, plants, trees, structures, loot.
3. Mobs and bosses.
4. Ores and items, then sanity and the sky.

## Slice 1
- How to get in (Nightmare on): craft a Portal Core (4 obsidian shards, 4 soulforged steel, 1 Nether star), set it on the steel altar under open sky, use a Wither soul on its top, survive the storm and three mob waves (65 seconds). A rift opens above the core. Walking into it leads to `btcf:underworld`, and a second rift leads back.
- Ground: Blightlands only, with our own noise settings.
- (ran) Build, 611 JUnit tests, 1185 GameTests, `check_obtainable` (btcf alone) and the `--check` tools pass.
- (ran) Seen in a real client: the ground, the altar, the storm and rift particles, arrival and the landing pad.
- (unknown) Not checked with Create, Mekanism, Tinkers and Ice and Fire loaded. Not played by hand.

## Choices that differ from the source
- Terrain roughness is 4, the source profile says 8. Its noise is different, so the numbers do not map one to one. (inferred)
- Sky colour 0x141419 is our own pick.
- Underrock and Understone drop nothing: the tool that harvests them comes in slice 4.

## Left out on purpose
- No recipes for the titanium and tungsten tools and armour until the owner decides (they would sit beside Tinkers).
- The honey slime will have no spawn, as in the source, so there is no honey ball.

No Tinkers, Create, Mekanism or Ice and Fire gate changes.
