# TINKERS_JAVA: the Java and data btcf adds to Tinkers' Construct

Thread "Build Tinkers Java for the tech tree", branch `claude/project-thread-okchcl` (from `claude/modpack-tech-tree`). Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What was built

| Piece | Where | State |
| --- | --- | --- |
| `btcf:shovel_head` (a normal head part: every material with head stats works) | `tinkers/TinkersRegistry`, model `models/item/shovel_head.json`, art `tools/gen_tinkers_assets.py` | (ran) registered, builds shovels |
| `btcf:shovel` (shovel head + tool handle + tool binding, like the pickaxe; NOT the mattock) | `TinkersRegistry`, tool stats `data/btcf/tinkering/tool_definitions/shovel.json`, station layout, tags | (ran) built with 4 head materials, digs dirt, not stone |
| Gold, sand and red sand casts of the shovel head, part builder recipe, table casting, cast making | `data/btcf_tinkers/recipes/**`, cast tags in `data/tconstruct/tags/items/casts/**` | (ran) all 12 recipes load; (unknown) the casting itself in a smeltery |
| Blood as a Tinkers material `btcf:nm_blood` from `btcf:nm_blood_ingot` | `data/btcf/tinkering/materials/{definition,stats}/nm_blood.json`, recipe `btcf_tinkers:materials/nm_blood_ingot` | (ran) head stats read back as 1200 uses, speed 8, damage 3, diamond level |
| Dragon bone as a Tinkers material `btcf:dragon_bone` from `iceandfire:dragonbone` (a better bone) | `.../nm_blood` twin files, all behind `forge:mod_loaded iceandfire` | (read) data only; (unknown) Ice and Fire is not in our runs |
| `btcf:dragon_bone_club` (bone club +0.5 damage, 30 uses instead of 20), recipe two dragon bones, always registered | `techtree/TechTreeItems`, `data/recipes_extra/btcf/dragon_bone_club.json` | (ran) item and attributes tested; (unknown) the recipe with Ice and Fire |
| Beginner 2x2 shovel (flint or stone piece over a stick) | `tools/techtree_v2.py`, `btcf_techtree:tconstruct/beginner_{flint,stone}_shovel` | (ran) the result's `tic_materials` list reads back through Tinkers and gets 85 uses |

Pig iron was not added (owner: later). Blood tools `btcf:nm_blood_pickaxe/axe/shovel/hoe/sword` stay registered with no recipe, so found ones still work; `StoneZombie.TOOLS` is unchanged because the item ids did not change. Blood armour keeps its recipes.

## How it is wired (and why btcf still runs alone)

- `build.gradle`: `compileOnly renamer.dependency(...)` for Mantle 1.11.128 (`maven.modrinth:Cg6Uc79H`) and Tinkers 3.12.1.231 (`maven.modrinth:rxIIYO6c`). modmaven.dev answers for Mantle but has **no** 1.20.1 build of Tinkers (its `maven-metadata.xml` ends at 1.12.2), so the Modrinth maven is used, like JEI. The jars are never bundled and not on the dev runtime classpath. Several `renamer.dependency` calls work (tasks `_rename_dep_0..2`); the old comment about only one call was wrong for this Gradle (ran).
- `mods.toml` lists `tconstruct` and `mantle` as optional dependencies with ordering AFTER, so btcf is built after them when they exist.
- Everything that names a Tinkers class sits in package `btcf.tinkers`. `BtcfMod` calls only `TinkersCompat.register(bus)`, which checks `ModList.isLoaded("tconstruct")` before touching `TinkersRegistry`. (ran) The whole GameTest suite passes without the mods except one known flaky test (below).
- Data that only Tinkers reads (`data/btcf/tinkering/**`, `data/tconstruct/tags/**`) is ignored without it. Tinkers recipes sit in their own namespace `btcf_tinkers` with `forge:mod_loaded` conditions (the `btcf` recipe namespace is owned by `tools/generate_recipes.py`).

## How to run the real mods headless (new, it works)

Tinkers 3.12.1 and Mantle 1.11.128 have no Mixins, so they run in the dev runtime. The jars from Modrinth use SRG names and crash the dev runtime (`NoSuchMethodError ...m_135827_`), so use the renamed copies Gradle writes:

```
./gradlew compileJava --no-daemon
cp build/minecraftforge/renamer/renamed/rxIIYO6c-3.12.1.231-renamed.jar run/mods/TConstruct-renamed.jar
cp build/minecraftforge/renamer/renamed/Cg6Uc79H-1.11.128-renamed.jar run/mods/Mantle-renamed.jar
tools/run_gametests.sh
```

Look for `TINKERS GAMETESTS RAN WITH THE MOD` and `TINKERS MEASURED` in the log. Without the jars the 8 tests in batch `tinkers` log SKIPPED and pass, so a green run without the mods says nothing about Tinkers. (Create and Citadel still do not load: their Mixins fail, so Create, Mekanism and Ice and Fire stay `needs-playtest`.)

## Measured with the real mod (ran, headless server, Tinkers 3.12.1.231 + Mantle 1.11.128)

- Shovel head material, durability / mining speed / attack, dirt dig speed, stone dig speed: flint 85 / 3.5 / 2.25 / 3.5 / 1.0; stone 130 / 4.0 / 2.0 / 4.0 / 1.0; iron 250 / 6.0 / 3.0 / 6.0 / 1.0; blood 1200 / 8.0 / 4.0 / 8.0 / 1.0 (hand dig speed is 1.0).
- Blood head stats: 1200 durability, mining speed 8.0, attack 3.0, tier level 3 (diamond).
- The `tic_materials` NBT guess of the beginner recipes (pickaxe, hand axe, shovel) is right: Tinkers reads `[flint, wood, wood]` back and the initialised tool has 85 durability.

## Bug found with the real mod and fixed

- **Wood kept its head stats**: the tech tree wrote a copy of Tinkers' `materials/stats/wood.json` without the head entry, but Tinkers merges stat files from all packs key by key (`MaterialStatsManager.parse`), so nothing was removed and wooden heads still worked (a wood head shovel had 60 durability). Now the pack file is `{"stats": {"tconstruct:head": null}}` (null removes the entry) and `techTreeMaterialRulesHoldInRealTinkers` checks it, plus copper not craftable and cactus hidden. The generator (`tools/techtree_v2.py`) is fixed to write the same.

## Failures that only show with Tinkers installed (ran, all expected, tests assume no mods)

With the two jars in `run/mods` five older tests fail, none of them in the Tinkers batch: `vanillaTypedRecipesLoadWhenTheirItemsExist` (the Tinkers-only pack removes the vanilla tool recipes on purpose), `everyCustomRecipeParses` (118 of 116: the pack adds two stoked crucible recipes), `blueprintExistsAndTinkersPackIsAbsentWithoutTinkers` and `packLoadsExactlyWhenItsModIsInstalled` (pack is selected when Tinkers is there; the second also expects the dense gold ore melting recipe, which Tinkers gates on a non-empty `forge:ore_rates/dense` tag that nothing fills, so that rule never fires), `networkRoundTrip` (553 recipes, counts the extra ones). They should become mod-aware before anyone runs the suite with mods as a gate.

## Not done, owner or playtest needed

- A player in the game: the shovel's look (own placeholder art, tinted grey base, the pickaxe's handle, binding and modifier layers are reused by path), the part builder and tinker station screens with the new pattern icon, the smeltery casting, creative tab entries. (unknown)
- Tool leveling, diamond and emerald upgrades: not touched. The owner's last message says not to add the diamond and emerald upgrade; the v2 pack still carries `tools/modifiers/upgrade/{diamond,emerald}` (3 diamonds, 3 iron, 3 creeper oysters / 3 emeralds). Left as is, owner to say.
- The dragon bone club is not in the club advancement tag yet (`btcf:tools/weapons/melee/clubs` is generated by `tools/extract_tags.py`).
- Dragon bone in a Tinkers pickaxe is possible (like bone). Owner said dragon bones only make the club and a bone-style material before the dragon dies; the material is that. Say if heads of it should be blocked.
- Broken-shovel art is a quick chip out of the head; no `blocking` model (a shovel does not block).
