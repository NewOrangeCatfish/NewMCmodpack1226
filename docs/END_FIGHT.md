# END_FIGHT: triple elemental dragon fight before the Ender Dragon (design, no code yet)

Owner idea (2026-12-19): the End fight felt lackluster. New "stage 6": the player fights Ice and Fire's fire, ice and lightning dragons at the same time, with special attacks. When all three are dead, our adjusted BTW Ender Dragon spawns. Tags: (ran) measured, (read) read from a file or page, (inferred) reasoning, (unknown) not checked.

Update 2026-12-19 18:50 UTC: owner answered the first four decisions (section 8) and asked for a real run with Ice and Fire. Section 10 has the measured results. Still no game code: the only code added is the optional spike test and the `-PwithIaf` run switch. Sources of section 1 to 9: this repo on `dev` at `0ae8e990` (read), the Ice and Fire CE 1.2.7 Forge jar from Modrinth (read, class and member names and data files only, nothing copied, jar not kept), the public Modrinth and CurseForge pages (read), the MIT Nightmare Mode source in `work/nm-src` (read, owner approved on 2026-12-19, see `docs/NIGHTMARE.md`).

## 1. Verdict

Doable. Recommended shape: **an End fight phase machine in new code, not a new `NightmareStage` value**, with Ice and Fire reached only through the entity registry, NBT and vanilla attribute and event APIs (no compile dependency on it). About 6 draft PRs, the first three need no Ice and Fire jar to test.

## 2. What exists on dev (read)

- `core/nightmare/NightmareStage` has four values (`PRE_HARDMODE` 0, `HARDMODE` 1, `POST_WITHER` 2, `POST_DRAGON` 3). `progress()` is used as a number: the `MobScaling` formulas take 0..3 (Nightmare Mode's own numbers). Inserting a fifth value would shift every number or need a new row in each table.
- `NightmareStage.of(netherReached, witherSummonedOrEndReached, dragonKilled)` and `NightmareState.stageOf` read `WorldProgressData` (`netherReached`, `witherSummoned`, `endReached`, `dragonDefeated`). `HardcoreSpawn` sets `endReached` on the first End arrival.
- `NightmareEvents.onDeath` sets `dragonDefeated` when a vanilla `EnderDragon` dies. Ice and Fire dragons are not `EnderDragon` (they extend `TamableAnimal`, see section 4), so this keeps meaning "final dragon dead" with no change.
- `VanillaEventHooks.onDragonDeath` fires the BTW event `ender_dragon_killed` (achievement "Free the End"). `DragonXp` marks orbs from a dying `EnderDragon` as dragon orbs for the Vessel.
- Nothing on dev changes the vanilla dragon itself (no class matches in `endgame/`, `mob/`, `worldgen/`). BTW CE only has a dimension-switch grace period on it (read: `docs/vanilla-changes/mobs.md`). Nightmare Mode's dragon changes are still `missing` in `docs/features/nightmare.tsv` (nm042 The Twins, nm114 MEA dragon).
- Mixins work (`docs/MIXINS.md`, refmap and `verifyMixinJar` ran green), so touching `EndDragonFight` is possible.
- There is no Ice and Fire reference anywhere in code or data. `docs/DECISIONS.md` only lists it among the earlier pack's mods that have a 1.20.1 Forge build.

## 3. Nightmare Mode's version of this fight (read, MIT source)

NM calls it The Twins: the End is generated with a **second** vanilla dragon (`BiomeEndDecoratorMixin`), the portal and the dragon-defeated flag only happen on the second kill (`EntityDragonMixin`, static `BlockEndPortal.bossDefeated`). Other NM dragon changes: max health 200 times a configurable multiplier, damage per hit capped at `20 + (d - 20) / 6`, body parts take a quarter damage, explosions a third; it charges at the player (breaks obsidian while charging, no knockback taken); it fires a fireball every 25 or 40 ticks with a rider (skeleton 20 percent, invisible creeper 20, dire wolf 10, primed TNT 10, witch 3); nearby endermen become shadow zombies when it dies; arena blocks `specialObsidian` and `cryingObsidian` are immune to its block breaking.

Our idea replaces the "second dragon" with three Ice and Fire dragons first. Decision 1 below covers dropping nm042.

## 4. Ice and Fire facts that matter (CE 1.2.7, read)

- Two forks share mod id `iceandfire`: **Ice and Fire CE** (IAFEnvoy, Modrinth `VpmCsizY`, 1.20.1 Forge, LGPL-3.0, versions up to 1.2.7 of 2026-07-18, requires the libraries Uranus and Jupiter) and the original **Ice and Fire: Dragons** (Alexthe666, CurseForge 264231, LGPL-3.0, last 1.20.1 build 2.1.13 beta 5 of 2024-08-15). Which one the owner's earlier pack uses is (unknown).
- Entity ids from the lang file: `iceandfire:fire_dragon`, `iceandfire:ice_dragon`, `iceandfire:lightning_dragon` (the original uses the same names (inferred)). All extend `EntityDragonBase` extends `TamableAnimal`. They are multipart entities with `IafDragonLogic`.
- Stages 1 to 5 by age; stage 5 is 404 to 500 HP (wiki); stage 4 and 5 normally spawn only in caves.
- NBT keys seen in the class (read): `Stage` (the saved value is not the stage: ran, it reads 0 after load; the stage comes from `AgeTicks`), `AgeTicks`, `AgingDisabled`, `Variant` (colour), `Gender`, `HasHomePosition`, `HomeAreaX/Y/Z`, `Hunger`, `Sleeping`, `Command`, `TamedDragon`, `Flying`, `Hovering`. Public methods: `getDragonStage`, `getAgeInDays/setAgeInDays`, `growDragon`, `updateAttributes`, `isBreathingFire`, `setBreathingFire`, `setFlying`, `setVariant`, `setGender`, `homePos`, `hasHomePosition`.
- Built-in attacks: air `SCORCH_STREAM`, `HOVER_BLAST`, `TACKLE`; ground `BITE`, `SHAKE_PREY`, `TAIL_WHIP`, `WING_BLAST`, `FIRE`. The lightning dragon marks a lightning target (`setHasLightningTarget`, `setLightningTargetVec`). Per-element damage config: `attackDamageFire/Ice/Lightning`; global `maxHealth`, `griefing`, `canDespawn`, `sleep`, `explosiveBreath`, `dragonFlightSpeedMod`.
- Data: entity tag `iceandfire:dragon_targets` **contains `minecraft:ender_dragon`, `minecraft:wither` and `minecraft:player`**: a wild dragon hunts the vanilla Ender Dragon, so the two must never coexist. Block tag `iceandfire:dragon_block_break_blacklist` (chests, beacon, spawner) can be extended from our data pack to protect arena blocks (tags merge). Damage types `iceandfire:dragon_fire`, `dragon_ice`, `dragon_lightning`.
- Events: CE's API is its own event objects (`IafEvents.ON_DRAGON_FIRE_BLOCK`, `ON_DRAGON_DAMAGE_BLOCK`, `ON_GRIEF_BREAK_BLOCK`) on the Uranus bus, not the Forge bus. They need the CE classes at compile time, so **do not use them**. Forge events on the entities (`LivingDeathEvent`, `LivingHurtEvent`, `EntityJoinLevelEvent`, `MobSpawnEvent.FinalizeSpawn`, `LivingChangeTargetEvent`) work on any `LivingEntity`, so they are the integration surface.
- Licence: LGPL-3.0 for both. We link nothing and bundle nothing; we only call into it by registry id and NBT, and the pack ships the jar as a separate mod, so the licence puts no duty on our MIT code (inferred, not legal advice). No Ice and Fire art or sounds are copied.
- Checked in section 10 (ran): spawn by registry id in the End, death event, attribute modifier. Still (unknown): AI movement and attacks against a player, that tags and NBT match the original fork.

## 5. Design

### 5.1 Name and state
Owner's "stage 6" becomes the **Elemental Trial**, a phase of the End fight. Keep `NightmareStage` as is. New pure class `core/endfight/EndFightPhase`: `NOT_STARTED -> ELEMENTAL -> INTERLUDE -> EMPEROR (vanilla dragon, adjusted) -> DONE`. New saved data `EndFightData` (`btcf_endfight`): phase, which of the three types are dead (kills persist), and the fight tick counter. It does not touch `WorldProgressData`. Pure logic gets JUnit; wiring gets GameTests.

### 5.2 Gate the vanilla dragon
Vanilla's `EndDragonFight` (inferred from vanilla 1.20.1, Mojang code not read here) spawns the dragon from `findOrCreateDragon` when the arena is loaded, a player is in the End and no dragon is known. Plan: one mixin on that method that cancels it while phase is not `EMPEROR`, plus an invoker to call it when the interlude ends. Fallback without a mixin: cancel `EntityJoinLevelEvent` for `EnderDragon`, but vanilla retries every 1200 ticks and writes the UUID of a dragon that never joined, so the mixin is cleaner.
End portal, egg, crystals and pillars stay vanilla, so the final dragon fight keeps the crystal-heal mechanic.

### 5.3 Spawn and drive the three dragons (`endfight/elemental/`)
- Trigger: first tick a player is in the End with phase `NOT_STARTED` and the arena loaded. Spawn the types not yet dead, at three points on a ring (radius 55, y 85 to 105, 120 degrees apart), stage 5 by `AgeTicks` = 125 x 24000 (stage = age in days: 25, 50, 75, 100; ran: gives 500 max health), `AgingDisabled`, `setPersistenceRequired`, home position at the island centre, target the nearest player. Message "The elements are awake" and a title.
- Health: base value is global in Ice and Fire (500 at stage 5, ran), so apply a multiplicative attribute modifier per dragon (ran: +50 percent gives 750 and is still there 100 ticks later) (scaled by player count, default 1.0 for one player) and set health to max. Damage cap per hit like NM (`20 + (d - 20) / 6`) via `LivingHurtEvent`, config-gated.
- Immunities: each dragon is immune to its own element (Ice and Fire does this itself, read: `isInvulnerableTo` is overridden on the lightning dragon). Players need the matching counters: ice and lightning dragons are hurt by fire, fire dragon by frost or by steel and enchants. Document the matrix in the guide.
- Keep them fighting: wild dragons stay idle next to a player (ran), so the controller sets the target itself every 20 ticks (ran: that wakes a sleeping lightning dragon and makes the fire dragon start breathing). Idle dragons sit or sleep because the End has no daytime (`isTimeToWake` is the overworld day for fire and ice, the night for lightning, read), so never leave one without a target.
- Leash: dragons that leave a 160 block radius are pulled back; with no player in the End for 3000 ticks the living ones despawn and phase returns to `NOT_STARTED`. Kills persist, wounds do not.
- Boss bar: one bar per dragon (three `ServerBossEvent` with the element colour), removed on death.
- Griefing: data-pack additions to the block break blacklist (bedrock, end portal, obsidian pillars are optional); our own scripted attacks never break blocks.

### 5.4 Special attacks (our own, `endfight/elemental/attacks/`)
Scheduler in pure code (`AttackScheduler`: cooldowns, telegraph length, who may fire, deterministic with a `RandomSource`), execution in Forge wiring. Every attack has a 40 to 60 tick visible telegraph (particles and sound) so it is dodgeable.
| Attack | Element | What it does | Counter |
|---|---|---|---|
| Ember Rain | fire | volley of large fireballs aimed at where the player will be, 3 to 5 | keep moving, take cover |
| Scorched Ring | fire | ring of fire around the player after a telegraph, 6 seconds | leave the ring |
| Frost Nova | ice | expanding ring, slowness and freeze ticks on hit | jump over it (ring is flat) |
| Glacier Spikes | ice | spikes erupt under player positions in a line | sidestep after the telegraph |
| Chain Lightning | lightning | bolts at marked positions, arc to a second player within 6 blocks | spread out, do not stand in water or on tall metal |
| Convergence | all three, only while all three live | all three mark the same player, a 5 second wind-up, three beams cross at the spot, huge damage | hide behind an obsidian pillar (they absorb it) |
| Enrage | the survivors | when one dragon dies the others gain its attack and 20 percent speed; with one left it uses all three elements | kill order is a choice |
Numbers (damage, radius, cooldown 8 to 14 seconds, Convergence every 45 seconds) are (inferred) first guesses for the balance pass; none are measured.

### 5.5 Interlude and the final dragon
When the last of the three dies: phase `INTERLUDE` for 200 ticks (storm effect via `BtcfFx`, roar, message, drops shower), then `EMPEROR`: spawn the vanilla dragon through the invoker. The adjusted dragon comes from the Nightmare list: health 200 times a multiplier, damage cap, charge, minion fireballs, shadow zombies on death (nm042, nm114, nm059-style rows). These are a separate PR set owned by the Nightmare thread; this design only needs the phase to read a flag `EndFightData.phase == EMPEROR`. Final death sets `DONE` and the existing `dragonDefeated` flag (no code change there).

### 5.6 Rewards and advancements
- Elemental drops come from Ice and Fire's own loot tables (scales, blood, hearts, skulls), which feeds the tech-tree thread. Dragon XP of the three goes to the Vessel the same way as the Ender Dragon's (extend `DragonXp.nearDeath` to the three types) (decision 5).
- New advancements in the End Game tab, fired through `BtcfAdvancementApi.fire`: `elemental_dragon_killed` (fact `element`), `elemental_trio_slain`, `convergence_survived`, `elemental_no_death`. `tools/gen_advancements.py` builds advancements from `data/achievements.json` only (150 BTW entries), so it needs an `extras` list input first.

### 5.7 Config
`endfight.elemental.enabled` (default false), `endfight.elemental.healthMultiplier` (1.0), `endfight.elemental.perPlayerScale` (0.5), `endfight.elemental.damageCap` (true), `endfight.elemental.convergence` (true), `endfight.elemental.requireIceAndFire` (see decision 3).

## 6. Code changes by PR (all in new packages unless noted)

| # | PR | Touches | Test |
|---|---|---|---|
| 1 | Phase machine, saved data, config, `EndFightPhase`, `AttackScheduler` | new `core/endfight/`, new `endfight/EndFightData`, one line in `BtcfConfig` | JUnit |
| 2 | Vanilla dragon gate (mixin on `EndDragonFight`, invoker, interlude, hand-off flag) | new `mixin/EndDragonFightMixin`, entry in `btcf.mixins.json` | GameTest: vanilla dragon absent until phase `EMPEROR`; reaches `EMPEROR` |
| 3 | Elemental controller with stand-in entities (registry id to adapter map, tests use vanilla mobs as stand-ins), kill tracking, leash, boss bars, persistence | new `endfight/elemental/` | GameTest with stand-ins: three spawn, kills persist, despawn on empty End |
| 4 | Ice and Fire adapter: spawn by id, NBT, attribute modifier, home, target, damage cap, immunities | new `endfight/iaf/` | GameTest only if the jar is on the run classpath (see 7); else needs-playtest |
| 5 | Attacks (table in 5.4) with `BtcfFx` effects | new `endfight/elemental/attacks/` | JUnit scheduler; GameTest per attack on a stand-in target |
| 6 | Advancements, lang, `DragonXp` extension, docs, `STATE.md` | `tools/gen_advancements.py`, `DragonXp` | existing wiring tests |
No edits to `nightmare/` or `core/nightmare/` are needed. The only shared files touched are `BtcfConfig`, `btcf.mixins.json`, the lang file and `gen_advancements.py` (union-merge the lang file as in the notes).

## 7. Testing without a human
- Stand-in adapters (PR 3) let GameTests cover everything except Ice and Fire's own AI.
- Optional runtime check: add the CE jar plus Uranus and Jupiter as a `runtimeOnly` Modrinth dependency in a separate run configuration. (unknown) whether the headless GameTest server boots with it (JEI needed another library last time). Results of the real fight are `needs-playtest` either way.
- Feature rows stay `needs-playtest` until the owner plays it.

## 8. Decisions (owner answered 2026-12-19, see section 10 for what changed)
Answered: 1 yes (drop Twins nm042, one adjusted dragon as the finale), 2 yes (stage is an End fight phase), 3 yes (skip the trial if Ice and Fire is missing), 4 yes (target CE 1.2.7; source may be read; done, section 10). Left open: 5 XP and loot, 6 multiplayer scaling, 7 anti-cheese. Original list:
1. **Drop NM's "Twins" (nm042, two vanilla dragons) in favour of this fight?** Recommend yes: keep one adjusted vanilla dragon as the finale, drop the second one.
2. **Stage naming.** Recommend: Elemental Trial as an End fight phase, `NightmareStage` unchanged (4 values keep NM's numbers). Alternative: add a real fifth world stage, which forces a new column in every mob table.
3. **If Ice and Fire is missing:** recommend the trial is skipped and the vanilla dragon spawns as today (so the mod works alone). Alternative: ship three simple own flying mobs as stand-ins (large extra work).
4. **Which fork:** recommend target CE 1.2.7 first (on Modrinth, actively maintained, libraries Uranus and Jupiter), keep the code on registry ids and NBT so the original 2.1.13 also works if its ids match (unverified). Needs the owner to say which one the pack ships.
5. **XP and loot:** recommend the three dragons' XP goes to the Vessel like the Ender Dragon's, loot stays Ice and Fire's.
6. **Multiplayer scaling:** recommend per-player health scale 0.5; owner may want solo-only tuning.
7. **Anti-cheese:** recommend leash plus "wounds reset, kills persist"; owner may prefer all-or-nothing.
8. **May we read the Ice and Fire source** (LGPL, public) for exact AI and NBT behaviour? `CLAUDE.md` says never read another repo; this investigation read only the published jar's member names and data files. Reading source needs the owner's yes, like the Nightmare Mode source had.

## 9. Not done and risks
- No code, no test, no jar run. Everything about the live behaviour of Ice and Fire dragons in the End void is (unknown) until PR 4's spike.
- The mixin target name in `EndDragonFight` is from memory of vanilla (inferred) and must be confirmed with the Mojang-named dev jar when PR 2 starts.
- Dragon corpse and death-event behaviour could force tracking by `DeathStage` instead of `LivingDeathEvent`.
- The Ice and Fire CE 1.2.x line moves fast (four releases in 2026); pin a tested version in `docs/DECISIONS.md` when PR 4 lands.

## 10. Spike results with Ice and Fire CE running (ran, 2026-12-19)

How to repeat: `GRADLE_EXTRA="-PwithIaf -PsrgMcp=$(find ~/.gradle/caches/minecraftforge -name srg-mcp.srg | head -1)" tools/run_gametests.sh`. `build.gradle` adds Ice and Fire CE 1.2.7, Uranus 2.2.6-bugfix.2, Jupiter 2.3.7, Cloth Config 11.1.165 and Architectury 9.2.14 as runtime-only renamed dependencies (Modrinth maven) and tells Mixin to remap their refmaps. Off by default; the normal build and tests never see it. What it took (ran): the plain jars crash on start because their mixins name SRG methods; Architectury (nested in Uranus) needs its own renamed copy; `mixin.env.remapRefMap` with ForgeGradle's `srg-mcp.srg` fixes the refmaps. A production-style Forge server was tried first and dropped: it only launches the dedicated server, which needs the Minecraft EULA, and there is no production GameTest launch target.

Results of `IceAndFireSpikeGameTests` (new file, skips itself when `iceandfire` is not loaded):
| Question | Result |
|---|---|
| Are the 3 types registered? | yes: `iceandfire:fire_dragon`, `ice_dragon`, `lightning_dragon` |
| Spawn by `EntityType.create` plus NBT in `minecraft:the_end` at y 100? | yes, all three alive after 100 ticks |
| Stage 5 and health? | `AgeTicks` = 3,000,000 gives max health 500 (config default); `Stage` NBT is not the control |
| Does a multiplicative health modifier survive? | yes: 500 to 750 and still on after 100 ticks |
| Death event? | `LivingDeathEvent` fired exactly once per dragon, at tick 0 of the death; `hurt(genericKill, MAX)` returned true and health 0 |
| Does the dragon vanish on death? | no: after the kill two corpses were still in the world 900 ticks later (`alive` false, `removed` false), one was removed within 60 ticks (cause unknown). Track kills by the death event, never by removal |
| Do wild dragons hunt a player on their own? | no: three stage 5 dragons 45 blocks from a mock player did nothing for 800 ticks (no target, no movement; the lightning dragon was asleep) |
| Do they react to `setTarget`? | the lightning dragon woke at once and the fire dragon started breathing fire for about 400 ticks; none moved closer in 800 ticks (they started 45 blocks away at a mock player in the test level), so whether they fly and attack is (unknown) |
The suite result of the runs: 664 of 664 passed in the run with the spawn and death tests. In the two runs with the hunt test, 1 and 2 unrelated tests failed (`lensbeamlightsdetectoratadistance`, `zombieandskeletonscalewiththestage`); the same tests passed in the run without the hunt test. Cause (unknown); the hunt dragons add CPU load and the suite has timing-sensitive tests (inferred). The spike is not in the normal run, so dev is not affected.

Ice and Fire source (read, `IAFEnvoy/IceAndFire-CE`, branch `1.20.1`, version 1.3.3, which is newer than the 1.2.7 jar tested; cloned into the gitignored `work/iaf-src`, nothing copied): stage is days of age (25, 50, 75, 100, wild age clamps at 128); `updateAttributes` sets base values and only touches its own armor modifier UUID, so our modifier is safe; death runs `updatePostDeath` (model dead, death stages, removal after `ageInDays / 5` stages); targeting is `DragonAITarget` (players, checks size and line of sight) and `DragonAITargetNonTamed` (entity tag targets); `IafDragonLogic` makes a dragon go to its roost and sit when it is not "time to wake" and has no target.

Not done and still (unknown): a dragon actually flying at and hurting a player in the End; whether the 1.3.3 source behaves like the 1.2.7 jar; the `EndDragonFight` mixin target name (needs the Mojang-named dev jar when PR 2 starts); the original Ice and Fire 2.1.13.

## 11. Implemented core (PR 170, ran 2026-12-19)

What is in the code now (`endfight/`, `core/endfight/`, `mixin/EndDragonFightMixin`):
- Phase machine `EndFightMachine` (NOT_STARTED, ELEMENTAL, INTERLUDE, EMPEROR, DONE), saved data `btcf_endfight`, 8 JUnit tests.
- Gate: mixin cancels `EndDragonFight.findOrCreateDragon` and hides the vanilla boss bar while the machine holds the vanilla dragon (Mojang names checked with javap). The trial only runs when `endfight.elemental-trial` is true AND all three Ice and Fire types are registered. Otherwise nothing changes (vanilla dragon spawns as today).
- Controller `EndFightController`: spawns the 3 dragons by registry id on a ring of radius 40 around the players in the End, sets `AgeTicks` (stage 5) and `AgingDisabled`, applies a health modifier (config `health-multiplier`), makes the dragons tougher per player (section 16), re-targets the nearest survival player every 20 ticks, leashes strays beyond 160 blocks, three coloured boss bars. Kills persist; with no player in the End for 3000 ticks the living dragons are removed and respawned next time. Dragon drops are cancelled unless `endfight.keep-dragon-loot` (default false, owner dislikes Ice and Fire loot).
- Config (server): `endfight.elemental-trial` false, `health-multiplier` 1.0, `toughness-per-player` 2.0, `keep-dragon-loot` false.
- A world that already killed the dragon (`WorldProgressData.dragonDefeated` or vanilla "previously killed") is marked DONE, so the trial never runs there.

Findings (ran):
- Forced chunks at the edge of a forced area do not entity-tick and entities added there vanish silently. In the real End the same holds for chunks no player keeps loaded, so the spawn ring is centred on the players, never on the island centre; `spawn` verifies the entity exists and returns null otherwise.
- Real dragons (`-PwithIaf`, `iafTrialControllerDrivesRealDragons`): all 3 spawn, FIRE and ICE fly in within 100 to 200 ticks, the mock player went from 20 HP to 0, so they do hurt a target. The lightning dragon needs longer to start (it first sat 42 blocks away, later flew). Dragons also lose HP to each other (`dragon_targets` tag), which the controller does not stop yet.
- Tests: 6 stand-in GameTests (allays in the real End level) plus the real-dragon test; full suite with Ice and Fire: 742 pass. Fixed on the way: `PlayerRules.tick` cast every player to `ServerPlayer`, which crashed on GameTest mock players.

From the Nightmare thread (`docs/NIGHTMARE_DATA.md`, "End fight"): NM's dragon fires a large fireball every 25 ticks with riders (20% wither skeleton, 20% invisible charged creeper, 10% dire wolf, 10% TNT, 3% witch), a charge that ignores hits, and a damage cap of `20 + excess / 6`. That belongs to the adjusted vanilla dragon (EMPEROR phase), not to the trial.

Still open: special attacks, advancements, `DragonXp` extension, Convergence, dragon-vs-dragon friendly fire, anti-cheese (owner decisions in section 8), and a human playtest.

### 11.1 Fixes after the owner's first playtest (ran, 2026-12-19)
- **`/kill` skipped the death tracking.** `/kill` removes a mob with reason KILLED and fires no `LivingDeathEvent` (ran: `iafTrialEndsAfterTheRealDragonsAreKilled` failed first with phase ELEMENTAL, mask 0), so the trial never released the Ender Dragon. A tracked trial dragon that leaves the level with reason KILLED now counts as killed (`EntityLeaveLevelEvent`); same for the vanilla dragon in EMPEROR. The release itself was proven separately with the real vanilla fight (`vanillaDragonComesWhenTheTrialReleasesIt`: control spawns, ELEMENTAL holds it back, EMPEROR spawns it).
- Colours: the dragons get Ice and Fire `Variant` red (fire), blue (ice), amethyst (lightning).
- End crystals heal the trial dragons (vanilla rate, 1 HP per 10 ticks, nearest crystal within 32 blocks, beam shown). Damage from crystals stays vanilla.
- Spawn points: `freePoint` tries other angles, radii and heights until a 9x9x9 box is free of blocks (a dragon had spawned inside an obsidian pillar).
- Extra crystals (replaced in section 14): floating crystals at release. Now obsidian towers, see section 14.
- Every trial dragon has the scoreboard tag `btcf_trial`: `/kill @e[tag=btcf_trial]`. Operator command `/endfight status|skip|reset`: `skip` releases the Ender Dragon at once, `reset` restarts the trial.
- Found on dev: the tech tree pack (`techtree/pack/btcf_techtree/data/iceandfire/worldgen/placed_feature/*_dragon_{cave,roost}.json`) points at configured features that do not exist in Ice and Fire CE 1.2.7, so a world with Ice and Fire 1.2.7 fails to load its registries. Reported to the coordinator; the tech tree thread owns the fix. The playtest zip is built with those 6 files left out until then.
- Not done: the adjusted vanilla dragon (fireballs with riders, charges, lightning on crystal break, boss bar behaviour) from `docs/NIGHTMARE_DATA.md`.

## 12. Special attacks (ran 2026-12-19)
`core/endfight/AttackScheduler` (pure, 6 JUnit tests) decides when each living dragon starts an attack: first attack after 10 s, then every 8 to 14 s, from its own element's attacks plus those of every dead element (Enrage); Convergence every 45 s (first after 30 s) only while all three live, and it silences the others for 7 s. `endfight/ElementalAttacks` runs the effects after a telegraph of 2 s (Convergence 5 s): particles and a sound at the place the target stood, so moving dodges it.
| Attack | Effect (first guesses for the balance pass, inferred) |
|---|---|
| Ember Rain | 4 large fireballs (power 1) spread around the target |
| Scorched Ring | fire blocks on a ring of radius 4, entities on the ring burn 6 s and take 4 |
| Frost Nova | within 7 blocks: 6 freeze damage, frozen ticks, slowness II 5 s |
| Glacier Spikes | 5 spots on a line to the target: 8 damage and a knock-up |
| Chain Lightning | 3 visual bolts at the target and two random marks, 7 damage within 3 blocks, 4 to any other player within 6 blocks of a hit one |
| Convergence | each dragon fires a beam at the spot, 14 damage within 2 blocks unless a block is in the line (obsidian cover works, tested) |
Tests: `specialAttacksHurtAndConvergenceIsBlockedByObsidian`, `livingDragonsStartAttacksOnTheirOwn` (stand-ins) and the real-dragon run (no exception, 780 GameTests pass with Ice and Fire). The numbers are untested by a human.

## 13. The Ender Dragon after the trial (EMPEROR phase, ran 2026-12-19)
Config `endfight.emperor-rules` (default false; the playtest installer sets it with the trial). `core/endfight/EmperorRules` (3 JUnit tests) and `endfight/EmperorEvents` apply Nightmare Mode's rules from `docs/NIGHTMARE_DATA.md` to the vanilla Ender Dragon in the End:
- A large fireball every 25 ticks at the nearest survival player within 80 blocks, with a rider by the source odds: 20% wither skeleton (half with a stone sword), 20% invisible charged creeper, 10% dire wolf, 10% TNT (fuse 60), 3% witch, 37% none.
- Hits above 20 count `20 + excess / 6` (the vanilla body-part divide stays).
- Breaking an End crystal by hand or arrow strikes the player with lightning: magic damage `2 x stage + rand(0..3) + 3`, slowness, mining fatigue, nausea, blindness and weakness, shortened by plate armor points (boots 1, leggings 3, breastplate 5, plate helmet or Ender Spectacles 1).
- Dragon death turning Endermen into Shadow Zombies is already in `nightmare/EndRules` (Nightmare thread).
Test: `emperorRulesCapHitsLaunchRiddenFireballsAndStrikeCrystalBreakers` (a 200 damage hit costs 50 HP; about 63% of 60 fireballs carry a rider; the crystal breaker gets slowness and weakness; Forge fake players are invulnerable so the damage number is only unit tested).
- The charge: at the fireball tick, 1 in 20, when none runs and the cooldown (first `100 + rand(400)`, then `200 + rand(200)` ticks) is over, the dragon enters the vanilla `CHARGING_PLAYER` phase aimed at the player. Not ported: ignoring hits while charging and breaking obsidian.
- A crystal explodes (power 6, fire) when a player is within 2 blocks; crystals are immune to explosions (no chain reaction).
- The rules are on when `endfight.emperor-rules` is true or Nightmare Mode is on (`nightmare.enabled`).

## 14. Fixes after the owner's second playtest (2026-12-20)
Root cause of three of the five reports (ran for the mechanism in the code and the vanilla source, (unknown) in the owner's world): a dragon added to a chunk that does not tick yet is hidden from `ServerLevel.getEntity`. The first trial of a player who has just come through the portal spawned the dragons into such chunks, `spawn()` saw `getEntity == null`, and the dragons were never put into `EndFightData.dragons()`. Untracked dragons get no boss bar, no target, and their deaths count for nothing, so the interlude and the Ender Dragon never came. After `/endfight reset` the player stands in settled chunks and everything worked, which is what the owner saw.
- **Tracking** (`EndFightController`): a fresh trial dragon is tracked by its join event (`onFreshJoin`), not by a lookup; an untracked trial dragon that exists is taken over each step; an element with no dragon for three steps is spawned again; spawn points prefer chunks that tick; a tracked dragon that is dead but still in the level counts as killed (`reapDead`). Boss bars are cleared when the server stops (a static map leaked between worlds in one game session).
- **Ender Dragon release** (`EndFightGate.releaseEmperor`): vanilla's own check needs the whole arena to tick, a player within 192 blocks of the island and a world whose `dragonKilled` flag is false (a world that killed the dragon earlier never respawns it). The release now clears the flag and creates the dragon like `EndDragonFight.createNewDragon`; in the EMPEROR phase it is repeated when no dragon exists for three steps. `/endfight skip` does the same at once and reports the result.
- **Crystal towers** (`EndTowers`): `endfight.extra-crystals` (default 10) vanilla `SpikeFeature` towers (obsidian cylinder radius 2 to 3, bedrock cap, crystal on top), 24 to 96 blocks from the centre, height 70 to 100, at least 14 blocks apart, on loaded entity-ticking ground, two per step, counted in the world data (`TowersPlaced`). They are placed when a player first reaches the End while the trial or Nightmare rules are on, so the crystals are there for the elemental dragons too (10 vanilla plus 10 = 20).
- **Ender zombies**: with Nightmare Mode on, the first dragon death of the End fight (elemental or Ender Dragon, or a world that already killed it) turns the Endermen within 200 x 150 x 200 into Shadow Zombies and stops natural Enderman spawns; Shadow Zombies spawn in the End from then on (`shadow_zombie_end` biome modifier, gated in `ShadowZombie.checkSpawnRules`). This follows the Nightmare source (Enderman spawns stop with the first dragon's death) (read, docs/NIGHTMARE_DATA.md). Before the first kill the End keeps its Endermen.
- **Crystal-head zombies**: one in six Shadow Zombies that appear in the End carries an End crystal on its head (rides it). The crystal heals dragons like any crystal, explodes when a player comes within 1 block (emperor rules), and dies with the zombie. The 1 in 6 is inferred: the add-on's numbers for the "crystalhead" zombie are unknown (nm049).
- **Gloom in the End**: works for survival players while Nightmare Mode is on and no Ender Spectacles are worn (GameTest `endGloomWorksForSurvivalPlayersAndNotForCreativeOrSpectacles`). Creative players are exempt by design (BTW rule); all End screenshots of the playtest have no hearts, so the owner was in creative.
Tests: JUnit `EndermenGoneTest`; GameTests `extraCrystalTowersStandWithACrystalOnTop`, `dragonsThatLostTheirTrackingAreFoundAgainAndGetBars`, `releaseCreatesTheEnderDragonEvenIfVanillaThinksItIsKilled`, `elementalDeathTurnsEndermenIntoEnderZombies`, `endGloomWorksForSurvivalPlayersAndNotForCreativeOrSpectacles`, `crystalHeadZombieCarriesACrystalThatDiesWithIt`, and the main trial test now also expects a real Ender Dragon after the release.

## 15. Dragons stay where a player can reach them (ran 2026-12-28)
Ice and Fire dropped dragons under the End island and left them there. `endfight/DragonReturn` sends a falling dragon
flying again and brings back one that nobody can see under the island. Report: `docs/threads/end-dragons.md`.

## 16. Tougher with more players (owner, 2026-12-29)
The three elemental dragons are twice as tough for each player after the first: 2 players 2x, 3 players 4x. A player who
joins late counts from then on, as if there from the start. Each person counts once per attempt; dying or leaving does
not lower it; a reset trial counts afresh. Spectators and creative players do not count. It is done on the damage the
dragons take (and on crystal healing), not their maximum health, which the game caps at 1024. The Ender Dragon does not
scale. Config: `endfight.toughness-per-player` (2.0; 1.0 = off). It replaces `per-player-scale`.
