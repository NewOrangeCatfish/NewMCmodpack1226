# Thread: port BTW food values and player death drops

Branch `claude/project-thread-ncmpxo`, base `dev`. Sources: BTW CE 3.1.1 (CC BY 4.0) decompiled with `tools/decompile_btw.sh` plus the server patch stubs. New code, no BTW code copied. Tags: (ran) measured, (read) read from source, (inferred) reasoning, (unknown) not checked.

## Result

Food values, eating rules, cake and the player death drops run on Forge 1.20.1 and are tested headless. (ran, after merging `dev` at `26daba1`) `./gradlew build`: 183 JUnit tests passed. `tools/run_gametests.sh`: "All 161 required tests passed", 14 of them new (`FoodDeathGameTests`). Not tested: the cake and eating feel in a client, the chopping block head path (no chopping block damage type exists yet), beacon respawn and squid possession (hooks only).

## Decisions (full text in `docs/DECISIONS.md`, Decision 5)

- `hunger_healed` is in vanilla shanks and means x3 points on the 0 to 60 scale. Mushroom, cocoa, seed foods (carrot, potato, pumpkin seeds) and high resolution foods (melon slice, mashed melon) are already in points. `data/food.json` carries a `points` field for every item. (read)
- Saturation (fat) comes only from the excess over 60: `excess * saturation / 3`, cap 20. The M1 thread had read this wrongly (gained points times saturation); `HungerModel.eat` and its tests are fixed, the M1 GameTest `eatingUsesThreePointsPerShank` now matches. (read, ran)
- No time based food spoilage exists in BTW. Foul food is made by the cauldron (heat port, already done there). (read)

## What was built

| Area | What | Where |
| --- | --- | --- |
| Data | `data/food.json` (43 BTW foods, 25 vanilla foods, cake, scale rules), `data/death-drops.json`; extractor with asserts on the decompiled stubs, `--check` mode | `tools/extract_food.py` |
| Rules file | `food_values.json` (68 foods, cake, death numbers), generated, `--check` mode | `tools/gen_food_rules.py` |
| Table | pure Java loader and records | `core/food/FoodTable` |
| Eating | `BtcfFoodData.eat(Item, ItemStack)` uses the BTW points and saturation; foods without an entry give nutrition x 3 and their own modifier | `player/BtcfFoodData` |
| Food properties | at common setup the `FoodProperties` of the 68 items are replaced (reflection on `Item.foodProperties`): nutrition shown as shanks rounded up, BTW effects (hunger 60 s at 50 % or 80 %, poison 5 s, regeneration 5 s), always edible, meat flag. Pumpkin seeds become food as in BTW | `food/FoodRules` |
| Food poisoning | no eating, no milk, no cake while the Hunger effect is active (BTW `canConsume`, `canDrink`) | `food/FoodRules.start` |
| Cake | 4 points per slice, saturation 4.0, 6 slices, vanilla cake use is cancelled; candles still go on | `food/FoodRules.cake` |
| Death | on player death: mystery meat (count `2 + fat level / 2`, rotten flesh with a bound beacon, cooked or burned meat when burning, nothing within 10800 ticks of a hardcore spawn assignment, nothing with a head-crabbed squid) and the head (1 in 40, looting, always with the battleaxe) | `death/PlayerDeathDrops`, `core/food/DeathDropMath` |

## Contracts for other threads

- `PlayerDeathDrops.boundBeacon` and `headCrabbedSquid` are `volatile Predicate<ServerPlayer>` hooks, default false. The beacon respawn thread and the squid AI thread set them.
- The chopping block head path checks the damage type id `btcf:chopping_block`. Whoever adds the chopping block damage type must use that id.
- The food table is keyed by item id, so a new food gets its BTW value by being listed in `data/food.json` (re-run both tools). Items that are not registered are skipped and counted in the log line `btcf food: N items carry BTW food values`.

## Tests (ran)

JUnit `FoodTableTest` (10): counts, x3 and raw-point classes, poisoning chances and durations, always-edible and meat flags, cake, head roll (5 of 200), meat window edges, meat kind priority, count by fat level. `HungerModelTest`: excess becomes saturation, no saturation below the cap, cap 20.
GameTests `FoodDeathGameTests` (14): food properties of beef, cookie, pumpkin seeds, rotten flesh, foul food; all 68 table items registered and edible; eating points for beef, carrot, mashed melon, mushroom, dried kelp (fallback); overeating makes fat; real eating (32 tick use) adds 15 points; food poisoning stops eating and milk; cake 4 points, 6 slices through the real use path; cake overflow saturation and poison block; mystery meat count by fat; no meat inside the window; beacon, squid and fire variants; relaxed mode cooked meat; heads by roll, looting and battleaxe, head owner name; a real `kill()` drops meat through the death event.
One existing test needed a change: `RegistryGameTests` compared food nutrition with the registry spec; it now takes the food table value where one exists.

## Not done and open

- Per damage source exhaustion, walking exhaustion, armor weight: not here (E7 unknowns).
- Ambient looting modifier (BTW `getAmbientLootingModifier`) not read; only the killer's looting counts. (unknown)
- Whether a vanilla 1.20.1 only food (sweet berries, dried kelp, honey, beetroot and so on) should get a BTW style value: no rule exists in BTW, they use nutrition x 3. (inferred)
- Wolf food value (`getWolfHealAmount`), zombie food flag and the animal feeding lists use the item data on the mob side; the flags are in `data/food.json` (`wolf_meat`, `zombies_consume`) but the mob port does not read them yet.
- Client: the vanilla HUD shows food / 3 shanks and no food preview. Needs a playtest.
- Feature rows in `docs/features/items.tsv` were not flipped: they are one row per item display name and the registry thread owns them.
