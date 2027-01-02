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

## Second round (2027-01-02): the rest of the mob files, challenge modes, advancements

Source read: Nightmare Mode 1.1.6 mixins and achievements. 1,440 GameTests, unit tests, the four `--check` tools and one client start to the title screen passed (ran). Nothing was played by hand.

### Fixed
- Animals: Nightmare health, eclipse changes (sheep regrow and heal, no hunger, harder kick), horse kicks monsters, snowball pull, extra eggs and milk timing, drop changes (no enchanted scrolls from zombies, creepers, bats).
- Spiders and small mobs: jungle spider health and bite, slime web slowness, black widow first web delay, fire spider venom, spider drops, silverfish and creeper variant XP.
- Skeletons, zombies, pigmen: eclipsed skeleton types and health, eclipsed zombies rise from sun conversion, jump attacks, retargeting, pigman sword drop, fireball rules, rotten arrows break on monsters, items that no longer burn.
- Player: golden apple rules, water bottle clears effects, no sleep with a block over the bed, portal wait, slowed players cannot jump, Bloodmare water damage, blood gear life steal on all animals.
- Challenges: Magic Monsters replaced blazes and other Nether and End mobs (now only overworld land); a NoHit player was stuck "Dying"; NoHit ender pearls; Unkillable Mobs covered only some hits; No Skybases missed fences and wooden shapes.
- Advancements: Wrath checks health after the hit; Iron Zombie no longer counts iron pickaxe, axe or hoe; Lust counts steel ore before the Wither with any tool; Snowball counts any living thing; the Merchant one goes to every player in that world.
- Mobs look for players 6 blocks up or down under Nightmare (skeletons 12, shadow zombies 10), replacing BTW's 4, as Nightmare's own code does.

### Left out, with reasons
- Hemp growing twice as fast: the port is already faster (owner's grind cut).
- Dark storm nights letting mobs spawn at light 4: the base rule could not be read.
- Sleeping by day or in the Nether: sleeping does not pass time in BTW.
- End crystal lightning and dragon rules: the owner redesigned the End fight.
- Fireworks on finishing a challenge, Christmas content, Cancer Mode's creeper ball start item: extras with no feature row.
- Red water for Bloodmare and its jungle spawn exclusion: looks and spawn detail.
- Squid skipping charged creepers and animals as targets, zombies eating dropped meat (the BTW base behaviour is missing), the barricade breaking stop detail.
- Horse speed fixed at 0.225: would remove 1.20 horse variety. Mooshroom health left as it was.
- Random leather armour on mobs, despawn tuning, blight power-ups, the Wither's bigger hitbox and scroll drop.

### Not checked
- Anything a person has to see or feel. The Bloodwither, Underworld, villager trades and M.E.A. belong to the other check thread.

