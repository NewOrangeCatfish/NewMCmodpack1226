# Known limits

Tags: (ran) (read) (inferred) (unknown). Sources: `docs/REVIEW.md`, `docs/GAPS.md`, `docs/STATE.md`, thread reports in `docs/threads/`.

## Read this first

1. **Only parts have been seen in a real client.** The owner played two test builds (2026-12-19 and 2026-12-20); everything newer is checked only by JUnit and headless GameTests on a flat test world (counts in `docs/STATE.md`), plus a few server-boot checks that stop at the EULA (we never accept it). Looks, sounds, feel, GUI layout, particles, and the create-world difficulty button are all unverified. (read: REVIEW, ran for the test counts)
2. **`done` means a headless test passed.** 330 feature rows are `needs-playtest`. (ran: audit count)
3. **No release exists.** No jar is published anywhere. No Modrinth or CurseForge page. The repo is public (owner did it) but there is no release. (read)
4. **No saves from BTW CE.** New worlds only.
5. **Forge 1.20.1 only.** Fabric comes later. (read: decisions)

## Gaps by area (`docs/GAPS.md`: 0 missing, 187 wip, 371 ported-differently, 64 skip)

The `wip` rows come from a heuristic in `tools/audit_features.py`: a row is wip when a class has BTW behaviour the audit could not match to code. Some may already work. The honest list of what is open:

- **World:** BTW tree growers (vanilla trees instead, 12 rows), structure loot and block swaps (hampers in chests, soulforge in the fortress, baskets in witch huts), BTW sugar cane roots, desert wells. The deep strata line and ores have never been seen in a generated world. (read: `docs/threads/port-worldgen.md`)
- **Items with BTW behaviour flagged as not fully ported:** chisels (diamond, stone, wood), stone and white stone items, wool and knit wool, straw and wheat, soap, ancient prophecy, breeding harness, creeper oyster, mysterious gland, knitting needles. Some of these, such as knitting and the chisel stump rules, have working code and tests; the audit flag is conservative. (read: GAPS; read: `docs/threads/port-cooking.md`)
- **Blocks:** 36 "metadata subtypes not expanded" and 20 "drop rule not ported" rows in the block table. (read: GAPS)
- **Placeholder machine blocks:** 2 cooking rows still use a plain placeholder block. (read: GAPS)
- **Mobs:** 18 rows are owned by the mob threads; AI numbers for unpatched mobs and some trade world-effects were not read. (read: `docs/STATE.md` PR 6 note)
- **Client:** loom and cooking screens of other threads, per-item particles with stand-in sprites (vanilla textures by name), candle flame height is a guess. Fat player model and fat armor model are written but their mixins were never run in a client. The arcane vessel's XP fill has no dragon-XP colour variant. (read: `docs/threads/port-m7-client.md`, `port-last-five.md`)
- **Config:** 8 of the 14 BTW options do nothing yet (see [03](03-config-and-commands.md)).
- **Candles and torches:** a candle on a soulforge (bounds and wire models), candles lit by burning neighbours or put out by rain, and fire spreading onto unlit torches are not ported. (read: `docs/threads/port-extras.md`, `tools/audit_features.py` PORTED_AS notes)
- **Vanilla water, milk and empty buckets are not taken over:** sneak + right click places them as blocks; a plain click scoops and pours like vanilla. (read: `docs/REVIEW.md`)
- **Snow:** the snow rework is always on regardless of config.

## JEI

JEI is compile-only: it is not on the dev runtime classpath because JEI 15.75 needs the extra mod `mezz_config`. The playtest zip installs both so you can see the categories. The plugin has never been opened in a client. (read: Decision 4; unknown for the client)

## Flaky tests (they pass on a rerun)

`skeletonWalksToASpiderAndMountsIt`, `blockDispenserTakesBackBlocksButLeavesLooseItemsWhenPowerDrops`, `lensBeamLightsDetectorAtADistance`, `puddleDriesUpInTwoSteps`, `bricksBreakWithoutFloorAndDrop`, and three power timing tests named in `docs/threads/port-cooking.md`. (read: `docs/REVIEW.md` section 6) A GameTest run deletes `run/world` first.

## Build and CI

- GitHub Actions stopped starting jobs overnight because of an Actions limit on the private repo (the repo is public now, so this may be fixed (unknown)). Merges into `dev` were gated on a local build plus tests. (read: REVIEW, memory)
- Build needs JDK 17 plus a JDK 8 and a JDK 25 (ForgeGradle 7). `api.foojay.io` is blocked in the cloud workspace. (read: README, CLAUDE.md)
- `main` is not updated: all work is on `dev`. (read: REVIEW) This guide is on `dev` too.

## Licences you must check before you publish a pack

- **M.E.A. credit is required.** Its `fabric.mod.json` declares MIT, there is no LICENSE file yet. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask. (read: `CREDITS.md`)
- Our MIT choice for our own code was picked by the coordinator after the owner said "every permission"; the owner reviews. Forge's licence has not been checked for a release. (read: REVIEW decision list)
- 129 reused texture files carry MIT notices from other mods; the full list is `docs/assets-register.tsv`. Some BTW CE textures may be edits of Mojang textures; not checked. (read: CREDITS.md)
