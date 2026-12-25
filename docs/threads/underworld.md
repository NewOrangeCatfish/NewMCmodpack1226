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

## Slice 3a: flower mobs, blight grub, spawning
- New: Flower Zombie (burrows, calls up baby zombies, weakens), Flower Skeleton (spore arrows), Flower Creeper (slow fuse, small blast, pollen cloud), Blight Grub, Pollen Cloud, grub meat (raw and cooked), bloom pollen, four spawn eggs. Mush Worm now leaves a cloud and spawns in the flower fields.
- Every biome has the source's spawn list, except Void Squid (slice 3b). Void Slime and Honey Slime are never spawned in the source either.
- Half of a flower mob's hit on a player goes past armour.
- Choices (inferred): under grass lets animals spawn (the source lists them but its own animal rule needs grass); a burrower stays put when the ground beside the player is more than 5 blocks above or below; the grub's three back plates are hidden (the source skin has nothing see-through, so they drew as slabs).
- Art: the flower mobs wear vanilla skins with our own vines and blossoms; the three item pictures are ours; the grub skin is the source's (MIT).
- Not done yet: lucid fruit drop from the Mush Worm (slice 4).
- Checked: 617 JUnit, 1234 GameTests, obtainability, the five --check tools, looks in a real client. Not played by hand, not tried with the big mods.

## Slice 3b: Void Squid
- Spawns in the Shadow Realm, up to 100 blocks above the ground. Swims through the air, hunts players only, pulls them in with its tentacle and climbs on their head (the hunting and head riding of this mod's other squids).
- Health 25, then 20 x (stage + 1), times the Buffed Squids bonus. 60 - 10 x stage ticks between tentacle strikes. Drops as the source: ink, void sack 1 in 4, blood orbs on a blood moon, darksun on an eclipse.
- The player carrying one can hit it (BTW allows that; vanilla would not).
- Its skin is our own drawing: the source's is a recolour of Mojang's squid.
- Older squid test fixed: it searched 16 blocks and once found a wolf in the next test area; it now searches 6.
- Checked: 620 JUnit, 1248 GameTests, obtainability, the --check tools, and a real client (it swims, and it got onto a survival player's head). The tentacle arm was not caught on a picture. Not played by hand, not tried with the big mods.

## Slice 3c: the Awakened Wither

- (read) Source: `EntityAwakenedWither`, `UrnEntityMixin`, `EntityWitherSkullMixin` on `uw-dev`.
- Built: nightmare-mode boss `btcf:nm_awakened_wither` (400 health, two phases) and its drop `btcf:nm_awakened_star`.
- Raised like the Wither: three infused skulls in a row on void stone in the Shadow Realm, then a soul urn. The skulls can be set straight on the ground.
- Phase 1: ten second intro, then six attacks' worth of picks (skull rain, barrage, teleport strike, summoned mobs). Phase 2 adds a launch and a blinding barrage, and every player in the Underworld loses 1 maximum health every 15 seconds until death.
- It does not count as a Wither: no world progress, no "summon wither" advancement, none of Nightmare's or Cancer Mode's Wither rules. M.E.A.'s Wither changes still apply to it, as they do to the Blood Wither.
- Not ported: the fear meter, its music, the screen effect. The source has no text for its messages, so those lines are ours.
- The awakened star has no use yet (same as the source).
- (ran) 1254 GameTests and 620 JUnit tests pass; seen in a real client (intro, awake, the star).
- (unknown) Not fought by hand; not tried with Create, Mekanism, Tinkers or Ice and Fire.

## Part 4: ores, materials and sanity

- (read) Source: `BiomeUnderworldDecorator`, `UnderforgeRecipeManager`, `NMSanityUtils`, the drop mixins and the item classes on `uw-dev`.
- Built: titanium and tungsten ore, raw titanium, the creature drops by biome, lucid bloom seeds and petals, lucid fruit, clarity draught, both hearts, mycelial core, bloom resin, the Underworld soul torch, mushroom loot (adds mycelial core, clarity draught, Crimson Bottle), and the sanity meter with its drain, damage and bar. Sky was already done in part 1.
- Titanium ore needs a Refined Pickaxe or Mattock. Tungsten ore cannot be mined, as in the source.
- Left out because the source cannot make them either: its Underforge has no recipe, so titanium and tungsten ingots, plates, tools, armour, the tungsten lens and the soul lantern are not ported.
- Not ported: the sanity armour bonus (no such armour), the Underworld advancements, the fear meter.
- Picks: sanity refills on death, the hearts' extra capacity stays.
- Textures are ours (`tools/gen_underworld_art.py`); the source's were recoloured Minecraft art.
- (ran) 1262 GameTests and 621 JUnit tests pass; items, ores, torches and the bar seen in a real client.
- (unknown) Not played by hand; not tried with Create, Mekanism, Tinkers or Ice and Fire. The network protocol number went up, so old clients cannot join a new server.
