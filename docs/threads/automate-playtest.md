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
