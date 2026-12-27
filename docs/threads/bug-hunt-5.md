# Bug hunt 5: what was merged on 2026-12-27 (PRs 22 to 29)

Tags: (ran) measured, (read) read in code, (inferred), (unknown).

## Result

No bug found in the mod or in OAT. One fragile test fixed, and the untested Mekanism multiblocks are now tested.

## Mekanism sleeping blocks (PR 29)

`MekanismBigMultiblockGameTests` builds a boiler, turbine, fission reactor, fusion reactor, SPS and evaporation plant, feeds
each one, runs it for 100 ticks, breaks and repairs a wall, and runs on. A seventh test puts a dynamic tank in a far chunk,
lets the chunk unload while the walls sleep, loads it again and breaks the tank.

- (ran) `REAL_MODS=mekanism`, with and without `WITH_OAT=1`: all 61 traced numbers of these and the two older tests are the same.
- (ran) With OAT, blocks of every one of the machines sleep; the tank keeps its 8000 mB through the unload and still notices.
- (ran) Boiler casings never sleep (they handle heat), only its dispersers do: 9 blocks of a 5x6x5 boiler. The gain there is
  small; nothing is wrong with it.
- Fixed: the older tests asked OAT for its total of sleeping blocks, which also moves when an earlier test's chunks unload
  between two looks (ran: `only -38 blocks asleep`). They now count the blocks in their own room.

Not tested (unknown): a burning fusion reactor, a reactor meltdown, pipes feeding the machines, a real PC.

## The other merges

- (ran) `REAL_MODS=all WITH_OAT=1 tools/run_gametests.sh`: 1292 passed. Plain run: 1292 passed. The four `--check` tools pass.
- (ran) Guide, "Mobs and farms" tab: read page by page in the real client. The contents page fits all nine chapters.
- (read) Vault search (`create.vaultsearch`): every Create caller of the search filters by item or data, not by how many lie
  in the slot, so looking before copying takes the same things.
- (read) Item drawing, mob limit and Blood Moon spawning: nothing found.

The Create machines part of OAT was not merged yet and was not looked at.
