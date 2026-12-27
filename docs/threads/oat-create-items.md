# Moving items in Create (2026-12-27)

Asked: make the server cheaper at moving items (belts, funnels, chutes, mechanical arms, depots, vanilla and btcf
hoppers) with no item ever lost, duplicated, or moved at another speed or in another order. Build only clear gains.

**Built one fix, `create.vaultsearch`.** It helps one case: filtered funnels and chutes searching big storage. Belts,
arms, depots and ordinary funnel and chute work are unchanged.

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## The fix

Create searches a storage slot by slot: it takes a trial copy of each filled slot, then asks the filter about the copy.
Forge makes a copy of an item expensive. The fix asks the filter about the item where it lies and copies only a match.
Slot order, amounts and the real take are Create's own code.

It applies to item vaults and vanilla chests and barrels only, whose slots hand out exactly what they show. Any other
mod's storage is left alone. It assumes a filter does not care how many items are in the stack it looks at; none of
Create 6.0.8's does (read).

## Measured (ran)

Full pack, view distance 12, 4-core cloud machine, 600 warm-up and 600 measured ticks, 3 runs each, taking turns. The
scene: a full 3x3x9 vault (1620 slots) that changes every 4 ticks, with 54 brass funnels waiting for an item it does not
hold, next to 256 other funnels, belts, chutes, hoppers and arms. This is close to the worst case.

| Number | Fix off | Fix on |
|---|---|---|
| funnels, ms per tick | 1.64 to 1.86 | 1.12 to 1.27 |
| new memory per tick, KB | 4988 | 2639 |
| slowest 5% of ticks, ms | 18.6 | 16.6 |
| average tick, ms | 10.93 | 10.83 (no change) |

One search of the full vault: about 80 to 95 microseconds off, 40 on (ran, one run each, in game).
With small storage, or a filter whose item is in the first slots, there is nothing to gain.

## Tests

`VaultSearchGameTests` (in `btcf/create`): 600 random searches each on a vault, a barrel and a double chest, against
Create's search of a plain item store with the same contents. Same items taken, same contents afterwards, with OAT
loaded (`WITH_OAT=1 REAL_MODS=create`, or `all`).

## Looked at and not built (ran, one profiled run of a second scene)

Tick 10.75 ms of the 50 ms limit with 64 copies of an item-moving block.

| Block entity | In the scene | ms per tick | ns each |
|---|---|---|---|
| Create belt (segments) | 1280 | 1.45 | 1133 |
| vanilla hopper | 768 | 1.42 | 1855 |
| funnel | 256 | 0.39 | 1536 |
| chute | 256 | 0.34 | 1309 |
| mechanical arm | 192 | 0.26 | 1370 |
| depot | 256 | 0.20 | 779 |
| btcf hopper | 256 | 0.13 | 512 |

- **Vanilla hoppers.** There is waste (the pickup area's boxes are worked out again on every look), but the pack switches
  the hopper and hopper minecart recipes off (read), and no btcf recipe, trade or structure gives one (read; vanilla loot
  tables not checked). The pack's own hopper is already cheap.
- **Belts.** Only the looks at what is above and ahead of the belt could be saved, by remembering blocks across ticks: at
  most about 0.35 ms here (inferred), and a stale answer moves an item wrongly.
- **Arms, depots, chutes.** No single waste stands out.

## For whoever measures Create next

A scene that places `minecraft:hopper` counts a load a player of this pack cannot build. Use `btcf:hopper`.

## Not checked

- Frame rate; the client side of belts.
- A base a person built.
- Storage from other mods (left alone on purpose).
