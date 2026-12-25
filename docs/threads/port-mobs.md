# Thread: port BTW mobs and villagers

Branch `claude/project-thread-sxda4d`, base `dev`. Sources: `data/mobs.json`, `data/trades.json`, `docs/vanilla-changes/mobs.md` (BTW CE 3.1.1, CC BY 4.0). New code, no BTW code copied. No Minecraft or BTW assets committed.

## Result

Mobs and villagers run on Forge 1.20.1. Build and tests (ran, after merging `dev` at `ed69b6c`): JUnit and 20 GameTests, see "Test evidence". Needs a playtest: all rendering (dire wolf model, villager clothes), real spawning, feel of AI.

## What was built

| Area | What | Where |
| --- | --- | --- |
| Dire wolf | New `btcf:dire_wolf` (40 health, speed 0.45, attack 6, follow 32, 0.9 x 1.2). Targets players (32), villagers, chickens, cows, pigs, sheep (16), no line of sight needed. Leap, melee, wander. Spawn egg. | `mob/DireWolf`, `mob/BtcfMobs` |
| Wolf infection | A wolf that eats rotten flesh (hand fed, or loose item on the ground) turns into a dire wolf after 12000 + rand(12000) ticks. Saved with the wolf. | `mob/AnimalEvents` |
| Jungle spider | New `btcf:jungle_spider` (10 health, 0.7 x 0.5, no fall damage, no jockeys). Bite: poison 1/3/7 s on easy/normal/hard plus hunger 30 s. Spawns on leaves above sea level - 5 in jungles, weight 2, group 1 (biome modifier + spawn placement). | `mob/JungleSpider`, `data/btcf/forge/biome_modifier/jungle_spider.json` |
| Vanilla mob stats | 38 attribute values on 23 vanilla mobs (squid 20 health too) from `data/mobs.json` (cow 15 health speed 0.2, wolf 0.45 / 20 / 4, iron golem 100, witch 26, enderman 40 / 7, ...). Wild wolf max health reset to 20 on join (vanilla forces 8). | `btcf_data/mob_attributes.json`, `mob/MobModEvents` |
| Drops | 33 rules (data pack folder `btcf_mob_drops`, so packs can override). A rule removes listed vanilla drops and rolls BTW's: counts by dice and looting, chances, cooked or burned meat when burning, arcane scroll chance per player kill. Items that are not registered yet are skipped. | `mob/MobDropManager`, `mob/DropRoll`, `AnimalEvents.roll` |
| Animal hunger | Cow, mooshroom, pig, sheep, chicken, horses, wolf, ocelot carry a saved hunger state (level 0 fed, 1 famished, 2 starving, 24000 ticks per step, babies 2x). Hand feeding and loose food refill it, cows, sheep and horses graze grass, healing 1 health per 24000 ticks while fed, starving damage, slower when hungry, meat and hide drops scale with hunger. | `mob/AnimalHunger` (pure), `mob/HungerCap` |
| Villagers | `btcf:villager` extends the vanilla villager. Vanilla villagers become it when they join a level (same data and uuid). Five professions (farmer, librarian, priest, blacksmith, butcher) with their own point of interest types that match no block, so there are no job sites and an adult villager picks a profession itself. Trade levels 1 to 5, experience 5, 7, 10, 15, 20, a level-up trade per level, mandatory trades, at most 8 offers, weighted draws (weight x trade level / current level), variants, enchant trades, arcane scroll trades. Level-up takes 40 ticks after the level-up trade is used with full experience. | `villager/*` |
| Trade data | 145 trades (213 concrete offers after variants) in 5 files under `data/btcf/btcf_trades/`, loaded by a reload listener so packs can override. 110 of the 213 are playable today (all items exist); the other 103 wait for their BTW items. | `tools/gen_mob_resources.py` |
| Client | Renderers for dire wolf (own wolf-shaped model on the vanilla wolf texture, scaled 1.5), jungle spider (vanilla spider texture, scale 0.5), villager (vanilla renderer). No BTW textures yet. | `client/BtcfClientMobs` |
| Lang | English names for the entities, professions and spawn eggs. | `assets/btcf/lang/en_us.json` (merged with the power thread's keys) |

## How it fits other ports

- BTW item and block ids are `btcf:<snake_case of the BTW field name>` (for example `btcf:raw_liver`, `btcf:nitre`, `btcf:arcane_scroll`, coloured ones `btcf:candle_red`, `btcf:wool_knit_brown`). The blocks and items port must use these names for trades and drops to light up; nothing breaks if it does not, those entries are skipped and counted in the log line `btcf trades: ... playable now`.
- Contract with the items port: the arcane scroll is `btcf:arcane_scroll` and carries the string tag `BtcfEnchantment` (an enchantment id such as `minecraft:looting`).
- Burned meat is `btcf:burned_meat`; wolf, horse, mystery meat and mutton items are `btcf:raw_wolf_chop`, `btcf:cooked_wolf_chop`, `btcf:raw_cheval`, `btcf:cooked_cheval`, `btcf:raw_mystery_meat`, `btcf:cooked_mystery_meat`, `btcf:raw_mutton`, `btcf:cooked_mutton`. Where 1.20.1 has the item (mutton), the drop uses the BTW id when it is registered; today it is skipped. (inferred: choose between vanilla and BTW mutton when items land)
- `MobRules` holds the difficulty parameters this port reads (`ShouldAnimalsStarveToDeath` true, `ShouldBurningAnimalsDropCookedMeat` false, `AreJungleSpidersNeutral` false, jungle spider poison multiplier 1). M1 can replace the constants with real lookups.
- Spawn weights of vanilla mobs per biome (`mobs.json` spawn_lists) belong to the worldgen port, not here. Only the jungle spider spawn is done here.

## Test evidence (ran)

- JUnit (pure logic and the trade files): `AnimalHungerTest` (8), `DropRollTest` (3), `TradeRulesTest` (5), `TradeDataFilesTest` (4): trade counts per profession 34, 32, 18, 26, 35 and per level equal `data/trades.json`, 145 top level and 213 concrete trades.
- GameTests (18 new, class `MobGameTests`): data loaded (33 drop rules, 38 attributes, 145 trades); dire wolf stats; jungle spider stats, poison and hunger bite, no fall damage; vanilla mobs have BTW attributes; biome modifier loaded; hungry animal levels up and slows; loose food feeds a hungry cow; starving cow takes damage; fed cow drops beef and no leather; starving cow drops no meat; drop formulas (dice, looting, hunger scaling, burning, chance with looting); wolf eats rotten flesh and turns into a dire wolf; vanilla villager becomes a BTW villager; every profession offers 1 to 8 legal trades; level-up through the level-up trade (xp, level, new trades, offer cap); mandatory trades give no experience; trades survive save and load; unemployed adult villager takes a BTW profession.
- First GameTest run failed because two PoiTypes with the same values count as one object (fixed with different ticket counts) and the wolf health test caught vanilla's 8 (fixed). Final run: `All 20 required tests passed` (2 skeleton + 18 new).

## Not done, or only approximated (be honest)

1. AI behaviours not ported: dire wolf shade seeking, sun restriction, howling, barricade breaking, light preference; wolf, ocelot and creeper AI changes; zombie barricade breaking and secondary attack; skeleton mount and arrow behaviour; witch spawn behaviour; villager breed behaviour; squid possession and head-crab; animal kick; pig and chicken grazing rules; cow to mooshroom on mycelium; chicken laying timer; sheep wool growth. (unknown how many of these `data/mobs.json` decodes)
2. Head drops (creeper, skeleton, zombie): the trigger was never traced in the data, so none. Silverfish, slime, giant, ender dragon and bat rare drops are left as vanilla.
3. Movement speed of spider, silverfish, blaze, pigman, magma cube, enderman, bat and villager is not copied: the 1.6.4 values (0.8, 0.6, 0.7, 0.5) are on another scale than 1.20.1. (inferred, not checked in a running game)
4. Hunger numbers that the data does not hold are guesses: food value per item (6000 x 2), speed penalties (-10 percent famished, -25 percent starving), healing only while fully fed, feeding rule (hand feeding goes to hunger first, then vanilla breeding), cap on stored food. (inferred)
5. Trades: max uses 7 per offer, daily restock at dawn, price multiplier 0, the level-up trade of a level is always added when the level starts, `condition` flags and effects (sounds, world events 2257 and 2288) are not applied. Villager profession textures are missing (vanilla clothes do not exist for `btcf` professions), so villagers render with the missing-texture pattern until art lands. (inferred)
6. Cave spider and squid are the vanilla entities with BTW drops and stats (cave spider 12 health, no spider eyes; squid 20 health, ink sacs 1 + rand(3+looting), gland chance), not new entity classes. Squid possession and head-crab behaviour is not decoded and not done. (read, inferred)
7. Dire wolf is in no spawn list, as in BTW (read). Spawn egg exists for testing.
8. `docs/features/classes.tsv`: DireWolfEntity, JungleSpiderEntity, BTWCaveSpiderEntity, BTWSquidEntity, TradeList are `wip`; the five profession classes are `ported-differently` (one class, five professions). Nothing is `done`: all need a playtest of rendering and behaviour.

## Next

- When the items port lands: run the tests again and read the log line `btcf trades: ... playable now`; the number should rise to 213. Reconcile names with `tools/gen_mob_resources.py` (one place: `item_id`).
- Pick up the AI list in point 1, starting with the zombie, skeleton and creeper changes (they matter most for the game's feel).
- Playtest: dire wolf model, jungle spider on leaves, villager trading UI with the custom xp thresholds (the vanilla progress bar uses vanilla thresholds).
