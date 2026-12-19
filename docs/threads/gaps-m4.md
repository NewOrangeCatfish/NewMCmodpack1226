# Gaps thread M4: Automation (storage, conveyance, misc machines)

Branch per PR from `dev`, PRs into `dev`. Scope: the missing and wip rows of GAPS.md for M4 that the powered machines thread
(millstone, saw, turntable, hopper, block dispenser, detector, lens, buddy, light, piston packing) does not own.
Evidence tags: (ran) measured, (read) read from a file, (inferred), (unknown).

## PR 1: storage blocks (hamper, wicker basket, bark boxes) and audit fixes

- New package `btcf.storage` (read). `StorageRegistry.register` installs `BtcfBlocks.overrideFactory` for `hamper`, `wicker_basket`
  and the four `*_bark_box` blocks and registers three block entity types. The blocks stay in the spec registry (loot tables,
  blockstates, items unchanged).
- `BasketBlock` (shared): FACING, OPEN, HAS_CONTENTS; needs a sturdy top face under it; neighbour change without support
  destroys it with its component drops; contents are ejected on removal; comparator output.
- `HamperBlock` and `HamperBlockEntity`: 9 slots, vanilla one-row chest menu, opens only if the block above is not a solid
  support, lid state through a barrel-style opener counter. NBT keeps `Items`.
- `WickerBasketBlock`: 4 stacks. Closed: right click opens. Open: side click stores in the first free slot or takes the last
  stack; top click stores into or takes from the quarter that was hit; sneaking with an empty hand closes it. Lid closes by
  itself when no player is within 8 blocks (BTW MAX_KEEP_OPEN_RANGE).
- `BarkBoxBlock`: one stack of anything. Open and empty: stores the whole held stack. Open and filled: gives it back.
- Not done (unknown / needs a client): lid animation, item rendering inside the basket, the real hamper box model. The block
  models are still the placeholder cubes, the collision/selection shapes are BTW-sized.
- Tests (ran): `StorageGameTests`, 7 tests: hamper 9 slots and NBT round trip, comparator, menu type, shut under a solid block,
  breaks without a floor and drops its contents; basket store/take rules, full flag, comparator, sneak-close, eject on break;
  all four bark boxes.
- Audit script fixes (`tools/audit_features.py`): `missing` rows are now recomputed like `wip` ones (before, a row that was
  once `missing` stayed so forever, which hid every tile entity another thread had built); `PORTED_AS` maps BTW tile entity and
  container classes to our class names; a block with its own class and a GameTest that names it no longer counts as "drop
  rule not ported" when `tools/gen_drops.py` already writes its BAD_BREAK drops.
- Known failing on clean dev (ran, also without this PR): GameTest `hungrywildwolfhuntsapig`.

## PR 2: loom and screw pump

- New package `btcf.automation` (`AutomationRegistry`: override hooks for `loom` and `screw_pump`, block entity type `loom`).
- `LoomBlock` / `LoomBlockEntity` (read from BTW CE LoomBlock and LoomTileEntity): one item per loom, a right click puts one item
  in or throws it out of the front; axle from any side except top and front; looms of the same facing standing side by side and all
  powered form a row of up to 17; the controller is the end with the lowest x (north/south facing) or z (east/west facing);
  recipes come from `BtcfRecipes.findBulk(LOOM, ...)` with every loom counted as one single item; work counts 200 ticks with a
  sound every 25; at the end every loom of the row gives up one item and the outputs are thrown out of random looms of the row.
  Comparator output 15 when the loom holds an item. Vanilla hoppers can fill and empty it (it is a one-slot Container).
  Power is asked through `heat.MechPower` (a test can pin it).
- `ScrewPumpBlock` and `WaterSource` (read from BTW CE ScrewPumpBlock and MiscUtils): only an axle from below powers it; FACING
  is the intake side; it needs water there that traces back to a real source (breadth first search with a visited set, reach 128,
  4 on a neighbour update, random 32..512 on random ticks); then it fills the air block above once per second, or jams.
  Difference (inferred, playtest): BTW holds a flowing level 7 water block up and deepens it; vanilla cannot, so the pump places
  a source and removes it again when it stops, jams or is removed (FEEDING). A source it did not place is left alone.
- Tests (ran): `AutomationGameTests` (8: loom row weaving and 200 tick timing, controller side for both axes, broken row,
  wrong items, right click, axle sides and real axle power; pump fill, jam and drain, power side, foreign source), JUnit
  `WaterSourceTest` (7).
- Audit: `PORTED_AS` knows `LoomTileEntity`.

## PR 3: mining charge

- `MiningChargeBlock`, `MiningChargeEntity`, `BlastShape`, entity type `btcf:mining_charge`, client `ChargeRenderer` (BTW CE
  MiningChargeBlock, MiningChargeEntity, MiningChargeExplosion, read). The block is stuck to the block it was placed on (FACING =
  the anchor side; half-cell shape); it lights from flint and steel, a redstone signal (checked on a 1 tick scheduled tick),
  fire (Forge `onCaughtFire`) or an explosion (fuse 1); it comes off as an item when its anchor goes. The lit charge burns
  80 ticks, stays glued to its anchor, falls when it goes, then breaks the blocks of `BlastShape`: nothing if its own cell is hard;
  otherwise the soft blocks of the 3x3x3 cube around the anchor block (own cell if the anchor is hard), plus the one block
  two cells past the cube centre if the cell between is not hard. Blocks go through `Level.destroyBlock(pos, true)` so their loot
  tables decide the drops. Everything within 6 blocks takes `(d*d+d)/2*8*6+1` damage and is pushed away (d = (1 - distance / 6) times
  the exposure), items take at most 3, coal, redstone, dyes, flint and raw metals none.
- "Hard" is a blast resistance of at least 60 (BTW compares raw resistance / 5 with 20; our resistances are raw * 0.6). (inferred)
- Not done: BTW's per block hook `dropItemsOnDestroyedByMiningCharge` (ores dropping ore chunks and not the vanilla drop), the
  TNT style flash overlay on the lit charge, and the turntable/toggle-facing hooks of the block.
- Tests (ran): 6 GameTests (blast cube and extra block, obsidian plate, anchor on obsidian, fuse of 3 ticks blows a wall, redstone
  / flint / explosion light it, loses its anchor, hurts a cow), JUnit `BlastShapeTest` (5).

## Round 2: the last 16 missing M4 classes (PR 85, 95, 106)

M4 "missing" is now 0 (ran: `docs/GAPS.md` has no M4 missing section; it was 16 before this round and 60 before round 1).

- **Piston shovel** (PR 85): `automation/PistonShovelBlock` (FACING + TILT_UP) and `automation/PistonShovel`, which runs on
  `PistonEvent.Pre` of an extend: our own `PistonStructureResolver` finds the shovels in the pushed row, a shovel pushed in a digging
  direction (along its blade with the tilt as eject side, or along its tilt with the blade as eject side; BTW
  `getPistonShovelEjectDirection`) removes the block in front of it if that is in tag `btcf:piston_shovelable` (BTW `canBePistonShoveled`,
  40 blocks) and throws the drops out of the eject side; vanilla then moves the row as if that cell were empty. BTW's piston patch is
  not in the CE sources, so timing, throw speed and the exact block list are (inferred). Also fires `piston_shovel` (players within 16
  blocks) and `piston_pack` (from `PistonPacking`, with the packed block as fact `block`). Tests (ran): `PistonShovelGameTests` (dig,
  not shovelable, sideways push, eject rules, both advancements awarded to a real `ServerPlayer`). Model is a placeholder cube.
- **Vase** (PR 95): `placed/VaseBlock`, `VaseBlockEntity` for the 16 colours: right click stores one item, breaking throws it out, blasting oil
  makes the vase explode (1.5, fire) unless broken with Silk Touch, an arrow breaks it, it only drops itself for Silk Touch. Tests (ran):
  `PlacedGameTests` (4 vase tests).
- **Arrow dispensers** (PR 95): `placed/ArrowDispensers` registers dispenser behaviours for the broadhead (pick-up-able, 1.5x damage) and the rotten
  arrow (creative-only pick-up, slowed by `ArrowItems`). Tests (ran): 2 GameTests. Dynamite dispensing was already in `EndgameRegistry`.
- **Crafted sounds** (PR 95): `placed/CraftedSounds` for anvil, millstone and carved pumpkin results (BTW `AnvilBlockItem`, `MillstoneBlockItem`,
  `FreshPumpkinBlockItem`). Not testable headless, needs a playtest.
- **Hopper filters** (PR 106): `machine/HopperFilters` and 20 item tags from `tools/gen_hopper_filters.py` (BTW `Filtering`). A filter block now
  lets in its size class of items (powders, thin, small, narrow, stackable, any item, soul items) whether or not a recipe exists; before, the
  hopper refused everything without a recipe. The filter slot takes filter blocks only (BTW `SlotHopperFilter`). Tests (ran): `HopperFilterGameTests`
  (5). The two older machine tests that used a glass pane and blaze powder as filter input now use a wicker pane and soul dust.
  The blow distance tags (bellows) are written but nothing reads them yet.
- **Audit mapping** (PR 95, 106): cement, finite torch and unfired brick tile entities (other threads ported them as a block with properties,
  scheduled ticks and `CrudeBrickBlockEntity`), workbench and rename containers (vanilla menus), dispenser manager, placed tool and vase block entities.
- My own placed tool block was dropped before merging: the blocks thread landed theirs (`placedtool` package) while I worked, and the two
  registered the same block entity id (the server refused to start). I kept only the vase side.
- **Mob tests**: `hungryWildWolfHuntsAPig` and `squidSecondaryTargetNeedsNightAndSight` passed in every one of about 10 full GameTest runs after
  dev got the 7x7x7 arena fix (`5c4258b`), so nothing changed there. (ran)

## Round 3: multi-block shapes and connections (PR 111, 118, 122, 124, 127 on dev)

- **Metal spike and lightning rod** (`automation/MetalSpikeBlock`, PR 111): FACING is the fixed side; it stays only on a block with a centre hard point toward it
  or on a spike of the same kind (a lightning rod does not hold an iron spike); struts toward the fixed side and toward neighbouring spikes that point back
  (four boolean states); thin column selection and BTW's strut collision; only a vertical spike carries things on its end. Multipart blockstates and models come from
  `tools/gen_automation_models.py` (called by `tools/gen_registry.py`). Lightning strike redirection is not ported. (ran: 7 GameTests)
- **Stake and stake string** (PR 118): stake FACING = the way it points, sits on the block behind it; right click with string runs string to the next stake in line
  (BTW line choice: look direction, then east/west by yaw octant, north/south, up/down by pitch; one string per cell, as many as the stack holds); right click
  toward a string takes it back; strings drop when a stake goes; click on a string plays a bass note and shows "Sounds like N." in the action bar. (ran: 7 GameTests)
- **Placed shaft** (PR 122): a vanilla stick right-clicked on a block in the shovel-mineable tag is pushed in (FACING = side stuck into), no collision, drops a stick,
  falls out with its ground, supports a block on its tip when stuck in the block below. Falling-block crushing is not ported. (ran: 6 GameTests)
- **Companion cube and slab** (PR 124): cube faces the placer, hearts on placement, whines when broken, turned (1 in 12) or poked with a sword (fires
  `poke_companion`). New interface `machine/Sawable` plus a 9 line hook in `SawBlock` (the machines thread's file): a sideways saw turns the cube into a
  `companion_slab` and drops one slab, a vertical saw gives two slabs and no block, a slab is cut up only by a vertical saw. (ran: 6 GameTests)
- **Mining charge gravel** (PR 127): cobblestone, loose cobblestone and white cobblestone of every strata give one gravel instead of cobblestone (tag
  `btcf:mining_charge_gravel`). Everything else keeps its normal loot. (ran: 1 GameTest)

## Round 4: ore chunks and lightning (PR 130, 133)

- **Ore chunk drop rule** (PR 130): iron and gold ore (vanilla, deepslate and deep strata) drop `iron_ore_chunk` / `gold_ore_chunk` instead of raw metal; silk touch and
  the fortune bonus stay. The `mine_iron_ore` advancement already asked for the chunk, so it could not be earned before. A mining charge uses the same loot table.
  Loot tables come from `tools/gen_strata_data.py`. Coal, diamond, emerald, lapis, redstone and copper are unchanged. BTW's chisel and stone pick conversion of ore into
  rough stone is not ported. (ran: 4 GameTests)
- **Lightning rod draws lightning** (PR 133): a bolt created within 128 blocks sideways of a rod that sees the sky moves to the nearest rod (`LightningRods`, positions in
  per-level saved data). The range and nearest-first rule are a guess from the vanilla rod; BTW does it in patched vanilla code. (ran: 3 GameTests; inferred rule)
- M4 has no `missing` rows and the only `wip` rows the audit assigns to M4 are the two pumpkins, which the farm thread already ported (`farm/GourdBlock`, FarmGameTests);
  `PumpkinBlock` is now mapped to it. The carved pumpkin's facing is not done.

### Round 5 (PR 137, 143, and the cobblestone PR)

- **fcSaw death message and carved pumpkin facing** (PR 137): `death.attack.btcf.saw` reads "%1$s rests in pieces" (the audit contradiction is gone); the carved
  pumpkin faces the player (`farm/CarvedPumpkinBlock`). (ran: 1 GameTest)
- **Ore to rough stone** (PR 143): a pickaxe or chisel of enough level breaks ore into rough stone and ejects the drops (`automation/OreConversion`); the chisel gives
  piles when the difficulty rule is on. (ran: 6 GameTests; chipping rough stone further is not ported)
- **Cobblestone family** (this PR): cobblestone and cobbled deepslate drop the loose block of their strata (deep strata too); mossy cobblestone needs an iron pickaxe and
  gives 6 stone pieces on a bad break (mid and deep strata too, piece id for mid strata inferred); nether quartz ore hardness 1.0 (read). Rules come from
  `tools/gen_vanilla_block_rules.py` and `tools/gen_drops.py`. (ran: 3 GameTests in `CobblestoneGameTests`)
- **Rough stone chipping** (round 5b): `automation/RoughStoneBlock` has BTW's 0..15 damage. A chisel used on it takes a step: up to step 8 every second step throws a
  stone piece; an odd step up to 5 with an iron chisel or better jumps three steps and throws a stone brick piece; step 12 throws a gravel pile; step 15 is used up. Breaking
  it drops 8 - damage/2 pieces, then gravel piles. Deep strata needs a diamond chisel (BTW strata level + 1). Upper and deep strata only: the mid strata has no rough stone block
  (deepslate stands in). Chisel wear (1 use) and removing the block at step 15 are inferred; no cracked textures per step yet (needs-playtest). (ran: 5 GameTests)
- **Mid strata piece id checked**: BTW's piece is the stone item with the strata as damage, and `tools/recipes/idmap.py` maps `mid_strata_stone_piece` to `deepslate_piece`, so
  mossy cobbled deepslate gives 6 `deepslate_piece` (was `stone_piece`, now fixed). (read)
- `toss_the_milk` and `entity_eaten_by_block_dispenser` already fire on dev (Extras, machines PR 136), nothing to do.
- Audit: `BasketBlock`, `CobblestoneBlock`, `MossyCobblestoneBlock`, `NetherQuartzOreBlock` mapped. The other M5/M6 `missing` class rows are client, model or id-table
  classes with no behaviour of their own (buttons, plates, arrows and pillar are vanilla-equivalent); no more rows with real behaviour that no other thread owns were found. (read)

### Not done, and why

- Advancement hooks `entity_eaten_by_block_dispenser` and `toss_the_milk` were landed by other threads (see round 5). `fertilize_nether_plant`, `anger_pigmen_with_plants` and `boat_with_sail` were wired by other threads. `poke_companion` is mine, done. (unknown)
- The mining charge TNT flash overlay, loom and pump differences listed above, a real client look at the new models. (unknown)
- All of it is `needs-playtest` for look and feel: no client was ever run.
