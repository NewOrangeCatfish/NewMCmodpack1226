# Moving items in Create: measured, nothing built (2026-12-27)

Asked: make the server cheaper at moving items (belts, funnels, chutes, mechanical arms, depots, vanilla and btcf
hoppers) with no item ever lost, duplicated, or moved at another speed or in another order. Build only clear gains.

**Result: no fix built.** The one job worth cutting, vanilla hoppers, barely exists in this pack. The rest is small or
could only be cut by caching what is around a belt, which risks items moving differently.

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Scene

A local scene (not committed) with 64 copies of: two 10-long belts fed and emptied by funnels, two chute columns, a
vanilla hopper chain, 8 idle vanilla hoppers, 4 idle btcf hoppers, two arms passing a stack between depots and one arm
whose output is full. Full pack, OAT on, view distance 12, 1200 warm-up and 2400 measured ticks, one profiled run on a
4-core cloud machine. Tick average 10.75 ms of the 50 ms limit (ran).

| Block entity | In the scene | ms per tick | ns each |
|---|---|---|---|
| Create belt (segments) | 1280 | 1.45 | 1133 |
| vanilla hopper | 768 | 1.42 | 1855 |
| funnel | 256 | 0.39 | 1536 |
| chute | 256 | 0.34 | 1309 |
| mechanical arm | 192 | 0.26 | 1370 |
| depot | 256 | 0.20 | 779 |
| btcf hopper | 256 | 0.13 | 512 |

Times include the timing hook itself (ran).

## Why nothing was built

- **Vanilla hoppers.** Real waste is there: the pickup area's boxes are worked out again on every look (about 18% of
  hopper samples, ran), and streams are used where a loop would do. But the pack switches the vanilla hopper and hopper
  minecart recipes off (`data/minecraft/recipes/hopper.json` is `forge:false`, read), and no btcf recipe, trade or
  structure gives one (searched the source, read; vanilla loot tables not checked, inferred). A speed-up would change
  nothing for a player. The pack's own hopper is already cheap.
- **Belts.** About half of the time is walking the item list, a quarter is the shared kinetic upkeep that "Speed up
  Create's machines" covers, and about a quarter is looking up what is above and ahead of the belt. Only that last part
  could go, by remembering blocks across ticks: at most about 0.35 ms here (inferred), and a stale answer moves an item
  wrongly.
- **Funnels, chutes, arms, depots.** Each under 0.4 ms with hundreds placed. No single waste stands out.

## For whoever measures Create next

The `create` scene, and any scene that places `minecraft:hopper`, counts a load a player of this pack cannot build. Use
`btcf:hopper`.

## Not checked

- Frame rate and the client side of belts.
- A base a person built; items lying loose in the world (entities, not a Create mechanism).
