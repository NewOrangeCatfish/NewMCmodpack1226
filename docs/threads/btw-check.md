# btw-check: Better Than Wolves features checked before release (2027-01-02)

Scope: everything in `docs/FEATURES.md` that comes from BTW CE 3.1.1. Not here: Nightmare Mode and M.E.A., the MITE mobs, the pickaxe climb and stone or ore mining (other threads). Remaining BTW patch note entries are with `patch-note-bugs.md`'s thread.

## Broken, now fixed

| Area | Was wrong | Now (ran: GameTest) |
|---|---|---|
| Gloom | A new moon night was only dark after the Wither, and only in Nightmare | Every clear new moon night outdoors, from day 5 on, is pitch black, also with Nightmare off. Seen in the real client. Blood Moons still wait for hardmode |
| Spawners | Never wore out | Stop after 64 mobs |
| Spawn surfaces | Monsters spawned on pumpkins, hay, thatch, mycelium, mushroom caps, wood, wool and wicker | They do not (Blood Moon and eclipse spawns still do) |
| Breathing | Respiration on the soulforged helm did nothing extra; air refilled at once | BTW rules |
| Difficulty modes | Hostile, Relaxed and Classic changed only some numbers | Follow distance and height, zombies breaking wood, campfire trampling, animal kicks, creeper patience, skeletons shooting while burning, pigman anger, fires from burning mobs and nether torches, lightning, underground wither skeletons, endermen dragging players |
| Bone meal | Only a right click fertilized | Tossed onto farmland or a soil planter works too, so a dispenser can |
| Respawn ring | The inner edge moved out after the Nether, Wither and End | Only the outer edge moves (1000 to 2000 / 3000 / 4000 / 5000 blocks) |
| Respawn time | Dying left the clock alone | Alone and cast somewhere new: you wake the next morning. Not on a second death within 9 minutes. Seen in the real client |

## What players will notice, in Standard mode too

- Early new moon nights are now black (torches matter from the first week).
- Zombies notice you from 16 blocks instead of 35 (BTW's value). This makes Standard easier.
- Without Nightmare Mode, mobs also ignore players more than 4 blocks above or below them. With it, Nightmare's own sight height applies.
- Dying alone skips to the next morning.

## Passed

- Clay drying (read against BTW, and ran in real sunlight): 5950 ticks of sun, rain sets it back. That is half of BTW's 11900, an earlier owner speed-up.
- Gloom levels, Gloom Lamp, post-Wither gloom nights (ran: existing tests).
- Carried blasting oil explodes; bookshelf enchanting rule; animal hunger; squid drops; villager breeding with diamonds and the baby's job (read against BTW).
- Whole suite, 1451 GameTests, with every fix above and dev as of the Nightmare round 2 merge; the four `--check` tools; client start check.
- Two MITE hunt tests failed once in a full run (not BTW features); their owner thread has fixed them (PR 81).

## Checked less deeply

Mechanical power and machines, heat and kilns, storage, soulforge and endgame: covered by the existing GameTests and by the number sampling in `btw-parity.md`. No line by line comparison with BTW's code was done here, and no machine was built by hand.

## Not tested, and why

- Playing by hand: feel of the new mode rules (creeper patience, enderman drag, pyromaniac skeletons) is only tested headless.
- The client was looked at for Gloom and respawn only.
- Windows and multiplayer: not in this check.
- Decorative "worn out" spawner texture: not added, the particles just stop.
- Classic mode's village second crop chance is not read (village generation).

## Open questions for the owner

1. A fired brick oven (and a furnace) breaks and drops itself. BTW drops bricks or stone instead unless silk touched. Not changed: it makes moving a kitchen costly. Pick: leave it.
2. A horse kick does 3 damage here (inferred). BTW's code gives 7. Not changed.
