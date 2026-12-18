# BTW power rules (E9)

Source: BTW CE 3.1.1 (CC BY 4.0), read statically. All numbers are in `data/power.json`, extracted by `tools/extract_power.py` (checked by `tools/check_power.py`). Tags: (read) looked up in the source, (ran) computed by the script, (inferred) our reasoning, (unknown) not checked. Facings: 0 down, 1 up, 2 north, 3 south, 4 west, 5 east.

## The model in one paragraph (read)

There is no power budget, no torque and no speed. A network is straight lines of axles. Each axle holds a level from 0 to 3. A source offers 4 to the axle next to it, every axle passes on one level less, and an axle that would get level 0 from a live neighbour breaks. A gear box that is on offers a fresh 4 again, so gear boxes extend a network without limit. A machine is simply on or off. BTW CE has a belt item for crafting but no belt transmission. The transmitters are axle, gear box and redstone clutch only.

## Sources (read)

| Source | Size | Free area needed | Speed (degrees per tick) | Notes |
| --- | --- | --- | --- | --- |
| Wind mill | 12.8 x 12.8 x 0.8 | 13 x 13 air square in the disk plane, 1 thick, around the axle | -0.12 normal, -2.0 in a thunderstorm with rain on it, 0 in the End, 0 in the Nether (new mills) | Needs open sky above the axle block, else it just stops. Horizontal axle. |
| Vertical wind mill | 8.8 wide x 6.8 high | 9 x 7 x 9 air box except a column of 7 axles | same, but -0.07 in the Nether | Needs 7 plain axles in a column. Sky check over a 9 x 9 area. All 7 axles turn into source axles. |
| Water wheel | 4.8 x 4.8 x 0.8 | 5 x 5 square, air or water | 0.25 either way | Direction from the water flow 2 below the centre, plus water 2 to each side. Works everywhere, no storm overpower. |
| Hand crank | one block | needs a solid block under it | on for 48 ticks per use (inferred from the delay ladder) | Needs food level above 18, costs 1.0 exhaustion. Powers only machines touching it: bellows, hopper, millstone, pulley, vessels. It cannot feed an axle. |

Mills check themselves every 20 ticks: free area and axles are valid, then they recompute speed. A mill gives power when its speed is above 0.01 either way. If a check fails it drops its item and goes. A moving platform, a pushed mill, or a lightning strike (with fire ticks on and lightning fires allowed) also removes it; lightning gives no drop. Durability 160, each hit adds 5 times its damage, creative players kill it at once.

## Transmission (read, chain limit ran)

- Axle level range 0 to 3. Metadata: bits 0 to 1 level, bits 2 and up axis (0 up/down, 1 north/south, 2 west/east).
- An axle reads its two neighbours on its axis. Offer = neighbour axle level, or 4 from a source axle or an on gear box that is not using that face as its input.
- Strongest offer above own level: take offer minus 1. Offer exactly 1: the axle breaks. Both neighbours stronger than the axle: it breaks. Otherwise the level goes to 0.
- Result (ran, simulator on the extracted numbers): a source feeds at most 3 axles in a line (levels 3, 2, 1). A fourth axle breaks as soon as it is placed or a neighbour changes. The 4th-axle break is (inferred) from the same rule.
- Gear box: input is the face it points to. It turns on when a powered axle (level 1 is enough) points at it from there and offers 4 to axles on its other 5 faces. Turn-on delay 10 ticks, turn-off delay 9 ticks (config `general.disable-gear-box-power-drain` makes both 10). Right click with an empty hand rotates it, but only while no axle powers it.
- Redstone clutch: a gear box forced off while redstone reaches the block or the block above it.
- Axle breaking drops 4 hemp fibres and 2 sawdust, always (not by chance). Gear box drops 2 sticks, 3 sawdust, 2 gears.

## Consumers (read)

| Machine | Axle accepted from | Hand crank | Redstone matters | Tick | Overpower |
| --- | --- | --- | --- | --- | --- |
| Millstone | up, down | yes | no | 10 | breaks |
| Hopper | 4 horizontal sides | yes | no | 10 | breaks |
| Pulley | 4 horizontal sides | yes | yes, freezes it | 10 | breaks |
| Bellows | any side except its facing and the top | yes | no | 35 | breaks |
| Saw | any side except its facing | no | no | 10 | breaks |
| Loom | any side except the top and the face opposite its facing | no | no | 10 | breaks |
| Screw pump | down only | no | no | 20 | breaks |
| Turntable | down only | no | yes, separate state | 10 | breaks |
| Cauldron, crucible, arcane vessel | 4 horizontal sides | yes, per side | no | 1 | ignored |

Full per-facing tables are in `data/power.json` (`consumers[*].input`). The axle must point at the machine.

## What breaks a network (read)

- Overpower: in a thunderstorm with rain, a wind mill (vertical too) waits 30 updates (600 ticks) and then, on every update, breaks the first machine at each end of its axle line. A gear box is broken only if it is on. Hand crank and vessel ignore it. Plain axles in between do not stop it.
- A fourth axle in a row, or two stronger neighbours (power meeting head on), breaks an axle.
- Turning a bellows, saw or gear box with a turntable breaks powered axles pointing at it from the horizontal sides.
- A vessel powered from one side breaks the axle opposite it, other horizontal axles pointing at it, and hand cranks on its other sides.
- A hand crank with more than one power-taking machine around it (any side but the top) breaks when used and drops a stick, a gear and up to 12 stone (75 percent each).

## Platforms, pulley, anchor (read)

Pulley with power and no redstone raises, with neither and with rope it lowers; every 20 ticks it adds or removes one rope block. The anchor under the rope moves at 0.05 blocks per tick (1 per second). Platform blocks linked to the anchor (6-neighbour path inside a 5 x 5 x 5 box around the platform under the anchor) turn into moving entities, one rail or redstone wire block on top rides along. They stop at solid blocks (not cobweb, not BTW web), crush other blocks, push entities and destroy mills. Lowering needs 2 rope when starting below the pulley.

## Not covered (unknown)

- What a platform does when its anchor entity vanishes mid-flight (the code converts it back to a block at once; not read in detail).
- Rope block item rules and recipes (E1 and E3).
- Visual rules (axle look, particles, sounds).
- Real behaviour at runtime: nothing was run (no EULA).

## Porting hint (inferred)

The rules are integer state machines. A port can store the level in a block state (0 to 3 plus axis) and propagate on neighbour updates, with source blocks and mills as block entities. No Forge energy API is needed.
