# Thread: automate the needs-playtest checks

Goal: give every `needs-playtest` row outside `nightmare.tsv` a headless test, or one line saying what a person has to look at.

## Result

- 347 rows were `needs-playtest`. 47 are left, all looks or screens. Their one-line checks are in [`../PLAYTEST_CHECKS.md`](../PLAYTEST_CHECKS.md). (ran)
- The other 300 name their tests in [`../playtest-evidence.tsv`](../playtest-evidence.tsv). `tools/audit_features.py` reads it, marks those rows done, and `--check` fails if a key no longer matches a row or a named test is gone. (ran)
- Full run: build, all 1050 GameTests and the four `--check` tools pass with `dev` merged in. (ran)
- New test classes, every test in its own batch: `AchievementPathGameTests`, `PossessionPathGameTests`, `BtwGapGameTests`, `RopeAndMillGameTests`, `MenuAndThrowGameTests`, `CraftAndUseGameTests`, `BlockStateGameTests`, `FxGameTests`, plus `PathPlayers` (a real `ServerPlayer` helper).

## Bugs found and fixed

1. Achievements for eating a partly crafted item never fired (2 achievements).
2. Blasting oil never exploded. It now does, when dropped hard, and when the person carrying it is hurt (BTW behaviour).
3. An exploding death was processed twice (two death messages).
4. The level 4 beacon's wool boots did nothing.
5. The cross-dimension respawn achievement never fired.
6. One event that should give a parent and a child achievement gave only one.
7. Villagers could not be possessed.
8. A soul urn did not cure a zombie villager.
9. Instant baiting did not work.
10. A rope could not be hung by hand, or taken back from an anchor.
11. Breaking a vertical wind mill also broke the three axles under it.
12. The infernal enchanter had no candles.
13. Chickens would not eat BTW wheat seeds.
14. Sounds and particles nothing ever sent: Nether water clouds, smouldering log cinders, falling netherrack and bloodwood moans, detector and buddy block click, hopper clank and pops, loom pop, overpowered machine bang, soulforge awakening chime.
15. The block dispenser screen did not mark the slot that goes out next.

16. Two full-run failures, both fixed: Scroll Master could be earned with a wooden sword (BTW always compares with soulforged steel), and some of the new tests left world progress changed for later tests.

No balance or tech tree gate was changed.

## Questions (my pick is used until the owner answers)

1. Curing zombie villagers: BTW only allows the soul urn and turns the golden apple cure off. Options: A, keep both (my pick, nothing removed); B, turn the apple cure off as BTW does.

## Not tested

- How anything looks or sounds in a client. That is the 47 lines.
- The effect tests prove the server sends the effect, not that the client draws it.
- The dev client (`tools/client_shots`) started with these changes and reached a world; the dispenser's frame and the enchanter's candles were seen there. (ran) The built jar was not started in a production client.

## Traps for later threads

- A test player from `PathPlayers.join` is marked as a vanilla client, so mod packets are skipped. Set the channel attribute `fml:netversion` to `FML3` to read them (see `FxGameTests`).
- `docs/features/*.tsv` must start every row with a status (`FeatureAuditTest`), so other tables go in `docs/`.
- A death message is gone after death; read it from a `LivingDeathEvent` listener.

## Second job: `nightmare.tsv`

### Result

- 130 rows: 112 done, 11 `needs-playtest`, 6 `wip`, 1 skip. (ran)
- The tests behind the rows are in [`../playtest-evidence.tsv`](../playtest-evidence.tsv) (table `nightmare`, key = row id). `tools/audit_features.py` now applies them to `nightmare.tsv` too. The 11 checks, and done rows that are still worth a look, are in [`../PLAYTEST_CHECKS.md`](../PLAYTEST_CHECKS.md).
- Full run: build, all 1163 GameTests, the four `--check` tools and the client start (`boot_check.py`) pass. (ran)
- New: `NightmareProofGameTests`, `MeaProofGameTests` (every test in its own batch), JUnit `NightmareAchievementSourcesTest` (every Nightmare event an advancement waits for has code that sends it).

### Partial rows (`wip`)

- `nm013`: Tree Harvest is not ported.
- `nm065`: the librarian's needle trade and crucible melting are not ported.
- `nm077`: the special 5th level merchant trades are not ported.
- `nm084`: parts of Cancer Mode (worldgen and more) are not ported.
- `nm024`, `nm116`: unchanged, see [`nightmare-mob-rows.md`](nightmare-mob-rows.md).

### Bugs found and fixed

1. The Dark Stormy Night config did nothing. It does now. A default Nightmare world has it on, so it now stays dry until day time 140000 unless cheats are on (with the option on it storms).
2. Summoned M.E.A. wither skeletons had no weapon.
3. The M.E.A. Wither's dash hit for 2 with no knockback. It hits for 10.
4. With Real Time on, crops, saplings and the hardmode countdown ran on the wrong clock.
5. M.E.A. mob timers ran at half speed: breaking blocks, the dash delay, the torch search and the keep-distance memory.
6. Eclipsed animals picked a new path at half the intended rate.
7. The `hit_burning_skeleton` achievement could not be earned, because flaming skeleton arrows were not ported. They are now.
8. An existing experience test failed at random when the zombie rolled worn gear (vanilla adds 1 to 3 experience per item). The test now measures the mob bare.
9. More random or order-dependent tests, seen in full runs: a Shadow Zombie swap replacing the zombie under test, a wither skeleton swap replacing the skeleton under test, and the monster cap test waiting 2 ticks for something done every 32. All fixed in the tests.

### Question (my pick is used until the owner answers)

2. Nightmare also raises skeleton arrow damage by world stage (4, 6, 8, 10). It is not ported. Options: A, leave it for after the first playtest (my pick, it is a big jump in difficulty); B, port it now.

### Not tested

- Muted thunder under Dark Stormy Night and the status text for it: client code, only the client start was checked.
- `nm076`: all 109 Nightmare advancements have a trigger, but not each one was unlocked in play.
- `skeletonsBreakTorches` failed once in a filtered run. The likely cause (inferred) is the random wither skeleton swap fixed in item 9.

## Owner answers of 2026-12-25 (hunger, stone, apples, anvils)

**Hunger (7a).** BTW 3.1.1's numbers stay. While Nightmare Mode is on, its own numbers replace them (read, Nightmare Mode 1.1.6):

| Action | BTW 3.1.1 | Nightmare on | Bloodmare / NITE / NoHit |
|---|---|---|---|
| Jump | 0.2 | 0.17 | 0.15 / 0.2 / 0.09 |
| Sprint jump | 1.0 | 0.75 | 0.5 / 0.75 / 0.2 |
| Hit | 0.3 | 0.2 | 0.15 / 0.2 / 0.1 |
| Hand crank | 1.0 | 3.0 | |
| Saw damage | 0.3 | 0.5 (was 0.7 here: fixed) | |
| Fall / generic / fire damage | 0 | 0.1 / 0.2 / 0.02 | |
| Squid on the head | 0 | 0.1 | |

Jumps and the crank are still multiplied by the difficulty's intensive-action number. The squid's head bite now ignores armour, as in BTW (damage type `btcf:head_crab`). Later the owner said yes to matching it: see "Follow-up" below.

**Natural stone (8b).** `automation/NaturalStone`, from BTW CE's patched StoneBlock. New blocks `mid_strata_rough_stone` (deepslate's) and `upper_strata_cracked_stone`. A pickaxe (stone, iron, diamond for the three layers) leaves rough stone; chisels and iron picks then chip it step by step. Silk touch and weaker tools break it as before (the weaker-tool case is inferred). Checked: full run alone and with `REAL_MODS=all`, obtainability check finds no new unreachable item, no tech tree recipe needs a change.

**Golden apple (11b).** No longer cures zombie villagers; only the soul urn.

**Anvil (16b).** All three anvil states drop 7 metal fragments; silk touch keeps the anvil. Owner: anvils keep falling as in vanilla (BTW's cannot stand without a block under it); see "Follow-up".

## Follow-up (owner, 2026-12-25 09:27Z)

**Create stone crank (5a).** Now costs what the BTW crank costs: 1.0 times the mode's intensive-action number, tripled with Nightmare. Charged once per 48 tick turn, not on every repeat of the held button (`CreateCrankGameTests`, run with real Create). The andesite crank keeps Create's own cost.

**Falling anvils.** A landing anvil loses one stage with a 25 % chance per block fallen (1 block 25 %, 2 blocks 50 %, 4 or more certain). Vanilla: nothing for 1 block, then 5 % per block (2 blocks 10 %, 4 blocks 20 %). The number is our pick (`core/AnvilFall`). A fall that breaks an anvil now drops its 7 metal fragments; before this it dropped nothing, a gap in 16b. This also wears the anvils the Bloodwither drops. Modded anvils keep vanilla's roll. Not seen in a game.

Do not run `tools/gen_registry.py` to look at its options: it has no `--help` and rewrites assets that have drifted from it.
