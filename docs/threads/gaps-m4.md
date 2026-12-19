# Gaps thread M4: Automation (storage, conveyance, misc machines)

Branch per PR from `dev`, PRs into `dev`. Scope: the missing and wip rows of GAPS.md for M4 that the powered machines thread
(millstone, saw, turntable, hopper, block dispenser, detector, lens, buddy, light, piston packing) does not own.
Evidence tags: (ran) measured, (read) read from a file, (inferred), (unknown).

## PR 1: storage blocks (hamper, wicker basket, bark boxes) and audit fixes

- New package `btcf.storage` (read). `StorageRegistry.register` installs `BtcfBlocks.overrideFactory` for `hamper`, `wicker_basket`
  and the four `*_bark_box` blocks and registers three block entity types. The blocks stay in the spec registry (loot tables,
  blockstates, items unchanged).
- `BasketBlock` (shared): FACING, OPEN, HAS_CONTENTS; needs a sturdy top face under it; neighbour change without support
  destroys it with its component drops; contents are ejected on removal; comparator output.
- `HamperBlock` and `HamperBlockEntity`: 9 slots, vanilla one-row chest menu, opens only if the block above is not a solid
  support, lid state through a barrel-style opener counter. NBT keeps `Items`.
- `WickerBasketBlock`: 4 stacks. Closed: right click opens. Open: side click stores in the first free slot or takes the last
  stack; top click stores into or takes from the quarter that was hit; sneaking with an empty hand closes it. Lid closes by
  itself when no player is within 8 blocks (BTW MAX_KEEP_OPEN_RANGE).
- `BarkBoxBlock`: one stack of anything. Open and empty: stores the whole held stack. Open and filled: gives it back.
- Not done (unknown / needs a client): lid animation, item rendering inside the basket, the real hamper box model. The block
  models are still the placeholder cubes, the collision/selection shapes are BTW-sized.
- Tests (ran): `StorageGameTests`, 7 tests: hamper 9 slots and NBT round trip, comparator, menu type, shut under a solid block,
  breaks without a floor and drops its contents; basket store/take rules, full flag, comparator, sneak-close, eject on break;
  all four bark boxes.
- Audit script fixes (`tools/audit_features.py`): `missing` rows are now recomputed like `wip` ones (before, a row that was
  once `missing` stayed so forever, which hid every tile entity another thread had built); `PORTED_AS` maps BTW tile entity and
  container classes to our class names; a block with its own class and a GameTest that names it no longer counts as "drop
  rule not ported" when `tools/gen_drops.py` already writes its BAD_BREAK drops.
- Known failing on clean dev (ran, also without this PR): GameTest `hungrywildwolfhuntsapig`.
