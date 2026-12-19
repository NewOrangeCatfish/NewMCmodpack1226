# Gaps thread: Getting Started (M2) and Iron Age (M3)

Branch `claude/project-thread-eycs9h`, small PRs into `dev`. Rows owned by the block drops thread (saplings, ladders, log changes, weeds, planters, grazing, hemp, shears, farming, drops) are skipped on purpose.

## PR 1: primitive tools (Getting Started)

- `item/ClubItem`: wooden club (+1 damage, 10 uses) and bone club (+3, 20 uses). A hit costs 1 durability, breaking a block with hardness above 0 costs 2 (read: BTW CE ClubItem; damage is added to the 1 of a bare hand (inferred)).
- `item/FireStarterItem` + `item/FireStarterChance`: fire plough and bow drill. Chance starts at -0.1, rises 0.001 (plough) or 0.004 (drill) per use up to 0.1, decays 2.5E-4 per tick after 40 idle ticks, resets after a successful light (read: FireStarterItemPrimitive). Costs 1 durability and hunger (0.05 plough, 0.025 drill, times the difficulty's intensive-action multiplier). Lights the BTW campfire (level 0) and the brick oven when it has fuel. Not ported: scaring nearby animals, lighting torches and candles (those blocks are not lightable yet).
- `item/PrimitiveItems.init()` installs the item overrides; `tools/audit_features.py` lists files in `PORTED_ITEM_FILES`, items overridden there count as `done`.
- Advancement item ids: `unlit_campfire`, `idle_loose_oven`, `wind_mill`, `wind_mill_blade`, `chest` now point at `btcf:campfire`, `btcf:loose_oven`, `btcf:windmill`, `btcf:sail`, `minecraft:chest` (`tools/advancement_ids.json`). Achievements craft_campfire, craft_oven, craft_sail, craft_windmill, craft_chest can unlock now. Regenerated five stale advancement files from dev.
- Tests (ran): `FireStarterChanceTest` 6 JUnit, `PrimitiveGameTests` 6 GameTests (club stats, club durability costs, plough lights campfire, fresh drill never lights in 10 tries, stone is ignored, oven needs fuel). Full run: 212 JUnit, 219 GameTests passed.
- Needs a playtest: item models (handheld), sounds and particles of the fire starters.
