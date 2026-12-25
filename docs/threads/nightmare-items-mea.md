# Thread: Finish Nightmare items, world and M.E.A. (item 2 of the finish-everything order, second half)

Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.
`docs/features/nightmare.tsv` is owned by the mob-rows thread; apply the row changes below there.

## Built (ran: `gradlew build` green, GameTests in `NightmareItemsMeaGameTests`, one batch each)
- Iron Knitting Needles and their recipes; Road, Asphalt, Asphalt layer; Blood Ingot and Refined Diamond blocks as Strength and Speed beacon bases.
- Hunger drain by damage source; the saw ignores armour in Nightmare.
- Food and potion stack sizes, cement spreading twice as fast, Perfect Start food, brown mushroom cap rule, hopper experience, diamond lure for villagers.
- Client: Config on HUD letters, Potion Particles, Bloodmoon Colors, Blood Moon Helper.
- M.E.A.: faster skeletons and witches that hunt villagers; burned zombies get up as skeletons; creeper blast from its middle and keeps fusing behind walls; fewer skeleton bones; cobweb camera lock; Wither keeps its distance; translucent ghasts.
- The `main` channel protocol is now 3 (the HUD packet carries the mode letters).
- `BugHunt2GameTests.hellGhastIsNotBornInsideRock` cleared too little air for its own liquid check; it now clears 13 blocks around the spot.

Never seen on a real client (needs playtest): potion particles, cobweb camera lock, translucent ghast, HUD letters, the new block and item looks.

## Row changes (id, old status, new status, evidence)

| id | old | new | evidence |
|---|---|---|---|
| nm001 | wip | needs-playtest | (read) four stages in place, eclipse done under nm018 |
| nm002 | wip | needs-playtest | (ran) M.E.A. world level, MeaRulesTest and Mea GameTests |
| nm006 | wip | needs-playtest | (ran) goldenApplesStackToOneAndBack, foodAndPotionStacksFollowTheDragon. Source numbers: food 16 before the Dragon, 32 after; potions half |
| nm012 | missing | needs-playtest | (ran) damageSourcesDrainTheHungerBarAsInTheSource, sawIgnoresArmourOnlyWhileNightmareIsOn. Head crab part has nothing to act on |
| nm014 | missing | needs-playtest | (read) covered by nm070: every online player drinks within 300 ticks |
| nm016 | wip | needs-playtest | (ran) build; client configs bloodmoon-colors and blood-moon-helper (ours defaults on, the source's helper defaults off) |
| nm061 | missing | needs-playtest | (ran) brownMushroomCapsDropNothingBeforeHardmode; mooshroom is nm129; the mycelium rule changes nothing in 1.20.1 (inferred) |
| nm063 | wip | needs-playtest | (ran) villagersHaveTheDiamondLure; diamond breeding was already there |
| nm064 | wip | needs-playtest | (ran) bandageHealsAndCrimsonBottleMovesTheClock |
| nm065 | missing | needs-playtest | (ran) two needle GameTests. Not ported: the librarian trade and melting needles in the crucible |
| nm066 | missing | needs-playtest | (ran) road recipe, falling, layer support GameTests |
| nm067 | wip | needs-playtest | (ran) earlier GameTests; blood tools have no recipe on purpose (owner) |
| nm068 | missing | needs-playtest | (ran) bloodAndDiamondBlocksAreBeaconBases. Mined with an iron-tier pickaxe, as the source's harvest level says (the changelog says diamond) |
| nm069 | wip | needs-playtest | (read) item, drop and merchant trade exist |
| nm070 | wip | needs-playtest | (ran) bandageHealsAndCrimsonBottleMovesTheClock |
| nm072 | wip | needs-playtest | (ran) anvil (earlier), cementTicksTwiceAsFastInNightmare |
| nm073 | wip | needs-playtest | (ran) vessel (earlier), nightmareHoppersHoldAndPassMoreExperience |
| nm075 | missing | needs-playtest | (read) 1.20.1 Infinity arrows cannot be picked up and no recipe melts arrows |
| nm078 to nm082, nm084 to nm091, nm093 | wip | needs-playtest | (read) config and code exist, earlier GameTests and JUnit |
| nm083 | wip | needs-playtest | (read) logs and planks fall; the source covers planks and trapdoors |
| nm092 | wip | needs-playtest | (ran) perfectStartBeginsWithSixShanks, startKitsGraceAndTotalEclipse |
| nm094 to nm097 | wip | needs-playtest | (read) configs exist (full bright, fast villagers, date timer, real timer) |
| nm098 | missing | needs-playtest | (ran) ModeFlagsTest, theHudModeMaskFollowsTheConfig |
| nm099 | missing | needs-playtest | (ran) build, verifyMixinJar; never seen on a client |
| nm101 | wip | needs-playtest | (ran) meaBurnedZombieGetsUpAsASkeleton; health, block breaking, senses earlier |
| nm102 | wip | needs-playtest | (ran) meaSkeletonsAndWitchesWalkFasterAndHuntVillagers, meaSkeletonsDropFewerBones; the rest earlier |
| nm103 | wip | needs-playtest | (ran) build; blast height and behind-wall fuse have no GameTest |
| nm104 | wip | needs-playtest | (ran) meaSkeletonsAndWitchesWalkFasterAndHuntVillagers |
| nm105 | wip | needs-playtest | (ran) spider effects earlier; cobweb camera lock is client only |
| nm106 | wip | needs-playtest | (read) core slimes merge; their different texture is not ported (it is an edited Mojang texture) |
| nm107 to nm110 | wip | needs-playtest | (read) checked against the add-on source, earlier GameTests |
| nm111 | wip | needs-playtest | (ran) build, verifyMixinJar; translucency never seen on a client |
| nm112 | wip | needs-playtest | (ran) dash and summon earlier; keep-distance has no GameTest. The add-on's melee knockback has nothing to act on (1.20.1 Wither has no melee) |
| nm113 | wip | needs-playtest | (ran) earlier GameTests |
| nm115 | wip | needs-playtest | (read) curse ported; "summoned mobs drop no loot" has no code in the add-on beyond BTW's own |
| nm117 | wip | needs-playtest | (ran) earlier GameTests |
| nm118 | wip | needs-playtest | (read) health ported; the add-on's group-spawn mixin is empty |
| nm122, nm123, nm124, nm128, nm130 | wip | needs-playtest | (read) built and tested earlier, only a playtest is left |

## Stays open

| id | status | why |
|---|---|---|
| nm004 | wip | the 2000 ticks of non-hostile difficulty at world start are not ported |
| nm011 | wip | enchanting cost, question 1 |
| nm013 | missing | question 2 |
| nm017 | wip | "steel becomes minable", question 3 |
| nm076 | wip | many achievements still wait for a hook |
| nm077 | wip | Wandering Trader, question 4 |
| nm100 | missing | question 5 |
| nm114 | missing | question 6 |
| nm116 | wip | the squid head crab view lock: head crabs only take animals in this mod |
| nm071, nm074 | | another thread's |

## Questions for the owner
1. Enchanting is meant to cost about 30% less XP (nm011). The source changes item enchantability, which does not map cleanly to our table. a) Divide the table's level cost by 1.5 once the Nether is open. b) Leave the cost as it is. Recommendation: a.
2. "Random Events system" (nm013) has no code in the Nightmare Mode source. a) Drop the row. b) You describe the events and they get built. Recommendation: a.
3. "Steel becomes minable" after the Wither (nm017): no code found. a) Drop that half of the row. b) You say what block and tool it means. Recommendation: a.
4. The Wandering Trader (nm036, nm077) has no trades or numbers in the source. a) Keep vanilla's trader. b) Remove it in Nightmare. c) You give a trade list. Recommendation: a.
5. Fishing Alerts (nm100) belongs to Nightmare's own fishing loot (tables per world stage and moon phase), which is not ported. a) Port the loot and the alerts. b) Skip. Recommendation: a, after the playtest.
6. M.E.A. dried End crystals (nm114) would change your End fight. a) Skip. b) Add behind a config that is off by default. c) Add it on. Recommendation: b.
