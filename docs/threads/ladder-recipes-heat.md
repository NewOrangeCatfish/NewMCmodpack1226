# Pickaxe ladder check: recipes and heat

Test branch `claude/project-thread-us9zzj`. **Do not merge**: the ladder is a tech tree change the owner has not approved. Tags: (ran) measured in a headless server with Tinkers' Construct 3.12.1.231, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Verdict

Every head from copper to adamantium can be melted, mixed and cast with what the player has by then, **with the changes below**. No step needs a later metal. (ran)

## Needed changes (without them a step fails)

| Change | Why |
| --- | --- |
| Alloyer recipe from seared bricks (tested: `B B / BGB / BBB`, B = seared brick, G = seared bricks block) | Its own recipe needs scorched bricks from the Nether (read). Bronze is before iron. |
| Melter without the iron ingot (`BGB / BBB`) | Copper comes before iron (read). |
| Steel alloy: deep iron + manganese | Tinkers has no steel alloy of its own (read). |
| Lower the Nether temperatures (table below) | Coal is 800, lava is 1000. |
| Tin ingot and bronze ingot items tagged `forge:ingots/tin` and `/bronze` | Tinkers hides the bronze alloy and material without them (read). Mekanism in the pack has both (inferred). |
| Soulforged pickaxe takes a `tconstruct:pick_head` with `{Material:"btcf:adamantium"}` | Done with our own recipe format, no Java. (ran: adamantium crafts, netherite and no head are refused) |
| `btcf:soulforged_steel_ingot` out of `forge:ingots/steel` | Otherwise it melts into Tinkers steel (read). |

## Recommended changes

1. **Bronze batch 30 + 10 → 40** instead of Tinkers' 270 + 90 → 360. With the stock batch, 2 copper + 1 tin gives nothing and the player needs 3 copper (ran). With 30 + 10, 2 copper + 1 tin casts a head (ran).
2. **Ancient debris as plain melting, 90 mB each.** Tinkers' ore melting gives 120 mB per debris in the melter (ran), so 2 debris make 1.33 heads. 2 are still needed for the first head.

## Temperatures

| Metal | Today | Use | Heat |
| --- | --- | --- | --- |
| tin (melt) | 225 | 225 | coal |
| copper (melt) | 500 | 500 | coal |
| gold (melt) | 700 | 700 | coal |
| bronze (alloy) | 700 | 700 | coal |
| iron (melt) | 800 | 800 | coal |
| deep iron, manganese (melt) | new | 800 | coal |
| steel (alloy) | new | 800 | coal |
| steel (ingot melt, cast) | 950 | 800 | coal |
| cobalt (melt) | 950 | 950 | lava |
| mithril, ardite, adamantium (melt) | new | 1000 | lava |
| manyullyn (alloy, ingot) | 1200 | 1000 | lava |
| ancient debris (melt) | 1175 | 1000 | lava |
| netherite (alloy, ingot) | 1250 | 1000 | lava |

Equal temperature is enough: iron melts on coal, mithril on lava (ran). Remelting steel, manyullyn and netherite ingots or tool parts was not tested (unknown).

## Alloys and amounts (one head = 180 mB)

| Head | In | Result |
| --- | --- | --- |
| steel | deep iron 10 + manganese 10 | 20 |
| manyullyn | cobalt 10 + ardite 10 | 20 |
| netherite | debris 10 + gold 40 | 10 |

A netherite head: 2 ancient debris + 8 gold ingots (ran). Gold is at Tinkers' own ratio.

## Fuel

- Coal heat: a seared heater with furnace fuel. A lava bucket in the heater is still only 800 (ran: cobalt does not melt).
- Lava heat: lava in a seared fuel tank (8 seared bricks + 1 glass) under the melter or alloyer.
- The glass needs no Nether: a coal melter turns sand into molten glass, the basin casts `tconstruct:clear_glass`, and it crafts the tank (ran).
- Cobalt is the first metal that needs lava, so the player needs a bucket (iron) and this tank.
- Lava used: single-melter head about 200 mB, manyullyn 450 mB, netherite 650 mB, from 4000 mB tanks (ran).

## The reported dead end before the Nether

Not there on `dev`: grout and the grout block cook in the brick oven, and the melter takes a seared bricks block instead of glass (ran, `EarlyMelterGameTests`, 3 of 3). `main` still has the old gauge-and-iron melter and no oven recipe (read).

## What ran

- `LadderGameTests`: real heater or fuel tank, melter, alloyer (fed by two melters), faucet, casting table and pick head sand cast. Heads cast: copper, bronze, iron, deep iron, steel, cobalt, mithril, manyullyn, netherite, adamantium (ran).
- Crafting through the server's recipes: melter, alloyer, heater, table, faucet, fuel tank, blank sand cast (3 sand give 12, the pack's recipe) (ran).
- With `REAL_MODS=all`: 31 of 31 filtered tests passed, including `craftingClashes` (ran). `run_gametests.sh` then reports FAILED because the filter leaves out its real-mod marker test.
- The full test suite was not run on this branch.

## Stand-ins and limits

- Music discs stand in for tin, manganese, deep iron, mithril, ardite and adamantium ore; other Tinkers fluids (tungsten, chromium, silver, platinum, cadmium) for their molten forms.
- Head stats of the four new materials are placeholders.
- Not tested: a person in the screens, the soulforge block itself (only its recipe match), the Tinker station assembling each pick, part builder use for sand casts (recipe loads), ore drops.

## For other checks

- Iron: raw iron gives 13 mB in the melter (the pack's BTW amounts), so one head takes 14 raw iron. Raw copper and raw cobalt give 120 mB each (ran).
- Sledge and vein hammers need a Tinkers' Anvil made of 3 metal blocks. Bronze blocks count, iron and copper do not, and the new metals would need adding (read).
- Without the soulforged tag, the pack's Mekanism recipes that take `forge:ingots/steel` accept only Mekanism steel (inferred).
- Melting a soulforged pickaxe in the stoked crucible returns 3 steel ingots; the adamantium head is lost (read).
