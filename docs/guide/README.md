# Better Than Catfish: player guide for BTW players

Better Than Catfish (mod id `btcf`) is a new, native re-make of Better Than Wolves for **Minecraft 1.20.1 on Forge**. It is not a port of the BTW CE jar and has no compatibility layer: ordinary 1.20.1 Forge mods run next to it. This guide is for people who already know BTW CE 3.1.1 and want to know what is the same, what changed and what is not there yet.

Tags used everywhere: **(ran)** a test or command was run, **(read)** read from a file in this repo, **(inferred)** reasoning, **(unknown)** not checked. **Only parts of it were played in a real client (two owner test builds).** Every "done" below means a headless test passed (JUnit or GameTest), not that it looks or feels right.

| Page | What it covers |
|---|---|
| [01-install.md](01-install.md) | Install on a client or a server, JEI, versions |
| [02-differences.md](02-differences.md) | What differs from BTW CE 3.1.1: ids, strata, metadata, vanilla changes, ported-as and skipped rows |
| [03-config-and-commands.md](03-config-and-commands.md) | Config files and options, difficulty modes, commands |
| [04-nightmare-mode.md](04-nightmare-mode.md) | How to switch Nightmare Mode on and what it does so far |
| [05-known-limits.md](05-known-limits.md) | Known gaps, flaky areas, things nobody has seen in a client |
| [06-credits-and-licences.md](06-credits-and-licences.md) | BTW CE (CC BY 4.0), Nightmare Mode (MIT), M.E.A., our own MIT code |

Status snapshot (ran, `docs/REVIEW.md` and `docs/GAPS.md` on `dev`, 2026-12-19): 317 JUnit tests and 645 GameTests passed at the morning review (REVIEW.md); the Nightmare slice later reported "All 655 required tests passed" (NIGHTMARE.md, ran by that thread). Of 2,447 audited feature rows: 1,495 done, 330 needs-playtest, 187 wip, 0 missing, 371 ported-differently, 64 skip. The last audit table lives in `docs/GAPS.md`; re-run `python3 -I tools/audit_features.py` for fresh numbers.

## The short version for a BTW player

- The tech tree is the BTW CE one: primitive tools, hold-to-craft, campfire, kiln, hibachi, cauldron, mill stone, axle power, soulforge, beacons, infernal enchanter. (read: `docs/REVIEW.md` section 2)
- There is **no `.jar` release**. Nothing was published (owner rule). You build the jar yourself, or use the Windows playtest zip the owner shares. See install page.
- Stone strata are stone, **vanilla deepslate**, then a third BTW-style layer under y -40.
- Ids are `btcf:snake_case`, one id per metadata variant. Old 1.6.4 saves cannot be loaded.
- Nightmare Mode is a switch in the server config, **off by default**. Only its first two slices exist (stages, mob cap, Blood Moon clock, scaled stats, death explosion, creeper rules).
