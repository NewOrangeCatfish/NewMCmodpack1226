# Thread: MITE mobs

Goal (owner, 2027-01-02): add MITE's zombies and other mobs, in every world, without MITE's hunger and experience rules.

## Result

- 18 mobs, new code, looks repainted from vanilla at run time. Table, switches and what was left out: [`../MITE.md`](../MITE.md).
- Owner decisions: acid only wears down gear (never blocks, never destroys an item); a Wight's touch weakens and takes no experience (`mite.wight-drains-levels` is off).
- MITE states no licence, so nothing of it is copied and its jar was not decompiled.
- Nightmare Mode's MITE mode is its NITE challenge (already ported); it has no MITE mobs.

## Checked

- `./gradlew build` with unit tests and jar link check, all 1341 GameTests (22 of them new), the four `--check` tools, `boot_check.py`. (ran)
- Every mob looked at in the dev client: `tools/client_shots/scenes/63-mite-mobs.txt`. (ran)

## Not checked

- No person has fought them. Health, damage and spawn weights are guesses. (inferred)
- How crowded nights feel with them next to Nightmare Mode. (unknown)
- Looks in the production client and beside other mods. (unknown)
- Sounds: they use vanilla mob sounds and were not listened to. (unknown)
