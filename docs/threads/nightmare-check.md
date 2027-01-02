# Full check: Nightmare Mode and M.E.A. (2027-01-02)

The port compared with the Nightmare Mode 1.1.6 source (and M.E.A.'s), rows in `docs/features/nightmare.tsv`.

Tags: (ran) measured, (read) read from a file, (unknown) not checked. Nothing was played by hand.

## What was wrong, now fixed

(ran) build and unit tests, 1,392 GameTests, the four `--check` tools; (read) the source for each rule.

- Wither: burns 80 s (was 4), heals faster once revived, 3 times more blue skulls (more still once revived), skulls do 12 with wither III or blindness, hunts only players, cannot be summoned below Y 60 or above Y 200, its minions are armed 3 times in 10 (were always).
- Blood Moon: thunder, fishing odds, villagers heal, no swamp slimes, Bloodmare gives one every night from the first.
- Blood armour: defence 2/8/5/2 (was 2/4/3/1, so the set is now much stronger), weight 10, kill effects, life steal, potions wear off faster.
- Slimes spit webs, magma cubes throw fireballs and split.
- Ghasts fire again sooner. Endermen turn on a player who stands close or wears a carved pumpkin, and stay angry at sunrise.
- A Shadow Blaze's hit leaves a creeper. Eclipsed blazes rest half as long.
- Armed monsters knock arrows back. Water does not push a monster that is hunting. Endermen ignore lightning.
- Monsters spare witches and the Wither. Witches, spiders and silverfish ignore magic. Skeleton melee damage. Zombie iron tools.
- Gloom builds six times as fast; eclipses darken Gloom.
- Iron fishing rod perks, eclipsed creeper fuse, squid blood orbs and glands, silverfish clay.
- Client boot check: Forge's installer now answers only under `/releases/`.
- One endgame test depended on where other tests left animals.

## Passed as ported (read against the source)

Stage stats, Blood Moon and eclipse schedule and spawning, eclipse mobs and animals, witches, squids, pigmen, zombie loadouts, villager trade changes (spot check), M.E.A. numbers (spot check), scheduled stages.

## Left different on purpose or not sure

- (read) The source shortens every creature's potion effects by 10 percent; only the blood armour part is ported.
- (read) Wither hitbox (bigger in the source) and its scroll drop: not ported.
- (unknown) Random leather armour on monsters: the source changes BTW's base code, and which mobs call it needs BTW's code.
- (unknown) Mob despawn tuning with depth, blight power-ups (no blight blocks like BTW's in the overworld), Christmas items.
- (read) M.E.A.'s source turns 1 in 4 skeletons below Y 32 into wither skeletons with no portal needed; the port waits for the first portal, as its row says.

## Not checked line by line

Challenge configs, achievements, Bloodwither fight, Underworld, new-mob AI (skeleton, spider, zombie, creeper files), M.E.A. beyond numbers. They have earlier GameTests; no fight was played in a client.
