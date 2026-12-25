# Flaky tests and CI (2026-12-25)

## Causes found
- **A new random world every run** (ran). The GameTest server made a normal world with a random seed, so hills, water, ores and bedrock differed in and around the arenas on every run. Seen: liquid beside the Hell ghast spot, bedrock under the Gloom Lamp spawn check, gravel or sand among the Blood Wither anvils, sky checks hitting terrain. `tools/run_gametests.sh` now writes a flat world with a fixed seed. Five tests that relied on being underground build their own roof.
- **Tests ran before their area was loaded** (ran). A test starts one tick after its structure is placed; chunks at the far side of it could still not be ticking entities, so entity searches there found nothing (dropped kiln urn, turntable piece, thrown eye). `GameTestSupport` now keeps each test's chunks plus one around loaded and waits for them before the test runs. It costs no game ticks and the run got much shorter (about 90 s here, was 3.5 min).
- **Two tests left "a Wither has existed" set** (ran), which moved the hardcore spawn point for later tests.
- **Zombie lunge** (ran). The test took its start height while the zombie was still falling, so a lunge could never pass it.
- **Wheat "night resets the flag"** (ran). A wheat that got fully grown in one day no longer ticks, and whether it got that far is chance. The reset is now checked on a half grown crop.
- **CI red on 2026-12-25** (read). api.adoptium.net was offline after a security incident.

## CI now
- JDK 8, 17, 25 from the Ubuntu archive. No Temurin.
- Runs on PRs and on pushes to `claude/**`, `dev`, `main`. Runs the four `--check` tools from CLAUDE.md.
- Also starts the built jar in a production Forge client on a virtual display and fails unless the title screen comes up (`tools/client_shots/boot_check.py`). GameTests never run client code, and two client startup crashes got past them. Passed here in under a minute (ran). Not covered: joining a world, and loading with the big mods.
- The playtest installer's Java fallback is one pinned Azul Zulu JRE 17 with a SHA-256 check. PowerShell parse check only; not run on Windows (unknown).

## GameTest rules to keep (for STATE.md)
- The `empty` template is only 3x3x3. Mobs or blocks further than about 4 blocks out are in a neighbour test's space. Use `arena` for distances.
- `POS` at y=1 is one block above the ground: wait for `onGround()` before measuring a jump.
- Sky light updates a few ticks after a block changes: use `succeedWhen`, not an assert in the same tick.
- Lightning rods stay registered after a test: remove them at the end.
- One test can be run alone: `BTCF_GAMETEST_FILTER=<regex on method or batch name> tools/run_gametests.sh`.
- A test that adds a real Wither restores the flag with `WitherFlag`.

## Not proven
- The turntable and thrown eye failures did not come back. That the unloaded area caused them is inferred: it is what was shown for the kiln's kind of search.
