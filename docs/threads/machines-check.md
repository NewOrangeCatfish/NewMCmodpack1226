# Machines, kilns and storage against BTW CE (2027-01-02)

Part of the full check before release. The BTW CE 3.1.1 source was read and compared with our code for mechanical power, every machine, heat and cooking, and storage and automation.

Evidence: 1492 GameTests pass, also with `REAL_MODS=all` (ran). `./gradlew build` and the four `--check` tools pass (ran). The built client reached the title screen, before the merge of newer `dev` work (ran). The oven was looked at in the dev client: food shows in the opening (ran).

## What passed

- (read) Recipe tables of the mill stone, saw, cauldron, crucible, kiln and loom were not re-derived; their generators and `--check` tools are unchanged and pass.
- (read) Apart from the list below, the numbers and rules compared matched, or are owner-chosen speed-ups (`docs/DECISIONS.md`, grind-cut and tuning notes). Create's saw replacing BTW's saw stays.

## What was wrong and is fixed

Mechanical power and machines:
- A power line fed from both ends did not break. Now one piece breaks.
- Overpowered machines drop BTW's parts. The hand crank counts every connected machine.
- Gear box, saw, block dispenser, lens, buddy block, detector, bellows and screw pump face the player as in BTW; sneaking reverses.
- Windmills, water wheel, ropes, platforms and the pulley: placement, dyeing, breaking and reeling rules. The pulley now lets rope down by itself.
- Turntable: which blocks it turns, carries upwards and stops at.
- Hopper: experience comes out 20 at a time, souls need the soul sand filter, stuck arrows are collected.
- Block dispenser: takes back boats and minecarts, no longer picks up loose items.
- Lens and detector: glow, shading by an entity, cutting the beam.

Heat and cooking:
- Bellows timing, blowing out fire, and blowing items. Hibachi and stoked fire: fire spreads to flammable blocks.
- Cauldron and crucible collect items lying on top, tip by the side powered, and destroy or explode in BTW's order.
- The stoked crucible destroyed only 4 items. It now destroys food, burnable blocks and BTW's flagged items. Golden apples, the wooden machines and (inferred) golden carrots are kept.
- Saw dust did not burn at all. It is kindling now (25 ticks).
- Kiln and campfire support and rain rules. A lit vanilla furnace burns fuel with nothing to smelt.

Storage:
- Wicker baskets, hampers and bark boxes break into parts without support; walking on a bark box breaks it. Hoppers may use vases.

## Owner's choice made in this check

- The brick oven and mill stone have no screens, as in BTW. Items go in and out by hand. The oven takes no hopper input. Items left in an oven or mill from an older world come out on the first click. The guide book explains it.

## Not tested or not compared

- Renderers and feel in real play, apart from the oven: dyed windmill sails, lens beam light, platforms, and clicking the mill stone by hand. Needs a person.
- Piston packing, the piston shovel, and "bad break" drops in general were not compared again.
- Windows and multiplayer were not tried.
