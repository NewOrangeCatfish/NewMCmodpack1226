# Thread: port BTW mobs, part 5

Branch `claude/mobs-part5`, base `dev`. Continues `port-mobs.md` to `-4`. Source: BTW CE 3.1.1 (CC BY 4.0), read from `work/src` and the patch decompiler (`class_944` cow, `class_946` mooshroom, `class_1402` bat, `class_980` spider). New code.

## What was built

| Area | Where | Notes |
| --- | --- | --- |
| Cow milk | `mob/CowMilk` | (read) A fully fed adult cow counts 24000 ticks and then holds milk (and gets one hunger tick faster while it counts). A bucket on a cow without milk does nothing (vanilla gives milk every time), with milk it fills the bucket and startles the cow. A cow hurt by something squirts its milk away (not mooshrooms). Turning famished empties it. A new adult cow starts with a random count of 0 to 30000 and holds milk at once if that is 24000 or more. State in the entity's persistent data (`btcf_got_milk`, `btcf_milk_count`). Parameter `ShouldIncorrectMilkingStartleCows` is `MobRules.incorrectMilkingStartlesCows`, default off. |
| Udder | `client/CowUdder`, packet `MobNetwork.Milk` | (read) `CowUdderModel` + BTW CE `cow_udder.png`: a full cow draws the bigger udder box. Unseen, needs a playtest. |
| Cow to mooshroom | `ai/Grazing` | (read) Cows may graze mycelium and a cow that eats it becomes a mooshroom. |
| Bat | `mob/BatRules`, `AnimalEvents.batWing` | (read) The drop rule file only held the first wing; the second one comes when `rand(4) - looting <= 0`. The rest of the BTW bat patch (health 6, volume 0.1, quiet idle while hanging, spawn below sea level with the light and coin flip rule, not pushable, no fall damage, hurt wakes it) is what vanilla 1.20.1 already does, and the 1.20.1 bat model is the modern one `ModernBatModel` copies, so nothing else is code. `attractsLightning` is false in BTW as in vanilla. |
| Spider web art | `client/SpiderWebRenderer` | (read) `SpiderWebRenderer` + BTW CE `spider_spit.png` (a camera facing half block square). |
| Jungle spider eyes | `BtcfClientMobs` | (read) `doEyesGlow` is false for the jungle spider: its renderer drops the eyes layer. |
| Wolf skin | `AnimalEvents.visualLevel` | (read) `WolfRenderer`: a wild wolf that is starving **or has a target** wears the starving wild skin. The server now sends level 2 to the client for a hunting wild wolf (separate from the real hunger level and speed). `wolf_possessed_eyes.png` belongs to possession (End Game). |
| Witch spawn | `mob/WitchSpawnEvents` | `WitchSpawnRule` now runs on `MobSpawnEvent.PositionCheck` for natural and chunk generation spawns of witches (spawn eggs, spawners, commands and structures such as swamp huts are not touched). |

## Not done

1. `SpiderRenderer` / `CaveSpiderRenderer`: only the eyes rule; the vanilla spider textures stay.
2. `squirtMilk` places BTW milk fluid or fills a placed bucket; there is no milk fluid block here, so the milk is just lost with a splash. The piston squirt is not ported.
3. Mutant births (cow with possession) need the End Game possession.
4. Everything visual needs a playtest: udder, web sprite, wolf skin switch, jungle spider eyes.

## Test evidence (ran)

See the PR description and STATE.md.

## Herbivore food check (later, coordinator ask)
- Straw: already in `btcf_data/animal_foods.json` (herbivore list, 1600 raw) since part 2, times the species multiplier (cow, horse 3200, sheep 4800). BTW `StrawItem.setHerbivoreFoodValue(1600)` and `BTWTags.lowQualityHerbivoreFoods = straw` (read). Pigs and chickens do not eat it.
- Wicker: BTW has no herbivore value for wicker (`WickerPieceItem` and the wicker blocks only set buoyancy, burn time and campfire rules) (read), so cows and sheep get nothing from it.
- New GameTest `strawIsLowQualityHerbivoreFood` (ran, passed): straw values per species, wicker gives 0, straw is in the `btcf:herbivore_foods/low_quality` tag. Build 315 JUnit, 636 GameTests passed.
