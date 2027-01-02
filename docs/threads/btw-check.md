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
- First pass: whole suite, 1451 GameTests, with its fixes and dev as of the Nightmare round 2 merge; the four `--check` tools; client start check.
- Two MITE hunt tests failed once in a full run (not BTW features); their owner thread has fixed them (PR 81).

## Endgame, read line by line against BTW CE (second pass)

Beacons, infernal enchanter, dragon vessel, soul urn and possession, soulforged steel and its tools, hardcore spawn.

| Area | Was wrong | Now |
|---|---|---|
| Iron and other beacons | Compasses ignored beacons | A compass points to the beacon with the strongest pull; the world spawn still wins when close ((ran) needle seen in the real client) |
| Looting and fortune beacons | Added on top of the enchantment | The higher of the two counts |
| Nausea beacon | Never poisoned some players | Poisons every 20 seconds, as BTW |
| Beacon respawn | Could put you anywhere near, on any height | On a step of the pyramid; a built over pyramid is obstructed |
| Soulforged steel beacon, companion cube | Missing moan, dung sound and smoke | Added |
| Infernal enchanter books | Packed walls of shelves counted | A shelf counts only with air beside it |
| Infernal enchants | Modern conflict rules | Only Silk Touch with Fortune (Nightmare Mode: also one protection type). Chisels and shears take BTW's enchantments, plain axes no longer take weapon ones |
| Blood gear (Nightmare) | Took the full level cost | Takes 40% of it |
| Dragon experience | Orbs flew to players and hovered | They stay where they fall and do not merge with normal orbs |
| Soul urn | A hit creature did not notice | Zero damage hit |
| Possessed young animal | Turned while still a baby | Waits until grown |
| Soulforged plate | Could be enchanted at an enchanting table | Cannot |
| Joining another player's spawn | Each join restarted the 9 minute window | The first player's time is kept |
| Nightmare Stone Zombie | Noticed players from 35 blocks | 16, as in Nightmare Mode's source |

Zombie sight under Nightmare Mode: its source keeps ordinary zombies at BTW's 16 blocks (times the mode's multiplier), so 16 stays. Its special zombies have their own ranges, which already apply.

## Squids on heads (third pass)

In BTW (and Nightmare Mode) a squid also jumps onto players, animals and villagers. Ours only took wolves and zombies. Now:

- It takes a player who can be hurt, any farm or wild animal (babies too) and villagers; not cats, parrots or ocelots. Wolves and zombies as before.
- On a player it sits at eye level, as in BTW, so the wearer can barely see. Look up and hit it to get it off.
- It bites through armour, sword up or not. A soulforged steel helm stops the bite. A raised sword can still be knocked away by another squid's tentacle.
- The wearer cannot swim. A crabbed animal or villager sinks, gives no meat, and stays crabbed under water. A crabbed zombie does not burn in the sun.
- Nightmare Mode's poison, blindness and screams now reach players, because the squid can now get there.

What players will notice: squids near water farms and villages now kill animals and villagers.

(ran) GameTests `SquidHeadGameTests`; real client: squids on a cow, pig, zombie, villager and the player, first person, the view lock, killing it with attack clicks.

Mechanical power, machines, kilns and storage have their own check thread.

## Zombies fetching squids (owner asked 2027-01-02, answer B)

- What the sources say: neither BTW CE nor Nightmare Mode 1.1.6 sends zombies into water (read). BTW zombies go after squids that are out of the water. NM changelogs have no zombie and squid rule either. So this is our own rule, built because the owner asked.
- Now: an idle zombie, husk or zombie villager near a squid goes in, takes it on its head, walks back and hunts as usual. Both with Nightmare on and off.
- Our own numbers, not from any source (inferred): squid within 12 blocks, solid ground within 3 blocks under it, a look about every 2 s with a 1 in 3 chance, no more if 2 squid zombies are within 32 blocks, a rest of 60 s after a try. Constants at the top of `mob/ai/FetchSquidGoal`.
- The squid stays on the zombie until the zombie dies, as in BTW. Then it may jump on anyone very close.
- Fixed on the way: a mob with a squid on its head could not walk (vanilla gives a mob's legs to a mob that rides it). This held for zombies for as long as they have worn squids, and also the skeletons Nightmare witches give a squid, and the animals and villagers from the third pass.
- (ran) GameTests `SquidFetchGameTests` (the whole walk: land, water, out, a player at the base) and `SquidHeadGameTests.aMobWithASquidOnItsHeadStillWalks`. (unknown) not watched in a real client or a real ocean.

## Not tested, and why

- Playing by hand: feel of the new mode rules (creeper patience, enderman drag, pyromaniac skeletons) is only tested headless.
- In the real client: Gloom, respawn, the compass needle (toward a beacon, and back to spawn once the beacon is gone) and dragon XP orbs (a normal orb is picked up, a dragon orb stays). The beacon sounds were not heard.
- Windows and multiplayer: not in this check.
- Decorative "worn out" spawner texture: not added, the particles just stop.
- Classic mode's village second crop chance is not read (village generation).

## Owner's answers (2027-01-02)

1. A broken brick oven or furnace keeps dropping itself (unlike BTW, which drops bricks or stone).
2. A horse kick does 8 damage. The owner's own number; BTW's is 7.
