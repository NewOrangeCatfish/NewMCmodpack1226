# Credits

Better Than Catfish exists because of the people below. Thank you.

# Special thanks

## Better Than Wolves
Better Than Catfish is a native Minecraft 1.20.1 Forge re-make of Better Than Wolves.

- Better Than Wolves was created by FlowerChild, who made it from 2011 to 2020. The Community Edition team reports that FlowerChild passed away in 2024. We remember them with gratitude.
- Better Than Wolves Community Edition (BTW CE) is maintained by the BTW Community team. They revived the mod and keep it alive.
- BTW CE and its assets are licensed **CC BY 4.0** (https://creativecommons.org/licenses/by/4.0/). Source: https://github.com/BTW-Community/BTW-Public
- What we changed: the mod is re-made as new code for another Minecraft version, and its rules and numbers are changed in places. Changes to reused assets are listed in the register below.

Credit line (use it in the mod metadata, README and in-game credits):
"Based on Better Than Wolves by FlowerChild and the BTW Community Edition team (CC BY 4.0)."

### The developers who revived it
Roles as on the [team page](https://modrinth.com/mod/btwce), thanks as in the [Community Edition README](https://github.com/BTW-Community/BTW-Public#readme) (both read 2027-01-02).

| Who | What they did |
|---|---|
| [TheLadyDawn](https://modrinth.com/user/TheLadyDawn) (Dawnraider) | Led the Community Edition effort; Creative Lead |
| [Zhil](https://modrinth.com/user/Zhil) | Organised the wider community; Community Lead |
| [Arminias](https://modrinth.com/user/Arminias) | Architecture upgrades, such as the move to Fabric; Tech Lead |
| [Hiracho](https://modrinth.com/user/Hiracho) | Design, features and bugfixes; Design Lead |
| [TheWinABagel](https://modrinth.com/user/TheWinABagel) (Bagel) | Ported several major features; Integration Lead |
| [DraViGen](https://modrinth.com/user/DraViGen) | Bug Lead |

The same README also thanks Battosay (wiki), Sargunster (forums and wiki hosting), Sarudak (forum moderation), Professor Ion (multiplayer servers) and everyone else who has contributed. So do we.

## Nightmare Mode
- [Nightmare Mode](https://modrinth.com/mod/nightmare-mode-btw) by **elmi2305** (Elmi), MIT. Source: https://github.com/elmi2305/Nightmare-Mode-CE-3.x
- Copyright (c) 2026 elmi2305. The MIT text is at the end of this file.

## Mobs Enhancement Addon (M.E.A.)
- [Mobs Enhancement Addon](https://github.com/BTW-Community/Mobs-Enhancement-Addon) by **Pot_Tx**, MIT. Pot_Tx agreed to public sharing with credit and this link ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)).

# Thanks for the inspiration
Nothing from these is copied or included: no code, textures or sounds.

- [MITE (Minecraft Is Too Easy)](https://avernite.ca/MITE/) by **Avernite**: ideas for a set of extra mobs.
- [Blood N Bones](https://www.curseforge.com/minecraft/modpacks/blood-n-bones) by **bloodnbonesgaming** and **Eyamaz**: the idea for the longer pickaxe ladder.

# Thank you for letting us use your mods
The mod pack can run these next to Better Than Catfish. They are their authors' own work under their own licences. This repo holds none of their jars. A few textures that reach us through BTW CE carry Create's MIT notice; they are listed in `docs/assets-register.tsv`.

- [Tinkers' Construct](https://github.com/SlimeKnights/TinkersConstruct) by **SlimeKnights** (mDiyo, KnightMiner and the team).
- [Create](https://github.com/Creators-of-Create/Create) by **simibubi** and the Creators of Create.
- [Mekanism](https://github.com/mekanism/Mekanism) by **aidancbrady** and the Mekanism team.
- [Ice and Fire](https://github.com/AlexModGuy/Ice_and_Fire) by **Alexthe666** and **Raptorfarian**, and [Ice and Fire Community Edition](https://github.com/IAFEnvoy/IceAndFire-CE) by **IAFEnvoy**.
- [Jade](https://modrinth.com/mod/jade) by **Snownee** (CC BY-NC-SA 4.0): shows what you are looking at, such as the pickaxe a block needs.
- The libraries they need: Mantle by SlimeKnights, Citadel by Alexthe666, Uranus and Jupiter by IAFEnvoy, Cloth Config by shedaniel and Architectury by the Architectury team.

# Also thanks
- [Master Of Time](https://github.com/BTW-Community/Master-Of-Time) by **Dravigen**, CC BY 4.0: our world speed command follows it (details under "Other").

# Details and licences

## What is reused from BTW CE
Owner decision (2026-12-19, see `docs/DECISIONS.md`): BTW CE art, textures, sounds and similar assets may be reused, with credit.

- Reused BTW CE assets stay under CC BY 4.0, not MIT. Only BTW CE's own work is meant: files that are Mojang's are not reused (see "Minecraft" below). This file is the register: when an asset is added to the repo, list it here in the same pull request (path, what it is, source, changes made).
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
| `src/main/resources/assets/btcf/textures/{block,item,models/armor}/*`, `src/main/resources/assets/btcf/sounds/block/*` (except the rows above) | All other block and item textures, armour layers and block sounds of the BTW block and item registry | BTW CE 3.1.1 `assets/btw/textures/`, `assets/btw/sound/block/` (CC BY 4.0) | Copied unchanged; folders renamed (`blocks` to `block`, `items` to `item`), files keep their names. 129 files carry per-file MIT notices from other mods (Better with Mods, Create, Create: Crafts and Additions, Farmer's Delight, Variant Crafting Tables); the full per-file list with licence and source path is `docs/assets-register.tsv`, written by `tools/gen_registry.py`. `textures/block/placeholder.png` and the two `legacy_stone_and_oak_*` blocks use a generated stand-in (ours, MIT). Files that were copies or close edits of Mojang files (checked against Minecraft 1.20.1, see "Minecraft") are not in the repo any more and their rows are gone from `docs/assets-register.tsv`. |
| `src/main/resources/assets/btcf/textures/entity/hunger/*.png` (30 files: `cow`, `mooshroom`, `pig`, `sheep`, `chicken`, `donkey`, `mule`, `horse_<colour>` x7 in `_famished` and `_starving`, `wolf_wild_starving`, `wolf_tame_starving`) | Famished and starving animal skins | BTW CE 3.1.1 `assets/btw/textures/entity/mob/<species>/` (CC BY 4.0) | Copied unchanged; drawn over the vanilla model by `client/HungerSkins` |
| `src/main/resources/assets/btcf/textures/entity/cow/cow_udder.png`, `textures/entity/spider/spider_spit.png` | Full udder overlay and spider web spit sprite | BTW CE 3.1.1 `assets/btw/textures/entity/mob/cow/cow_udder.png`, `.../spider/spider_spit.png` (CC BY 4.0, BTW CE Team) | Copied unchanged |
| `src/main/resources/assets/btcf_mobs/sounds/entity/squid/{idle,hurt,death}*.ogg`, `witch/{idle,hurt,death,drink,throw}*.ogg`, `villager/priest_level.ogg` (31 files) and `assets/btcf_mobs/sounds.json` | Squid, witch and priest level-up sounds | BTW CE 3.1.1 `assets/btw/sound/entity/` (CC BY 4.0) | Copied unchanged; `sounds.json` is ours and maps vanilla events to them in the resource namespace `btcf_mobs` |
| `src/main/resources/assets/btcf_fx/sounds/**` (92 files: gloom bite, soul scream/spread/possession, chisel, hoe, loom, door, iron door, trapdoor, chest, item frame, painting, enderman dimension change) and `assets/btcf_fx/sounds.json` | BTW effect sounds, replace the vanilla door, trapdoor, chest, item frame and painting sounds | BTW CE 3.1.1 `assets/btw/sound/` (CC BY 4.0, BTW CE Team) | Copied unchanged; `sounds.json` is ours, in the resource namespace `btcf_fx`; `fx/FxSounds` swaps the vanilla events at run time |
| `src/main/resources/assets/btcf/textures/gui/block_dispenser.png` | Block dispenser screen background (4 by 4 slots) | BTW CE 3.1.1 `assets/btw/textures/gui/block_dispenser.png` (CC BY 4.0, BTW CE Team) | Copied unchanged; `MachineMenuKind` puts the slots where the picture draws them |
| `src/main/resources/assets/btcf/textures/gui/{hopper,hamper,anvil}.png`, `textures/gui/millstone.png` | Hopper, hamper and anvil crafting screens; millstone screen | BTW CE 3.1.1 `assets/btw/textures/gui/{hopper,hamper,anvil}.png` (CC BY 4.0, BTW CE Team); `millstone.png` is the block dispenser picture with the slot grid painted out and one slot added (`tools/gen_millstone_gui.py`) | Three copied unchanged, one edited (BTW CE has no millstone screen) |

## What is reused from Nightmare Mode
Textures copied from Nightmare Mode 1.1.6 by elmi2305 (MIT, licence text below), renamed, otherwise unchanged: item, block, armour, mob and villager textures. `docs/assets-register.tsv` lists every file with its source path. Nightmare textures that were recolours of Mojang art, and the Blood Chest, Steel Locker and Hellforge, are drawn by us instead (`tools/gen_nightmare_gear_art.py`, MIT).

## Nightmare Mode's Underworld (unreleased)
The Underworld is ported from elmi2305's work in progress on the `uw-dev` branch of Nightmare Mode (https://github.com/elmi2305/Nightmare-Mode-CE-3.x, MIT, commit 16ca62ff), which is not in any Nightmare Mode release. The project owner decided to port it with credit (2026-12-25). `underworld/*` and `core/underworld/*` follow its rules and numbers in new code for 1.20.1; the textures copied from that branch are listed in `docs/assets-register.tsv`. The two ribcages and the giant mushroom (`data/btcf/structures/underworld/`) are that branch's structure files, turned into 1.20.1 templates by `tools/gen_underworld_structures.py`. It is unfinished there, so it can differ from what the author releases later.

## Minecraft
Minecraft code, jars, textures and sounds belong to Mojang/Microsoft and are never stored in this repo. The Minecraft EULA is never accepted by automation.

- BTW CE's jar carries Mojang's textures and sounds next to its own art (its CC BY 4.0 does not cover them). Earlier revisions of this project copied some of them. They were removed on 2026-12-25, and left out of the history when the project moved to this repository: the models and `sounds.json` now name the vanilla resource of the player's own Minecraft install, so nothing of Mojang's is stored or shipped. The list is `tools/vanilla_refs.json` (names only); `tools/vanilla_refs.py apply` repeats the replacement after a generator run, and `MojangAssetGuardTest` (hashes only, `tools/mojang_asset_hashes.txt`) fails the build when a Mojang file comes back.
- Textures that BTW CE had edited from a Mojang texture are drawn again by us (`tools/gen_own_art.py`, MIT: the four BTW screens, mattock, battleaxe, cement and chocolate milk buckets, companion cube face, infernal enchanter top, hand crank bottom; the pulley screen is our own drawing of BTW CE's layout), replaced by the nearest vanilla texture (stumps, bricks, torches, rails, crop stages, loom front, thatch, sapling and cook overlays, which use the vanilla destroy stages), or drawn from the animal's own skin (famished and starving animals are the vanilla skin darkened, villagers are the vanilla villager with the vanilla profession clothes). They look a little different from BTW.
- A check by comparing pixels only finds exact copies and close edits of 1.20.1 files. Textures that BTW CE derived from older Mojang art that was redrawn since are not found by it. (unknown)

## Minecraft Is Too Easy (MITE)
- The mobs in `mite/*` and `core/mite/*` (Ghoul, Wight, Revenant and others, see `docs/MITE.md`) follow ideas from **MITE** by Avernite (https://avernite.ca/MITE/). MITE states no licence, so nothing of it is copied: the code is new, every number is our own, and the looks are made at run time from the textures in the player's Minecraft.

## Other
- JEI (Just Enough Items) is an optional dependency, not bundled.
- Code and data written for this repo are MIT licensed, see `LICENSE`.
- `client/SquidTentacleRender.java`: arm box size (2 x 16 x 2 pixels, texture offset 48,0), stretch, thinning and head-crab offsets follow BTW CE `SquidTentacleModel` and `SquidRenderer` (CC BY 4.0); the code is new and uses the vanilla squid texture by name at run time.
- `mob/ai/WolfHowl.java`, `mob/SpiderWebProjectile.java`, `mob/WitchSpawnRule.java`: rules and numbers read from BTW CE `WolfHowlBehavior`, `SpiderWebEntity`, `WitchSpawnBehavior` (CC BY 4.0); new code.
- `recipe/logic/WoolColors.java`: colour table and nearest-colour search translated from BTW CE `WoolItem` (CC BY 4.0).
- `fx/BtcfFx.java`, `fx/client/FxClient.java`, `mob/MilkPuddleBlock.java`: effect ids, particle choices and milk puddle rules follow BTW CE `BTWEffectManager` and `MilkBlock` (CC BY 4.0); the code is new.
- `gui/*`, `extras/CandleBlock.java`: menu layouts (hamper 3 by 3 at 62, 17; rename slots 27, 76, 134 at y 47; hopper slots 62, 60 and filter 80, 37), anvil as a crafting grid and the candle's three small flame particles follow BTW CE `HamperContainer`, `ItemRenameContainer`, `HopperContainer`, `CraftingGuiAnvil`, `CandleBlock` (CC BY 4.0); the code is new.
| `src/main/resources/assets/btcf/models/block/*_chewed_log_d*.json`, `*_log_spike_model.json`, blockstates of chewed logs and log spikes | Element models of chewed logs and log spikes | Box geometry read from BTW CE 3.1.1 `ChewedLogBlock.initModels` and `LogSpikeModel` (CC BY 4.0, BTW CE Team) | Our own JSON written by `tools/gen_log_models.py` from the box numbers; textures: spikes use the BTW stump textures; chewed logs use our own `*_chipped_log.png` (drawn by `tools/gen_chipped_textures.py`, no BTW pixels) |
| `src/main/resources/assets/btcf/textures/block/{spruce,birch,jungle}_work_stump.png`, `{spruce,birch,jungle}_work_stump_top.png` | Work stump textures for the other three woods | BTW CE 3.1.1 `assets/btw/textures/blocks/` (CC BY 4.0, BTW CE Team) | copied unchanged |
| `src/main/resources/assets/btcf/textures/block/smouldering_log_embers_overlay.png` | Ember overlay of the smouldering log | BTW CE 3.1.1 `assets/btw/textures/blocks/smouldering_log_embers_overlay.png` (CC BY 4.0, BTW CE Team) | copied unchanged |
- `core/nightmare/*`, `nightmare/*`: world stages, mob cap (100 and 130, raised in Blood Moons and eclipses here), night start, Blood Moon and eclipse schedule and the stage-scaled mob stats follow Nightmare Mode 1.1.6 by elmi2305 (MIT, `NMUtils`, `MinecraftServerMixin`, `EnumCreatureTypeMixin` and the mob mixins); the code is new. Nightmare Mode itself credits M.E.A. (Pot_Tx) and BTW CE Hostile Difficulty (Arminias) as inspiration. 
- Eclipse mob skins (`core/nightmare/EclipseRecolor`, `client/EclipseSkins`): the looks follow Nightmare Mode 1.1.6's eclipse textures (elmi2305, MIT), which are edits of Mojang's skins and so are not copied. The game makes its own at run time from the textures in the player's Minecraft; no picture is stored.
- `time/*`, `core/time/*`, `mixin/MinecraftServerPaceMixin`, `mixin/ServerLevelFreezeMixin`, `mixin/ServerChunkCacheFreezeMixin`, `mixin/LevelTicksFreezeMixin`, `mixin/LevelBlockEntitiesFreezeMixin`, `mixin/TimerMixin`: the world speed command and keys (`/tick rate`, `reset`, `freeze`, speed tests, the five keys R, G, V, F-as-H, N, `playerAffected`) follow the BTW add-on Master Of Time by Dravigen (`net.dravigen.master_of_time`, CC BY 4.0, https://github.com/BTW-Community/Master-Of-Time, read 2026-12-20). The code is new and works differently: it changes the server loop's tick length and skips the world's work when frozen, instead of the add-on's 1.6.4 timer patch. Add-on version read: 1.6.0.
- `textures/entity/fire_creeper/fire_creeper.png` is the Fire Creeper skin from Nightmare Mode 1.1.6 by elmi2305 (MIT), unchanged; `mob/FireCreeper` and `mob/BloodZombie` are new code from its numbers.
- `core/mea/*`, `mea/*`, the `Sensing*`, `TargetingConditions*` and `MeleeAttackGoal` mixins: Mobs Enhancement Addon (M.E.A.) 0.3.1 by Pot_Tx. Its `fabric.mod.json` declares `"license": "MIT"`; the repository has no LICENSE file. We read its source on 2026-12-19, after the project owner's OK, and wrote new code for 1.20.1: no M.E.A. code or assets are copied. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask.

## Source links
- Better Than Wolves Community Edition: https://github.com/BTW-Community/BTW-Public (CC BY 4.0, https://creativecommons.org/licenses/by/4.0/)
- Master Of Time: https://github.com/BTW-Community/Master-Of-Time (CC BY 4.0)
- Mobs Enhancement Addon (Pot_Tx): https://github.com/BTW-Community/Mobs-Enhancement-Addon (MIT)
- Nightmare Mode (elmi2305): https://modrinth.com/mod/nightmare-mode-btw (MIT)

## Third-party licences (MIT)
Files made by other authors that sit inside BTW CE's jar, and Nightmare Mode files, keep their licence. `docs/assets-register.tsv` lists each file with its licence. Mobs Enhancement Addon (M.E.A.) has no files here; its rules and numbers are re-written in new code, and its notice is listed below.

- Nightmare Mode: Copyright (c) 2026 elmi2305.
- Mobs Enhancement Addon: Copyright (c) Pot_Tx, https://github.com/BTW-Community/Mobs-Enhancement-Addon (MIT declared in its `fabric.mod.json`).
- Better with Mods: Copyright (c) 2016-2018 BeetoGuy, primetoxinz, BordListian.
- Create: Copyright (c) 2019 simibubi.
- Farmer's Delight: Copyright (c) 2020 vectorwing.
- Variant Crafting Tables: Copyright (c) 2022 Kitteh6660.
- Create: Crafts and Additions: Copyright (c) 2024 MRH.

The MIT licence text, which applies to each of the files above with the copyright line of its own author:

> Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
>
> The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
>
> THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
