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
- Second pass over the Nightmare source, which the first pass had not read far enough (it lives in mixins and `util`): Steel Ore with its worldgen and mining rule, the Infernal Enchanter's cheaper ladder, the special fishing catches with Fishing Alerts, the Faux Villager and Zombie Imposter now named Wandering Trader, and 2000 more grace ticks on every difficulty but Hostile. Tests: `NightmareSteelFishingGameTests`, `NightmareFishingRulesTest`.
- Not ported from those: calamari, creeper chop, magic arrow and blood milk (their fishing slots give a fish) and the iron fishing pole.
- `BugHunt2GameTests.hellGhastIsNotBornInsideRock` cleared too little air for its own liquid check; it now clears 13 blocks around the spot.

Never seen on a real client (needs playtest): potion particles, cobweb camera lock, translucent ghast, HUD letters, the new block and item looks, steel ore in a fresh world, the fishing message.

## Row changes (id, old status, new status, evidence)

| id | old | new | evidence |
|---|---|---|---|
| nm001 | wip | needs-playtest | (read) four stages in place, eclipse done under nm018 |
| nm002 | wip | needs-playtest | (ran) M.E.A. world level, MeaRulesTest and Mea GameTests |
| nm006 | wip | needs-playtest | (ran) goldenApplesStackToOneAndBack, foodAndPotionStacksFollowTheDragon. Source numbers: food 16 before the Dragon, 32 after; potions half |
| nm004 | wip | needs-playtest | (ran) startAndGraceFollowTheSource, startKitsGraceAndTotalEclipse |
| nm011 | wip | needs-playtest | (ran) infernalEnchantingIsCheaper (top cost 20, plus 20 per enchantment, 10 on blood gear) |
| nm012 | missing | needs-playtest | (ran) damageSourcesDrainTheHungerBarAsInTheSource, sawIgnoresArmourOnlyWhileNightmareIsOn. Head crab part has nothing to act on |
| nm014 | missing | needs-playtest | (read) covered by nm070: every online player drinks within 300 ticks |
| nm016 | wip | needs-playtest | (ran) build; client configs bloodmoon-colors and blood-moon-helper (ours defaults on, the source's helper defaults off) |
| nm017 | wip | needs-playtest | (ran) steelOreNeedsSteelBeforeTheWitherAndDiamondAfter, steelOreIsInTheOverworldOreStep. Real worldgen not seen (unknown); heights mapped from 16..35 to our -53..-22 (inferred) |
| nm036 | missing | needs-playtest | (read) NM's Wandering Trader is its Faux Villager and Zombie Imposter, both already in; now named so |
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
| nm076 | wip | needs-playtest | (ran) build; 36 of 109 fire from code and 52 more unlock by item or kill (second pull request). 21 wait for items or blocks this mod does not have (`docs/nightmare-advancements.md`) |
| nm077 | wip | needs-playtest | (read) the merchant trades were in; NM's Wandering Trader has no trades |
| nm078 to nm082, nm084 to nm091, nm093 | wip | needs-playtest | (read) config and code exist, earlier GameTests and JUnit |
| nm083 | wip | needs-playtest | (read) logs and planks fall; the source covers planks and trapdoors |
| nm092 | wip | needs-playtest | (ran) perfectStartBeginsWithSixShanks, startKitsGraceAndTotalEclipse |
| nm094 to nm097 | wip | needs-playtest | (read) configs exist (full bright, fast villagers, date timer, real timer) |
| nm098 | missing | needs-playtest | (ran) ModeFlagsTest, theHudModeMaskFollowsTheConfig |
| nm099 | missing | needs-playtest | (ran) build, verifyMixinJar; never seen on a client |
| nm100 | missing | needs-playtest | (ran) aSpecialCatchComesUpInsteadOfTheFish; config `nightmare.fishing-alerts`, on by default as in the source |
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
| nm013 | missing | built by the mob-rows thread (PR 279) |
| nm114 | needs-playtest | built behind `mea.dried-crystals` (off by default); (ran) meaCrystals on CI. The dried texture is not copied from the add-on: a dried crystal smokes and shows the game's own beam to its charger. Seen on no real client |
| nm116 | wip | the squid head crab view lock: head crabs only take animals in this mod, so it has no player to lock |
| nm071, nm074 | | another thread's |

## Bug hunt findings fixed (PR 287)
- A burnt zombie that gets up as a skeleton (M.E.A.) now keeps armour, off hand, drop chances, name and persistence.
- Switching Nightmare on while the server runs now sets food, potion and golden apple stacks and the mob cap at once.

## Question for the owner
1. M.E.A. dried End crystals (nm114) are built but switched off, because they change your End fight. a) Leave them off. b) Turn them on in the pack config (`[mea] dried-crystals = true` in `tools/modpack/btcf-server.toml`). Recommendation: a) until you have played the End fight once without them.

## Items that were left (PR 295)
Built: stone and iron ladders, iron fishing rod, dung apple, alchemy powder and ancient sand locators, rifle and rocket
launcher, sky base achievement, beds in the Nether, Blood Chest, Steel Locker, Steel Bunch, Ender Chest recipe, Hellforge,
Eclipse Bow with its two arrow achievements. Only `hit_burning_skeleton` still waits for a hook.

Evidence: (ran) `NightmareGearGameTests`, `NightmareStorageGameTests`, client start with the built jar; screenshots of the
blocks, the locker screen and the rod's cast on a dev client. (unknown) the bow's draw animation, locator dust in flight,
guns in play.

Choices that differ from the source, or are inferred:
- Heat times and fuel are halved, so the Hellforge holds 66000 ticks (netherrack 1600, nethercoal 5000, ground 200).
- Hellforge: fuel pulled from below counts once (the source adds the whole stack's worth and takes one item).
- Locators search a radius of 7 structure regions (inferred; the source searches 196 chunks) and show only the nearest.
- Beds work in the Nether only; the End keeps the game's rule. Endless daytime sleeping is not ported.
- The Hellforge does not show the item being smelted. The chests have no lid animation.
- Not ported: the merchant's rifle trade (the millstone route is in), the Blood Chest floating in water.

## More questions for the owner
2. Should beds also work in the End, as in Nightmare Mode? a) No, keep the End as it is. b) Yes. Recommendation: a), so
   beds can still be used as bombs in the End fight.

## Last four rows (2026-12-25)

- nm065 wip to done, nm077 wip to needs-playtest; nm013 and nm084 stay wip (what is left is in nightmare.tsv).
- New: librarian `nightmare_trades` list (in the pool only with Nightmare on), needle melting, Merchant level 5 trades, Bottle of Time, Creeper Oyster Stew, Cancer Mode lava oceans and Wither AI range.
- Not run: a real client, real Cancer Mode world generation, the Merchant screen.

## Slime rain look and the rest of Cancer Mode (nm013, nm084)
- (ran) Real client: green rain and splashes on day 33 in hardmode, Cancer Mode title screen and world list buttons, corrupted terrain in a new normal world.
- Corrupted terrain: `core/nightmare/CancerTerrain` applies the source's formulas to `BlendedNoise` (the 1.20 3D terrain noise). The unit mapping is (inferred), and the other noises the source also changes (height, depth) are left alone.
- The source's title pictures are collages of other people's images, so they were not copied: the words are drawn as coloured text.
- The title look follows the last world joined (client config `cancer-menu`).
- (unknown) Slime Rain look in multiplayer and with Embeddium or shaders.

## The owner's answers of 2026-12-25 (9b, 10b, 13b, 14b, 15b)
- `mea.dried-crystals` is on by default. A world made before keeps the `false` written in its `serverconfig/btcf-server.toml`.
- Beds in the End: Nightmare Mode lets one sleep there. They do not set the spawn point: the source never respawns a player in the End, and in 1.20 the exit portal would lead back to the bed.
- Blaze health 16 + 10 per stage (+10 eclipsed) with Nightmare on; M.E.A. alone keeps 20 and 24.
- Skeleton arrows hit for 4, 6, 8, 10 by stage. The source's code sets the arrow's damage to 2 to 8, which would hit for 4 to 13; the owner was asked about 4 to 10 and that is what is built.
- Merchant level 5: one splash potion of Healing II in the goods group, and a new group with a water or a lava bucket.
- (ran) GameTests `NightmareAnswersGameTests`. Not played.
