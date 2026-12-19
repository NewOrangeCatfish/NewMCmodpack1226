# Playtest 1 fixes (thread "Fix playtest bugs")

Owner playtest 2026-12-19 (Nightmare mode, Forge 1.20.1 client). Branch `claude/project-thread-lzp933`, merged into `dev`.

| Bug | Fix | Evidence |
| --- | --- | --- |
| Chewed log showed the bark-grain stump texture; BTW shows smooth wood with the bark chipped off | New own textures `<wood>_chipped_log.png` (`tools/gen_chipped_textures.py`, mean colour of the stump texture, smooth mottling), chewed log models use them for the sides, `tools/gen_log_models.py` also writes the item/particle model | (ran) models regenerate, wiring GameTest; the look needs the owner's eyes |
| Respawn put the player at the exact same spot twice | The BTW "soft respawn" (die within 10800 ticks, come back to the same place) is off by default (`HardcoreSpawn.softRespawnEnabled`); a new random spawn must be at least 128 blocks from the previous one | (ran) GameTest `everyRespawnPicksANewPlace` |
| Spiders neutral in daylight | `mob/DaylightHostility` swaps vanilla `Spider$SpiderAttackGoal` / `SpiderTargetGoal` (which give up in bright light) for plain melee and nearest-player goals | (ran) GameTests `spiderGoalsDoNotGiveUpInDaylight`, `spiderHuntsAPlayerAtNoon` |
| Skeletons burn in daylight (also the ones made from sun-killed zombies) | `MobSunBurnMixin` makes `Mob.isSunBurnTick` false for every `AbstractSkeleton`; zombies still burn | (ran) GameTest `skeletonsDoNotBurnInDaylight` (zombie control burns, skeleton does not) |
| Cows and horses do not hit back | `mob/KickBack`: an adult cow or horse that a player hits from 3 blocks or less kicks once a second (cow 2, horse 3, shove). Panic (running away) is vanilla's | (ran) GameTests `cowsAndHorsesKickBackOnceASecond`, `hitCowKicksBackAndRunsAway`. Damage numbers inferred |
| Zombie lunge not seen | Real goal now tested end to end (`realZombieLungesWithItsGoal`) | see STATE.md |
| Creeper leap missing | `nightmare/CreeperLeapGoal` (2 to 7 blocks, line of sight, every 30 to 49 ticks, hop 0.45 / 0.42) | (ran) GameTests `realCreeperLeapsWithItsGoal`, `creeperLeapNumbers`. Numbers inferred (NM code not read) |
| No BTW status words, no day clock, no Blood Moon countdown | `client/StatusHud`: Blood Moon line (red), Day/Night N, clock hh:mm, optional play time, then the ladder words (gloom, health, hunger, fat). `core/hud/HudText` is the pure text logic; `HudSync` packet carries Nightmare on/stage/Blood Moon. Client config `show-status-words`, `show-date-timer`, `show-real-timer` | (ran) JUnit `HudTextTest` with the owner's screenshot values (Day 1 07:25, Night 3 04:25, 8 days); the drawing needs a playtest |

Master of Time is a separate add-on the owner uses; its idea (date and play timer block) is what `StatusHud` copies, as our own code.

Fat indicator: the fat ladder words (Plump, Chubby, Fat, Obese) now show in the status block, and the fat torso model already exists (`HumanoidModelFatMixin`). A fat overlay on the hunger bar itself is not drawn (unknown whether BTW has one).
