# Body fat, the fat levels and the hunger bar

Read: BTW CE 3.1.1 `BTWPlayerStatuses`, `PlayerEntity` and `InGameHud` patches, `PlayerModel`, `PlayerArmorModel`.

## Fat levels
| Level | Fat (saturation) | Walk, swim, climb, air, mine, attack, bow | Also |
| --- | --- | --- | --- |
| Plump | over 12 | 100% | no sprint |
| Chubby | over 14 | 75% | no sprint |
| Fat | over 16 | 50% | no sprint |
| Obese | over 18 | 25% | no sprint, jump, swim up or climbing; hurt sound on each step |

The thresholds are BTW's for gap 1; other difficulty modes move them. Names, thresholds, multipliers, torso and armor scale already matched.
Added now (they apply to every status with the same flags, so also to hunger, health and gloom): swimming, ladder and air speed
(`StatusClimbMixin`, `PlayerStatusMixin`, `PlayerRules` client tick), no swim up (`client/StatusInput`), no climbing, hurt footsteps.

## Hunger bar
Drawn by `client/HungerBarHud` in place of the vanilla one (`ForgeGuiFoodMixin`, so Forge's overlay events still fire): food in 60 steps,
fat as a white outline (2 points a drumstick in 8 steps), no outline under food poisoning, jitter while there is a hunger status. Only the
game's own icon sheet is used. `StatusSync` carries food (0 to 60) and fat steps (network protocol 6).

## Checks
- (ran) build with unit tests, GameTests, the four `--check` tools, `boot_check.py`.
- (ran) real dev client, each level: walk, jump-walk, ladder and swim distances measured, swim up, pictures of bar, body and armor.
- Fixed a random failure in `snowMeltsOneLayerAtATimeInLight` (a random tick could melt a layer before the test did).
- (unknown) the footstep sound by ear; other HUD mods that redraw the food bar.

## Not done
BTW also twitches the bar just after you spend effort; ours does not.
