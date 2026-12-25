# Flaky tests and CI (2026-12-25)

## Causes found
- **A new random world every run** (ran). The GameTest server made a normal world with a random seed, so hills, water, ores and bedrock differed in and around the arenas on every run. Seen: liquid beside the Hell ghast spot, bedrock under the Gloom Lamp spawn check, gravel or sand among the Blood Wither anvils, sky checks hitting terrain. `tools/run_gametests.sh` now writes a flat world with a fixed seed. Five tests that relied on being underground build their own roof.
- **Zombie lunge** (ran). The test took its start height while the zombie was still falling, so a lunge could never pass it.
- **Wheat "night resets the flag"** (ran). A wheat that got fully grown in one day no longer ticks, and whether it got that far is chance. The reset is now checked on a half grown crop.
- **CI red on 2026-12-25** (read). api.adoptium.net was offline after a security incident.

## CI now
- JDK 8, 17, 25 from the Ubuntu archive. No Temurin.
- Runs on PRs and on pushes to `claude/**`, `dev`, `main`. Runs the four `--check` tools from CLAUDE.md.
- The playtest installer's Java fallback is one pinned Azul Zulu JRE 17 with a SHA-256 check. PowerShell parse check only; not run on Windows (unknown).

## GameTest rules to keep (for STATE.md)
- The `empty` template is only 3x3x3. Mobs or blocks further than about 4 blocks out are in a neighbour test's space. Use `arena` for distances.
- `POS` at y=1 is one block above the ground: wait for `onGround()` before measuring a jump.
- Sky light updates a few ticks after a block changes: use `succeedWhen`, not an assert in the same tick.
- Lightning rods stay registered after a test: remove them at the end.
- One test can be run alone: `BTCF_GAMETEST_FILTER=<regex on method or batch name> tools/run_gametests.sh`.

## Not proven
- The turntable "and drops its piece" failure did not come back in the flat world. That it came from loose stone pieces in the old random terrain is inferred. Its message now lists the items nearby if it returns.
