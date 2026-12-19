# M6 Extras (thread `port-power`, second job)

Findings first: the Extras advancement tab (16) is creature possession, already ported by the End Game thread (`btcf.endgame.soul.Possession`, `PossessionBehaviours`, squid in `mob.squid`). A duplicate written here was dropped before any push. What the Extras owner still has in `docs/GAPS.md` is BTW item behaviour, placeholder machine blocks, leftover advancement events and message strings. This file records that work, newest first.

## Extras A1: item behaviours (package `btcf.extras`, hooked by `ExtrasItems.init()` in `BtcfMod`)
- **Stump remover** (`StumpRemoverItem`): right click a block in the block tag `btcf:stump_removable` (work stump, charred stump) and it is removed without drops, one remover used, no use in creative. Chewed logs and wood cinders that are stumps are not in the tag: the cooking thread owns their stump state and should add them to the tag. (read: BTW `getDoesStumpRemoverWorkOnBlock`)
- **Mould** (`MouldItem`): stays in the crafting grid as the remainder (BTW `isConsumedInCrafting` false). Whether the recipe generator marks recipes with the mould is for the recipe thread.
- **Tuning fork** (`TuningForkItem`): pitch 0 to 24 in the `Pitch` tag (BTW used the damage value), right click a block plays the note with the instrument of that block at 2^((note-12)/12) and a note particle, tooltip shows the pitch. No way to set the pitch yet except the tag (BTW sets it by recipe or creative tab, not read).
- **Breeding harness** (`BreedingHarness`): on an adult cow, pig or sheep (the sheep is sheared); the animal stands still; two harnessed animals that touch hurt each other by 1; the harness drops on death. Not ported: the child spawning halfway between the parents, the grazing animation change.
- **Candle**: the `candle` item places the plain candle block. Clusters of up to four candles are not ported.
- **Bark**: already has its kindling burn time in the registry spec. **Soap**: BTW has no behaviour beyond being an item. **Bed, canvas**: not done (bed is a block thing, canvas needs BTW's custom painting art).
- Tests (ran): `ExtrasGameTests`, 7 GameTests.

## Test layout note (ran)
Adding tests moves the other tests to new places in the GameTest grid, and tests that use positions outside their 3 x 3 x 3 `empty` template stand in whatever terrain is there. `squidSecondaryTargetNeedsNightAndSight` (positions up to x 6) failed 3 of 3 runs on this branch for that reason (line of sight crossed rock); with `MobPart4GameTests` moved to the 7 x 7 x 7 `arena` template it passed 3 of 3. Earlier the same class of problem hit `skeletonwalkstoaspiderandmountsit`. Rule for new tests: use `arena` whenever a position is outside x, y, z 0 to 2.

## Extras A2 and B (2026-12-19)
- **A2 dropped**: locator piles (emerald, diamond, soul sand) were already ported by another thread (PR 83, package `btcf.locator`). My copy is not merged. Left undone on purpose: screw pump (automation thread owns it), bed and canvas, candle clusters, soap (no BTW behaviour), other placeholder machine blocks (not audited, the powered machines thread is working on its own).
- **Event `squid_transforms_into_ghast`** is now fired for players within 32 blocks when a possessed squid becomes a ghast (`SquidEvents.convertToGhast`). GameTest `squidTurningIntoAGhastUnlocksItsAdvancement` (own batch `extrasplayer`, because the test adds a fake player to the level). (ran)
- **HOOKED table** in `tools/gen_advancements.py` now lists the 16 events other threads fire; `docs/advancement-events.md` regenerated. The generator also wanted to change the `craft_dynamite` icon (a different thread's registry change); not committed here.
- **Events still never fired** (no feature on dev yet): `anger_pigmen_with_plants`, `block_converted` (chisel conversions, cooking thread), `boat_with_sail`, `fertilize_nether_plant`, `power_cake`, `redneck_fishing`, `toss_the_milk`. Left to the machines thread: `entity_eaten_by_block_dispenser`, `poke_companion`.
- **Messages**: mill placement messages reworded to the BTW wording (`message.btcf.mill.*`; the vertical mill one says too few vertical axles). Death messages with damage types `btcf:groth`, `groth_spores`, `pumpkin`, `melon` (lang `death.attack.btcf_*`); nothing deals that damage yet (Groth, pumpkin head and melon smothering are not ported). JUnit `DeathMessagesTest`. (ran)
- Results (ran): 273 JUnit passed, 424 GameTests passed on the final run. `puddledriesupintwosteps` (milk puddle, not mine) failed in one earlier run and passed in the next.
