# Credits

## Better Than Wolves
Better Than Catfish is a native Minecraft 1.20.1 Forge re-make of Better Than Wolves.

- Better Than Wolves was created by FlowerChild.
- Better Than Wolves Community Edition (BTW CE) is maintained by the BTW Community team.
- BTW CE and its assets are licensed **CC BY 4.0** (https://creativecommons.org/licenses/by/4.0/).

Credit line (use it in the mod metadata, README and in-game credits):
"Based on Better Than Wolves by FlowerChild and the BTW Community Edition team (CC BY 4.0)."

## What is reused from BTW CE
Owner decision (2026-12-19, see `docs/DECISIONS.md`): BTW CE art, textures, sounds and similar assets may be reused, with credit.

- Reused assets stay under CC BY 4.0, not MIT. This file is the register: when an asset is added to the repo, list it here in the same pull request (path, what it is, source, changes made).
- Changes to an asset must be stated here ("resized", "recoloured", and so on), as CC BY 4.0 requires.
- Code is new code written from the ideas, not copied (Decision 2). Small pure-logic pieces that are translated get a path and credit here.

### Register
| Path in this repo | What | Source | Changes |
|---|---|---|---|
| `src/main/resources/assets/btcf/textures/block/blight_level_{1,2,3,4}_{bottom,top,side}.png`, `blight_level_3_roots.png`, `blight_level_4_roots.png` | Blight block textures (13) | BTW CE 3.1.1 `assets/btw/textures/blocks/blight_level_*.png` (CC BY 4.0, BTW CE Team) | copied unchanged |
| `src/main/resources/assets/btcf/textures/gui/overlay/spectacles_blur.png` | Ender spectacles screen overlay | BTW CE 3.1.1 `assets/btw/textures/gui/overlay/spectacles_blur.png` (CC BY 4.0, BTW CE Team) | copied unchanged |
| `src/main/resources/assets/btcf/textures/entity/wolf/possessed_eyes.png` | Glowing eyes layer of a possessed wolf | BTW CE 3.1.1 `assets/btw/textures/entity/mob/wolf/wolf_possessed_eyes.png` (CC BY 4.0, BTW CE Team) | copied unchanged, renamed |
| `src/main/resources/assets/btcf/textures/block/deep_strata_stone.png` | Deep strata stone texture | BTW CE 3.1.1 `assets/btw/textures/blocks/stone_strata_3.png` (CC BY 4.0, BTW CE Team) | copied unchanged, renamed |
| `src/main/resources/assets/btcf/textures/block/deep_strata_{coal,iron,gold,redstone,lapis,diamond,emerald}_ore.png` | Deep strata ore textures (7) | BTW CE 3.1.1 `assets/btw/textures/blocks/<ore>_ore_strata_3.png` (CC BY 4.0, BTW CE Team) | copied unchanged, renamed |
| `src/main/resources/assets/btcf/textures/block/deep_strata_copper_ore.png` | Deep strata copper ore texture | derived from BTW CE `iron_ore_strata_3.png` and `stone_strata_3.png` (CC BY 4.0, BTW CE Team) | ore pixels recoloured to copper by `tools/gen_strata_data.py` (BTW 1.6.4 has no copper) |
| `src/main/resources/assets/btcf/textures/block/axle.png`, `axle_end.png`, `axle_powered.png` (+ `.mcmeta`), `gear_box.png`, `gear_box_input.png`, `gear_box_output.png`, `redstone_clutch.png`, `redstone_clutch_input.png`, `redstone_clutch_output.png`, `hand_crank.png`, `hand_crank_top.png`, `hand_crank_bottom.png`, `hand_crank_shaft.png` | Block textures of the power blocks | BTW CE 3.1.1 `assets/btw/textures/blocks/` (CC BY 4.0) | Copied unchanged, renamed to our block ids (`gearbox*` to `gear_box*`) |
| `src/main/resources/assets/btcf/textures/block/anchor.png`, `anchor_end.png`, `anchor_top.png`, `platform.png`, `platform_top.png`, `platform_bottom.png`, `pulley.png`, `pulley_top.png`, `pulley_bottom.png`, `rope.png` | Block textures of anchor, platform, pulley and rope | BTW CE 3.1.1 `assets/btw/textures/blocks/` (CC BY 4.0) | Copied unchanged; `rope.png` is BTW `rope_block.png` renamed |
| `src/main/resources/assets/btcf/textures/item/rope.png`, `hemp_fibers.png`, `saw_dust.png` | Item textures | BTW CE 3.1.1 `assets/btw/textures/items/` (CC BY 4.0) | Copied unchanged; `saw_dust.png` is BTW `sawdust.png` renamed |
| `src/main/resources/assets/btcf/textures/item/gear.png`, `sail.png`, `windmill.png`, `vertical_windmill.png`, `water_wheel.png` | Item textures | BTW CE 3.1.1 `assets/btw/textures/items/` (CC BY 4.0) | Copied unchanged |
| `src/main/resources/assets/btcf/textures/entity/windmill_cloth.png`, `windmill_wood_horizontal.png`, `windmill_wood_vertical.png` | Mill sail and arm textures | BTW CE 3.1.1 `assets/btw/textures/entity/` (CC BY 4.0) | Copied unchanged; the box models that use them are our own |
| `src/main/resources/assets/btcf/textures/block/` `millstone*.png` (+ `.mcmeta`), `saw*.png` (+ `.mcmeta`), `turntable*.png`, `hopper*.png`, `block_dispenser*.png`, `detector_block*.png`, `buddy_block*.png`, `lens*.png`, `light_block*.png` (42 files including 4 `.mcmeta`) | Block textures of the powered machines (mill stone, saw, turntable, hopper, block dispenser, detector block, buddy block, lens, light block) | BTW CE 3.1.1 `assets/btw/textures/blocks/` (CC BY 4.0, BTW CE Team), copied by `tools/gen_machine_assets.py` | Copied unchanged under the same names; the block models that use them are our own |
| `src/main/resources/assets/btcf/textures/entity/water_wheel.png` | Water wheel texture | BTW CE 3.1.1 `assets/btw/textures/entity/` (CC BY 4.0) | Copied unchanged |
| `src/main/resources/assets/btcf/textures/block/` `hibachi*.png`, `bellows*.png`, `cauldron*.png`, `crucible*.png`, `loose_brick.png`, `kiln_cooking_overlay_1..7.png`, `oven*.png`, `campfire*.png`, `burned_campfire.png`, `soulforge_{front,side,top}.png`, `stoked_fire_base_{0,1}.png` (+ `.mcmeta` for the animated ones) | Block textures of the heat and cooking machines | BTW CE 3.1.1 `assets/btw/textures/blocks/` (CC BY 4.0) | Copied unchanged by `tools/gen_heat_assets.py`, same file names as in BTW |
| `src/main/resources/assets/btcf/textures/gui/cooking_vessel.png`, `soulforge.png` | Cauldron/crucible and soulforge screens | BTW CE 3.1.1 `assets/btw/textures/gui/` (CC BY 4.0) | Copied unchanged |
| `src/main/resources/assets/btcf/textures/entity/dire_wolf/beast.png`, `beast_eyes.png` | Dire wolf skin and glowing eyes | BTW CE 3.1.1 `assets/btw/textures/entity/mob/wolf/` (CC BY 4.0) | Copied unchanged; model is our own box layout of the 1.6.4 wolf plus mane |
| `src/main/resources/assets/btcf/textures/entity/jungle_spider/jungle_spider.png` | Jungle spider skin | BTW CE 3.1.1 `assets/btw/textures/entity/mob/spider/jungle_spider.png` (CC BY 4.0) | Copied unchanged |
| `src/main/resources/assets/btcf/textures/entity/villager/{peasant_dirty,librarian_,librarian_leveled,priest_leveled,priest_leveled_eyes,butcher_leveled}.png` | Villager skins for farmer, librarian, priest, butcher | BTW CE 3.1.1 `assets/btw/textures/entity/mob/villager/` (CC BY 4.0) | Copied unchanged; which skin goes to which profession is our inference from file names. The blacksmith uses Mojang textures by resource name at run time, none are stored here |
| `src/main/resources/assets/btcf/textures/{block,item,models/armor}/*`, `src/main/resources/assets/btcf/sounds/block/*` (except the rows above) | All other block and item textures, armour layers and block sounds of the BTW block and item registry | BTW CE 3.1.1 `assets/btw/textures/`, `assets/btw/sound/block/` (CC BY 4.0) | Copied unchanged; folders renamed (`blocks` to `block`, `items` to `item`), files keep their names. 129 files carry per-file MIT notices from other mods (Better with Mods, Create, Create: Crafts and Additions, Farmer's Delight, Variant Crafting Tables); the full per-file list with licence and source path is `docs/assets-register.tsv`, written by `tools/gen_registry.py`. `textures/block/placeholder.png` and the two `legacy_stone_and_oak_*` blocks use a generated stand-in (ours, MIT). Some BTW CE textures may be edits of Mojang textures; that is not checked (unknown). |
| `src/main/resources/assets/btcf/textures/entity/hunger/*.png` (30 files: `cow`, `mooshroom`, `pig`, `sheep`, `chicken`, `donkey`, `mule`, `horse_<colour>` x7 in `_famished` and `_starving`, `wolf_wild_starving`, `wolf_tame_starving`) | Famished and starving animal skins | BTW CE 3.1.1 `assets/btw/textures/entity/mob/<species>/` (CC BY 4.0) | Copied unchanged; drawn over the vanilla model by `client/HungerSkins` |
| `src/main/resources/assets/btcf/textures/entity/cow/cow_udder.png`, `textures/entity/spider/spider_spit.png` | Full udder overlay and spider web spit sprite | BTW CE 3.1.1 `assets/btw/textures/entity/mob/cow/cow_udder.png`, `.../spider/spider_spit.png` (CC BY 4.0, BTW CE Team) | Copied unchanged |
| `src/main/resources/assets/btcf_mobs/sounds/entity/squid/{idle,hurt,death}*.ogg`, `witch/{idle,hurt,death,drink,throw}*.ogg`, `villager/priest_level.ogg` (31 files) and `assets/btcf_mobs/sounds.json` | Squid, witch and priest level-up sounds | BTW CE 3.1.1 `assets/btw/sound/entity/` (CC BY 4.0) | Copied unchanged; `sounds.json` is ours and maps vanilla events to them in the resource namespace `btcf_mobs` |
| `src/main/resources/assets/btcf_fx/sounds/**` (92 files: gloom bite, soul scream/spread/possession, chisel, hoe, loom, door, iron door, trapdoor, chest, item frame, painting, enderman dimension change) and `assets/btcf_fx/sounds.json` | BTW effect sounds, replace the vanilla door, trapdoor, chest, item frame and painting sounds | BTW CE 3.1.1 `assets/btw/sound/` (CC BY 4.0, BTW CE Team) | Copied unchanged; `sounds.json` is ours, in the resource namespace `btcf_fx`; `fx/FxSounds` swaps the vanilla events at run time |
| `src/main/resources/assets/btcf/textures/gui/block_dispenser.png` | Block dispenser screen background (4 by 4 slots) | BTW CE 3.1.1 `assets/btw/textures/gui/block_dispenser.png` (CC BY 4.0, BTW CE Team) | Copied unchanged; `MachineMenuKind` puts the slots where the picture draws them |
| `src/main/resources/assets/btcf/textures/gui/{hopper,hamper,anvil}.png`, `textures/gui/millstone.png` | Hopper, hamper and anvil crafting screens; millstone screen | BTW CE 3.1.1 `assets/btw/textures/gui/{hopper,hamper,anvil}.png` (CC BY 4.0, BTW CE Team); `millstone.png` is the block dispenser picture with the slot grid painted out and one slot added (`tools/gen_millstone_gui.py`) | Three copied unchanged, one edited (BTW CE has no millstone screen) |

## Minecraft
Minecraft code, jars, textures and sounds belong to Mojang/Microsoft and are never stored in this repo. The Minecraft EULA is never accepted by automation.

## Other
- JEI (Just Enough Items) is an optional dependency, not bundled.
- Code and data written for this repo are MIT licensed, see `LICENSE`.
- `client/SquidTentacleRender.java`: arm box size (2 x 16 x 2 pixels, texture offset 48,0), stretch, thinning and head-crab offsets follow BTW CE `SquidTentacleModel` and `SquidRenderer` (CC BY 4.0); the code is new and uses the vanilla squid texture by name at run time.
- `mob/ai/WolfHowl.java`, `mob/SpiderWebProjectile.java`, `mob/WitchSpawnRule.java`: rules and numbers read from BTW CE `WolfHowlBehavior`, `SpiderWebEntity`, `WitchSpawnBehavior` (CC BY 4.0); new code.
- `recipe/logic/WoolColors.java`: colour table and nearest-colour search translated from BTW CE `WoolItem` (CC BY 4.0).
- `fx/BtcfFx.java`, `fx/client/FxClient.java`, `mob/MilkPuddleBlock.java`: effect ids, particle choices and milk puddle rules follow BTW CE `BTWEffectManager` and `MilkBlock` (CC BY 4.0); the code is new.
- `gui/*`, `extras/CandleBlock.java`: menu layouts (hamper 3 by 3 at 62, 17; rename slots 27, 76, 134 at y 47; hopper slots 62, 60 and filter 80, 37), anvil as a crafting grid and the candle's three small flame particles follow BTW CE `HamperContainer`, `ItemRenameContainer`, `HopperContainer`, `CraftingGuiAnvil`, `CandleBlock` (CC BY 4.0); the code is new.
