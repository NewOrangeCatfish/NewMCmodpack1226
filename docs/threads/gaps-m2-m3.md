# Gaps thread: Getting Started (M2) and Iron Age (M3)

Branch `claude/project-thread-eycs9h`, small PRs into `dev`. Rows owned by the block drops thread (saplings, ladders, log changes, weeds, planters, grazing, hemp, shears, farming, drops) are skipped on purpose.

## PR 1: primitive tools (Getting Started)

- `item/ClubItem`: wooden club (+1 damage, 10 uses) and bone club (+3, 20 uses). A hit costs 1 durability, breaking a block with hardness above 0 costs 2 (read: BTW CE ClubItem; damage is added to the 1 of a bare hand (inferred)).
- `item/FireStarterItem` + `item/FireStarterChance`: fire plough and bow drill. Chance starts at -0.1, rises 0.001 (plough) or 0.004 (drill) per use up to 0.1, decays 2.5E-4 per tick after 40 idle ticks, resets after a successful light (read: FireStarterItemPrimitive). Costs 1 durability and hunger (0.05 plough, 0.025 drill, times the difficulty's intensive-action multiplier). Lights the BTW campfire (level 0) and the brick oven when it has fuel. Not ported: scaring nearby animals, lighting torches and candles (those blocks are not lightable yet).
- `item/PrimitiveItems.init()` installs the item overrides; `tools/audit_features.py` lists files in `PORTED_ITEM_FILES`, items overridden there count as `done`.
- Advancement item ids: `unlit_campfire`, `idle_loose_oven`, `wind_mill`, `wind_mill_blade`, `chest` now point at `btcf:campfire`, `btcf:loose_oven`, `btcf:windmill`, `btcf:sail`, `minecraft:chest` (`tools/advancement_ids.json`). Achievements craft_campfire, craft_oven, craft_sail, craft_windmill, craft_chest can unlock now. Regenerated five stale advancement files from dev.
- Tests (ran): `FireStarterChanceTest` 6 JUnit, `PrimitiveGameTests` 6 GameTests (club stats, club durability costs, plough lights campfire, fresh drill never lights in 10 tries, stone is ignored, oven needs fuel). Full run: 212 JUnit, 219 GameTests passed.
- Needs a playtest: item models (handheld), sounds and particles of the fire starters.

## PR 2: sun-baked bricks (Getting Started: craft_wet_bricks, dry_bricks)

- New package `brick`. `placed_unfired_crude_brick` and `placed_brick` are now external blocks (`EXTERNAL_BLOCKS` in `tools/gen_registry.py`, owner `brick`), registered by `BrickRegistry` with their own classes, block entity, models, block states and loot tables (`tools/gen_brick_assets.py`, needs `work/`, copies BTW CE textures, credit in `docs/assets-register.tsv`).
- `CrudeBrickBlock` + `CrudeBrickBlockEntity` (read: BTW CE UnfiredBrickBlock and UnfiredBrickTileEntity): needs a sturdy floor (not leaves); counts one per tick of full sky light (sky light minus the night, rain and thunder darkening is 15) with no snow layer on top; 11900 ticks and it becomes `placed_brick`; when not sunny, rain on it removes 10 per tick; drying stage 0 to 7 shown as an overlay texture; walking creatures (not bats) crush it when the difficulty parameter `ShouldCrudeClayBricksBeTrampled` is on; drops a clay ball.
- `FiredBrickBlock`: drops a brick, needs a sturdy floor. `BrickPlacement` lets the vanilla brick item place it (BTW BrickItem); it skips blocks that react to a right click (hand-made list) unless the player sneaks.
- `unfired_crude_brick` item places the crude brick block (item override).
- Inferred, not read: which way a brick lies when placed on a top face (we use the player's looking axis; BTW's exact rule is unknown). Not done: the kiln check for a placed brick above a kiln (the kiln thread's recipes handle `unfired_crude_brick_placed`, a different block), unfired nether brick, pottery.
- Tests (ran): `BrickRulesTest` 3 JUnit, `BrickGameTests` 7 GameTests (drying and bake, shade, stone roof is not sunny, no floor drops clay and brick, trampling follows the mode, item places the block, brick item placement, axis from a side click). 235 JUnit, 330 GameTests passed. The brick GameTests run in their own batch (`batch = "brick"`): without it the blocks and animals they place in a neighbouring structure broke three other tests that look far (squid target scan 16 blocks, witch rule, lens beam 128 blocks) (ran). Other threads: if a far-looking test fails only after you add tests, give your tests their own batch.
- Needs a playtest: models (box shapes, overlay look), sounds.
