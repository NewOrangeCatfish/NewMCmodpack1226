# Bug hunt 8: PR 44 to 47 (2026-12-28)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

No bug that blocks progress or gives free items. One thing improved: the respawn wait is shorter.

## Checked

| What | Result |
|---|---|
| Nightmare gates, alone and with Create, Mekanism, Tinkers, Ice and Fire | (ran) `check_obtainable`: every milestone still reachable, no new item without a source |
| New recipes clashing with another crafting recipe, all four mods, Nightmare on | (ran, throwaway GameTest, not kept) none |
| New recipes making free items | (read) none: armour melts back into what it cost, shards do not become obsidian, 8 ground netherrack make exactly one netherrack, nothing turns a gear back into sticks |
| Donkey egg | (read) no fault found |

## Changed: shorter respawn wait

At death three places are drawn. All three had their chunks made at once, so they shared the processor. Now only the
first is made. The other two are spares, made one after another if the ones before are unfit to stand on
(`HardcoreSpawn`, test `theSparePlacesAreNotMadeAlongside`, which fails on the old code). The places beside another
player are made as before.

(ran) Real client, the pack's mods and OAT, Nightmare on, seed 1218, 4 cores, no graphics card:

| | Before | After |
|---|---|---|
| One player, click until in the world, median / worst (24 deaths each, `respawn_timing.py`) | 1.6 / 3.6 s | 0.6 / 2.2 s |
| One player, longest server stop after the click, median / worst | 85 / 160 ms | 90 / 136 ms |
| Two players dying at once, time on the death screen, median / worst (6 rounds each, `multiplayer.sh`) | 8.8 / 14.1 s | 5.2 / 6.2 s |
| Two players, longest server stop per round | 0.16 to 0.46 s | 0.10 to 0.20 s |

The two-player numbers are few and swing from round to round (0.6 to 6.2 s after the change).

## Seen, older than today, not changed

- (ran) With all four mods, some crafting grids have two recipes, so one of the two results cannot be made. Examples:
  spruce, birch and jungle wall against the vanilla trapdoor; BTW's nether brick wall against its nether brick fence;
  white cobble stairs against white stone stairs; BTW's one-piece stick against vanilla wooden buttons.
- (read) The BTW advancement "Trade Ender Pearls for Eyes of Ender" still says ender pearls in a Nightmare world. It is
  earned by holding an Eye of Ender, so it still works.

## Not tested

A real PC, a dedicated server (EULA), three or more players, playing the new recipes by hand.
