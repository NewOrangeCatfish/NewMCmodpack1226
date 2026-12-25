# Element dragon bone blades (owner decisions 2026-12-25)

Three optional swords for the dragons, made with Mekanism and Ice and Fire. Tags: (ran) tested, (inferred) reasoning, (unknown) not checked.

## What the owner picked

| Question | Pick |
| --- | --- |
| Where the element charges come from | our own Storm Capacitor for Spark, Mekanism's reaction chamber for Ember and Rime |
| Weapon form | a new dragon bone blade, not a Tinkers modifier (this replaces the earlier "no dragon bone blades" rule for this weapon) |
| Spark | bonus damage to the Ender Dragon |
| Needed to win? | no, optional |

No existing recipe or gate was changed.

## Recipes (all need both Mekanism and Ice and Fire)

| Item | Made in | From |
| --- | --- | --- |
| Condensed Dragon Bone | Metallurgic Infuser | 1 dragon bone + 80 diamond infusion (one enriched diamond) |
| Ember Charge | Pressurized Reaction Chamber | 4 hellfire dust + 1000 mB lava + 100 mB oxygen |
| Rime Charge | Pressurized Reaction Chamber | 4 snow blocks + 1000 mB water + 100 mB hydrogen |
| Spark Charge | Storm Capacitor | 1 per lightning strike on a rod standing on it; holds 16 |
| Storm Capacitor | crafting table | 4 copper ingots (corners), 4 basic control circuits, 1 steel casing (centre) |
| Spark / Ember / Rime Dragon Blade | crafting table | 4 charges of one element, 2 condensed dragon bones, 1 steel ingot |

The rod can be vanilla's or BTW's. Hoppers and pipes can take the charges out; nothing can be put in.

## Blade numbers

8 attack damage, attack speed -2.4, 1561 uses, +50% against its dragons. Rime: fire dragon. Ember: ice and lightning dragons. Spark: Ender Dragon.
Melee only. Repaired with Condensed Dragon Bone. Plain swords: vanilla enchantments, no Tinkers modifiers.
All numbers, here and in the recipes, are first picks (inferred). Which dragons each blade hurts more is the entity tag `btcf:weak_to_<element>`.

## Where it is

- Code: `dragonblade/` (items, capacitor, damage, lightning), `core/dragonblade/DragonBladeRules.java` (numbers).
- Recipes and advancements: `techtree/spec/gates.json` and `advancements.json`, generated into the tech tree pack. `gen_techtree.py` gained `also_mods`.
- Art: own textures from `tools/gen_dragon_blade_art.py`.
- Guide: chapter `dragon_blades` in the starter guide.
- Tests: `DragonBladeRulesTest`, `DragonBladeGameTests` (with `REAL_MODS=all` for the Ice and Fire dragons).

## Traps

- A GameTest that leaves a BTW lightning rod in the world draws every later test's lightning to it. Remove it at the end.
- With the mod alone none of these items can be made, so they are listed in `tools/obtainable/known_alone.txt`.

## Not tested

- Nobody has played it: no fight, no thunderstorm, no reaction chamber run by hand.
- How often a thunderstorm gives a strike, and so how slow Spark is (unknown).
- How much dragon bone a world gives. The checker reaches it through bone blocks in Ice and Fire's mausoleums; dragon skeleton drops and how often skeletons generate were not checked (unknown).

## Trial dragon rewards (owner decision 8a, 2026-12-25)

- Each of the three trial dragons pays 1000 XP (3000 together, vanilla's first Ender Dragon kill is 12000), shared by the players in the End and dropped on each of them. It is ordinary XP, not the Vessel's dragon XP: a trial dragon often dies over the void. Ice and Fire's own XP is cancelled.
- Once per element per world (`EndFightData` `XpPaid`); `/endfight reset` does not clear it. Healing a dragon pays nothing.
- Killing all three earns `btcf_techtree:iceandfire/elemental_trio` ("The Elements Fall"), for players in the End at the third kill. `gen_techtree.py` advancements can now be earned by a btcf event.
- The number is a first pick (inferred). Test: `eachDragonPaysXpOnceAndTheThirdEarnsTheAdvancement` (stand-in dragons). Not played.
