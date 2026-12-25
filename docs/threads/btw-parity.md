# btw-parity: done rows checked against BTW CE 3.1.1 again

Branch `claude/project-thread-j1tqvc`. Not merged into dev yet (held until dev has gone to main).

## Fixed

| Area | Was wrong | Now |
|---|---|---|
| Hemp seeds | No way to get them at all (progression blocker) | Hoe on grass: 1 in 10 (ran) |
| Tilling | One click to farmland | Grass/dirt/mycelium to loose dirt, then loose dirt to farmland; iron+ hoe leaves it wet next to water (ran) |
| Hunger | Walking, swimming, hitting, being hurt and food poisoning cost nothing; old spending loops | BTW costs (ran) |
| Early rules | Mode rules were defined but never applied: slow hand digging, building mid-jump, animals startling, loose dirt, grass seeds, death drops | Applied; `btw-mining` server config switches the digging off (ran) |
| Sugar cane | Roots block did nothing | Cane needs roots, natural only in swamps and jungles; pumpkins only in plains (ran) |
| Farmland | Missed snow, sky light and nothing-below rules | BTW rules (ran, except snow) |
| Mob drops | Sheep wool blocks, skeleton arrows, witch, spider, pigman, zombie iron odds | BTW drops (ran) |
| Hand crank | Hunger cost ignored the mode multiplier | Applied (compiled only) |

Tall grass no longer gives wheat seeds (BTW).

## Checked and matching (read)
Recipe re-extraction is identical to `data/recipes`. Sampled numbers match: mill stone, turntable, saw, gear box, hopper, dynamite, beacon base and effects.

## Open
1. Natural stone to BTW rough stone is only done for ores. Big yield change, owner decides.
2. Abandoned structures near spawn (looted temples, empty villages, temple vessel XP) are not ported. BTW also gets hemp seeds from them.
3. Mode settings read by nothing: large animal kick strength, skeleton fire, creeper breach, endermen moving players, zombie villagers breaking blocks, follow distances, burning entities lighting fires, campfire trampling, ghast fire angering pigmen, wither skeletons underground, village second crop.
4. Bone meal thrown on farmland does not fertilize.
5. `logs/*.gz` are tracked in git and every GameTest run rewrites them.

## Untested
Nothing was seen in a real client. No test for farmland snow reversion or the hand crank multiplier.

## Test results
1000/1000 GameTests, build and the four `--check` tools pass (ran). Two tests were fixed at the cause: great harvest put farmland over air; bedroll sleep could see a monster from a neighbouring test.
