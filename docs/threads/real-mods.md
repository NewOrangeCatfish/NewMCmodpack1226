# Real mods, run headless (thread "Test with the real mods")

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Result

All four mods now load next to btcf in the headless GameTest server, one at a time and all together. (ran)

| Mod | Version |
| --- | --- |
| Create | 6.0.8 (with Flywheel, Ponder, Registrate, MixinExtras) |
| Mekanism | 10.4.16.80, core module only |
| Tinkers' Construct | 3.12.1.231, Mantle 1.11.128 |
| Ice and Fire CE | 1.2.7 (with Uranus, Jupiter, Cloth Config, Architectury) |

## How to run

```
REAL_MODS=all tools/run_gametests.sh
REAL_MODS=create tools/run_gametests.sh      # or tinkers, mekanism, iaf, or a comma list
```

- The jars come from the Modrinth maven into the Gradle cache. Nothing is committed.
- The script fails if a requested mod did not load, or if a recipe, tag, loot table or advancement failed to parse. The one exception is Ice and Fire's own `iceandfire:delight/*` recipes, which need Farmer's Delight and carry no condition (their bug, harmless).
- How Create was made to load: its refmaps are remapped like Ice and Fire's, its jar-in-jar folder is cut out, and the four libraries are renamed and added as plain jars (`build.gradle`).

## What was broken and is fixed

| Found with the real mods | Fix |
| --- | --- |
| With Tinkers, the BTW stone pickaxe, axe, shovel and hoe recipes still worked (they are wrapped in a difficulty condition, the generator skipped them) | switched off like the other vanilla tool recipes |
| With Tinkers no vanilla tool can be crafted, so the stone tool achievements and everything behind them were stuck | the 9 tool achievements also take the Tinkers tool; iron and diamond ones need that tool tier (`min_tier` in `btcf:item_obtained`) |
| Ore conversion, the netherrack rule, snow shoveling, obsidian creeper and obsidian fish, and the companion did not see Tinkers tools | `item/ToolKinds` asks tool actions and the tool's tier |
| Ice and Fire's gorgon immunity tag failed to load (it names `#c:bosses`, which Forge does not have), so the list was empty | btcf adds `c:bosses` = `#forge:bosses` |
| The Ice summoning crystal was uncraftable (`forge:gems/sapphire` is empty) | it takes `iceandfire:sapphire_gem` |
| Create hopper, turntable and pulley: the BTW logic inside saw a new block state only on the next tick | the host passes it on at once |
| The dev classpath did not resolve here (Maven Central 404s the LWJGL natives) | they come from Mojang's library server |

## What the tests cover

- `RealModsGameTests`: every tech tree recipe loads (or is gone when switched off) and every ingredient matches a real item; no btcf recipe lost an ingredient; a gated vanilla or Ice and Fire item has no second recipe; Mekanism, Create and Tinkers gates read from the live recipe list.
- `RealCreateGameTests`: Create shafts drive the hopper, turntable and mill stone; the hopper save works with and without Create; the hand crank turns at 16 RPM; the dynamo powers a Mekanism machine.
- `RealTinkersGameTests`: BTW rules see Tinkers tools; the tool achievements take them.
- The older tests run with the mods too. A few were made aware of the mods (they counted recipes or advancements, or powered Create machines with BTW axles).

## Not tested (unknown)

Anything on the client: rendering, screens, JEI, tooltips. Also Create contraptions, Mekanism pipes and factories in play, casting in a Tinkers smeltery, dragons and Ice and Fire world generation, and a real player earning the achievements.

## Open, not changed

- Tinkers tools cannot be placed in the world like BTW placed tools (only vanilla-style tiered tools and chisels can).
- The sword block and the infernal enchanter were not checked against Tinkers tools.
- `local build` note: Maven Central sometimes answers 404 through the cloud proxy. Deleting `~/.gradle/caches/modules-2/metadata-*` and retrying works.
