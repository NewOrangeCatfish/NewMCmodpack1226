# Thread E5: mobs and villager trades

Branch `claude/project-thread-q9c6t3`. Outputs: `data/trades.json`, `data/mobs.json`, `tools/extract_mobs.sh` (runs everything), `tools/extract_mobs_trades.py`, `tools/extract_mobs_data.py`, `tools/extract_mobs_patch_decompile.py`, `tools/extract_mobs_patch_dump.py`, `tools/extract_mobs_check.py`, `tools/mobs_notes.json` (hand-written words that `mobs.json` merges). Source: BTW CE 3.1.1 (CC BY 4.0). No game run, no EULA step, nothing from `work/` committed.

## What changed

- `data/trades.json`: the villager system rules plus every trade. 5 professions (farmer 0, librarian 1, priest 2, blacksmith 3, butcher 4), 3 castes, levels 1 to 5 with xp needed 5, 7, 10, 15, 20. 145 trade entries and 86 variants inside them. Per trade: profession, level, mode (villager buys, villager sells, convert, enchant, arcane scroll, skull conversion, variants), both input slots and the output with min and max counts, weight, mandatory flag, default flag, level-up flag, effect and condition notes. (read, ran)
- `data/mobs.json`: 31 mob records (27 vanilla mobs BTW changes, 4 BTW mobs), the entity registry (82 ids, vanilla and BTW with egg colours), 40 biome and fortress spawn rows, and `systems` notes (animal hunger, scroll and head drops, attribute defaults). Per mob: attribute values BTW sets, merged effective values, AI goals and target goals in order, size, sounds, drop item references, scroll drop chance and enchantment, difficulty parameters read, BTW-added hook names, plus drop rules and behaviour in words. (read, ran)
- Regenerate: `bash tools/extract_mobs.sh` (about 40 s after `tools/decompile_btw.sh`). Check: `python3 -I tools/extract_mobs_check.py` (prints OK). Both ran on a fresh `work/pdec`. (ran)

## How it was read

- Trades: `btw.entity.mob.villager.TradeList` is a chain of builder calls. The extractor parses each chain, expands variants, and applies the semantics of `api.entity.mob.villager.TradeProvider` (buy with item count means item in, 1 emerald out; emerald cost means item out of or into 1 slot, and so on). Vanilla item and block names come from the Legacy Fabric Yarn 1.6.4+build.604 mapping (`maven.legacyfabric.net`, downloaded as a read-only lookup, no remap of the jar). (ran)
- Trade system rules (weights, level-ups, xp, offer cap 8, default trade, mandatory trades) come from the added and changed methods of the vanilla villager class in the patch, decompiled by `tools/extract_mobs_patch_decompile.py`. Each patch entry is a one-method stub class; the script gives each a unique name and decompiles the folder once. (ran)
- Mobs: BTW's own mob classes from `work/src`, vanilla mobs from the same patch route. Reference output stays in `work/` (gitignored).

## Completeness (ran, `tools/extract_mobs_check.py`)

| Check | Result |
| --- | --- |
| `.name("btw:` calls in `TradeList` vs entries | 230 = 145 top level - 1 + 86 variants (the soulforge builder is reused: level-3 level-up trade, then re-levelled to 4 and added as a mandatory trade, so it is two entries) |
| terminal calls (`addToTradeList` 125 + `addAsLevelUpTrade` 20) vs entries | 145 = 145 |
| variant `.build()` calls vs variants | 86 = 86 |
| unresolved item or block references in trades | 0 |
| level-up trade for each profession at levels 1 to 4 | yes for all 5 (the game throws if one is missing) |
| default trade per profession | 5 of 5 |
| patched vanilla classes under entity mob, passive, boss | 33; 27 have records, 5 are shared base classes (not mobs), 1 (`CaveSpiderEntity`) is replaced by `BTWCaveSpiderEntity` in the registry |
| mobs with a spawn egg in the registry without a record | 0 (35 egg mobs; the five addon villagers are one record, the villager) |

Trades per profession and level (farmer, librarian, priest, blacksmith, butcher): level 1: 6, 5, 6, 5, 7; level 2: 11, 7, 3, 6, 6; level 3: 9, 7, 3, 7, 8; level 4: 6, 7, 5, 5, 8; level 5: 2, 5, 1, 3, 6. (ran)

## Findings for port threads

- BTW villagers mostly buy goods for emeralds (105 of 145 top-level entries are "villager buys"). Offers are drawn by weight x trade level / current level, so high-level trades are favoured; at most 8 offers (level + mandatory trades at or below level, capped). Level-up needs the level-up trade of the current level once xp is full. (read)
- A wolf that eats rotten flesh turns into a dire wolf after 12000 to 23999 ticks. The dire wolf is in no spawn list. (read)
- Entity ids: BTW removes the vanilla villager id 120 and registers five profession classes at 600 to 604. The vanilla cave spider and squid names (59, 94) now point to BTW classes. (read)
- Animals have a three-step hunger system (24000 ticks per step) that scales their drops and healing; it is in `systems.animal_hunger`. (read)
- The default biome spawn lists (sheep 12, pig 10, chicken 10, cow 8 passive; spider, zombie, skeleton, creeper, slime 10 each and enderman 1 monster; BTW squid 10 water; bat 10 ambient) and per-biome overrides are in `spawn_lists`. Jungle adds jungle spider 2 and ocelot 2; swamp adds slime 1 and witch 1; mushroom biomes keep only mooshrooms. (read)

## Gaps (what is not in the files)

1. Vanilla mobs whose constructor BTW did not patch (spider, ghast, blaze, enderman, silverfish, slime, bat, pigman, magma cube, dragon, giant, mooshroom) show an empty goal list: their AI is vanilla's and is not in the BTW jar. (unknown)
2. Nether biome spawn list is not in the patch, so vanilla's. Nether fortress list is read (blaze, pigman, skeleton, magma cube). (unknown for the Nether biome)
3. Attribute defaults for unset values (max health 20, speed 0.7, attack 2, follow range 32) are vanilla 1.6.4 knowledge, not read from the jar. (inferred)
4. Default drop counts for mobs that use the vanilla default drop path (creeper nitre, spider string, zombie rotten flesh, skeleton none) were not read, only which item is chosen. (unknown)
5. When head drops and scroll drops fire (chopping block rule, per-kill roll) was not traced; only item, meta, chance numbers were read. (unknown)
6. Behaviour numbers inside AI goal classes (BTW `api.entity.mob.behavior.*`, grazing, possession, squid head-crab) are not decoded; see `docs/vanilla-changes/mobs.md` on the E8 branch for the member lists. (unknown)
7. Trade effects (sounds, world events 2257 and 2288) are summarised in a note, not decoded. Meaning of world event 2288 is unknown.
8. Item and block ids are BTW 1.6.4 names or Yarn constant names. Mapping to 1.20.1 registry names is a later step.
9. Variant metadata for dyes, wool, carpets and logs is kept as raw meta numbers with the colour name for BTW `Color`. (read)

## Next

- A port thread can build `data/trades.json` into a 1.20.1 villager or custom trader system now (capability for level and xp, own `Villager` subclass or event hooks, see `docs/vanilla-changes/mobs.md` mapping table).
- Follow-up extraction if wanted: the AI behaviour classes under `api.entity.mob.behavior` and `btw.entity.mob.behavior`, the squid class, and the animal graze and possession rules.
- STATE.md is not edited by this thread (coordinator folds it in).
