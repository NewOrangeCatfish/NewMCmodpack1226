# Thread: port BTW beacons and End Game (M5)

Branch `claude/project-thread-i8toym`, base `dev`. Sources: BTW CE 3.1.1 (CC BY 4.0) decompiled with `tools/decompile_btw.sh` and the server patch stubs. New code, no BTW code copied. Tags: (ran) measured, (read) read from source, (inferred) reasoning, (unknown) not checked.

## Result

Beacons, the respawn beacon, the arcane vessel (Vessel of the Dragon), the infernal enchanter, arcane scrolls and the soul urn builds run on Forge 1.20.1 and are tested headless. (ran, after merging `dev` at `e665e40`) `./gradlew test`: 193 JUnit tests passed (9 new, `EndgameRulesTest`). `tools/run_gametests.sh`: all End Game GameTests pass (28 new, batch `endgame`, `EndgameGameTests`); the only failure was `skeletonwalkstoaspiderandmountsit` (mobs thread), which also fails on clean `dev` at `f7c7526` (ran: 1 required test failed there too, 4 of 4 runs here). Nothing here was run in a client: beam, screen, models and sounds need a playtest.

## What was built

| Area | What | Where (`endgame/`) |
| --- | --- | --- |
| Beacon block | `btcf:beacon` (vanilla recipe replaced: glass, nether star, obsidian; vanilla `minecraft:beacon` recipe switched off). 13 kinds picked by the block under it, tags `btcf:beacon_base/<kind>`. Pyramid level 1 to 4, ranges 20/40/80/160, update every 80 ticks, sky rule (Nether: air or bedrock above) | `beacon/`, `logic/BeaconRules` |
| Effects | haste, fortune, looting, true sight, night vision, hellfire (ring of fire), nausea (skipped by creative and the full soulforged suit), ender antenna spawns, companion (global, no cooldown), jungle spider repel, magnetic pole, blight, dung drop, spawn anchor | `beacon/BeaconEffects`, `BeaconEvents`, `BeaconPotionEffect` |
| Magnetic points | every working non-decorative beacon is a magnetic point (iron and steel doubled), saved data `btcf_beacons` | `beacon/BeaconLocations` |
| Respawn beacon | right click binds (60 tick cooldown, level 4 plus wool knit gives wool boots), respawn range by level 160/2000/any in dimension/any dimension, spot search, fires `steel_beacon_respawn` and `beacon`. Sets `PlayerDeathDrops.boundBeacon` so mystery meat becomes rotten flesh | `beacon/RespawnBeacons` |
| Arcane vessel | 1000 xp cap, regular and dragon xp, spills 20 per orb dragon first, comparator `floor(total/1000*14)+(total>0)`, mechanical power use. Dragon orbs cannot be picked up by players | `vessel/` |
| Infernal enchanter | menu with scroll and item, costs by power (ladders 30 / 15,30 / 10,20,30 / 8,15,23,30 / 6,12,18,24,30), bookshelves in radius 8 must reach the cost, per item limits (`InfernalLimits`), fires `infernal_enchant` | `enchant/`, `logic/InfernalRules` |
| Arcane scrolls | `btcf:arcane_scroll`, enchantment in stack tag `BtcfEnchantment` (same as the mobs thread), one scroll per enchantment in the materials tab | `enchant/ArcaneScrollItem` |
| Soul urn | thrown, possesses the hit creature (+30 % speed, +50 % attack, soul hops on death), builds snow golem, iron golem and wither (overworld, bone and wither skulls) from tags `btcf:golem_heads` etc., loose soul otherwise. Dispenser behaviour | `soul/` |
| Soulforged suit | `SoulforgedArmor` (plate and special families) helper used by nausea and spectacles checks | `SoulforgedArmor` |
| Client | beacon beam renderer (vanilla renderer, tinted), plain screen for the enchanter | `client/` |

Also: `BtcfItems.overrideFactory` (same idea as `BtcfBlocks.overrideFactory`), `data/recipes_extra/<namespace>/<name>.json` for hand-written recipes (the recipe generator owns `data/*/recipes`, so `tools/generate_recipes.py` now merges this folder and `--check` stays green), a `endgame_arena` GameTest structure.

## Tests

- JUnit: ranges, pyramid levels, magnetic tables, respawn range rules, infernal ladders and limits (ran).
- GameTests: pyramid levels 1 to 4 per kind, broken pyramid, sky, range, haste/looting/fortune/night vision/true sight application, hellfire ring, steel bind and respawn (range 1500 ok, 2500 out), death with a bound beacon drops rotten flesh, vessel absorb/spill/comparator, enchanter costs and apply, scroll tag, urn possession, snow golem, iron golem, wither (ran).
- Test hook: the GameTest arena is far underground, so `BtcfBeaconBlockEntity.forceSky` pins the sky check.
- A golem test mistake worth knowing: vanilla spawns a golem the moment the head is placed on a finished body, so tests place the head first.

## Not done or not tested

- Client: beam colours, enchanter screen, vessel and enchanter models (the generated enchanter model is a full cube, its shape is half height) need a playtest. (unknown)
- Ender antenna spawns and blight spread: only the chance tables are unit tested. (unknown)
- Possession: speed, attack and the soul hop are tested; per species behaviours are not done. Nether growth from souls not done.
- Dragon xp: orbs near a dying dragon are marked and cannot be picked up; the hopper and soul conversion path is not done.
- True sight and ender spectacles only mark the effect; the spawn chunk particle view is client side and not done.
- Steel tools and armor stats come from the blocks and items thread; no extra End Game behaviour was added there.
