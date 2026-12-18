# IDEAS: what other BTW ports do (study only)

Written 2026-12-18 for package I1. Words only. No code, assets or text are copied. Source for every line is the public listing page named in the table (read, 2026-12-18); no source repository of any port was opened, as the repo rules forbid reading other repos. Licence status follows `docs/DECISIONS.md` and `docs/LICENSES.md`. For the owner to review; nothing here is decided.

## The ports and their licence status

| Port | Target | Approach (from its page) | Licence shown on its page | What that means for us |
| --- | --- | --- | --- | --- |
| BTW CE 3.1.1 | 1.6.4-based | The specification (decision 2) | CC BY 4.0 | May read and adapt small pure-logic pieces with credit. |
| BTWR: Core ([Modrinth](https://modrinth.com/mod/btwr-core)) | Fabric 1.20.1, 1.20.6, 1.21, 1.21.1 | A native Fabric mod that ports BTW functions one by one; config in `config/btwr/btwr_common.toml` | CC BY 4.0 | Ideas free; adapting code possible with credit. We are not planning to copy code. |
| Better Than Ocelots ([CurseForge](https://www.curseforge.com/minecraft/modpacks/better-than-ocelots)) | Fabric 1.21.1 modpack | A modpack built on the BTW Remastered pack, with machines in a Create style, a rule of "making simple things hard again", and later content in BTW's spirit | All Rights Reserved on CurseForge | Ideas only. Nothing may be copied. Do not ask to reuse; we need nothing from it. |
| Better Than Wolves [MODERN PORT] ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/better-than-wolves-modern-port)) | Forge 1.20.1 | A "compatibility bridge": original game code runs mostly as is and a layer translates modern APIs | The page now lists "Creative Commons 4.0" (variant not stated); `DECISIONS.md` recorded "no licence named" from another listing, so check the variant before any reuse (unknown) | Ideas only. It is the bridge the owner does not want. Their listed problems are our warnings. |

BTWR modpack page on Modrinth ("Better Than Wolves Rebirth") returned "not found" (read), so it is not covered.

## Ideas worth studying

Each idea has the source and our suggested use. All are suggestions for the owner to accept or reject.

1. **Data-driven mob spawn rules** (BTWR Core). Spawn conditions as data files instead of code. Fits our data-first plan and helps other mods. Use: put every spawn rule from E5 into data JSON, read by one spawn event hook.
2. **One config file for gameplay switches** (BTWR Core: a single `btwr_common.toml`, with options such as baby zombies off, hidden name tags, higher lightning odds in storms, optional diamond-plate armor recipes). Use: one Forge `ModConfigSpec` for the difficulty parameters BTW CE already has (see `docs/vanilla-changes/hunger.md`, `DifficultyParam`), so server owners can tune.
3. **Optional recipes that follow a pack's taste** (BTWR Core: optional diamond-plate armor recipes). Use: recipes as data with a `conditions` block so a pack can drop BTW recipes that clash with another mod.
4. **Head drops, restricted knockback, creeper explosions from the eyes** (BTWR Core). These are small combat rules BTW CE also has (head drops in `LivingEntity`, see `mobs.md`). Use: confirm numbers from E5, implement as events.
5. **Blight spreading from wither skeletons** (BTWR Core). BTW CE has the same via wither skulls (`WitherSkullEntity` in `mobs.md`). Use: port as a block-tick feature.
6. **Machine-first recipes** (Better Than Ocelots: sieves, mills, crucibles, saws, turntables replace vanilla recipes; planks, bread and bonemeal need infrastructure). This is BTW's core idea. Use: keep it, with recipes in data so another mod's items can be added to a machine by a data pack or tag.
7. **JEI recipe categories for machines** (Modern Port: optional JEI integration). Use: ship JEI and EMI category support for the 14 recipe systems from the start, as an optional dependency; EMI classes inside the BTW CE jar show the same need.
8. **Hunger, gloom, fat, health penalty system** (Modern Port lists it as a headline). It is a headline feature, so budget it as its own milestone (see `hunger.md`).
9. **Roadmap of content after the base version, "designed in a BTW-faithful way"** (Better Than Ocelots). Use: keep a separate list of non-BTW additions, so the base port stays a clean match to BTW CE.

## Warnings taken from the other ports

- The Modern Port's own page lists problems of the bridge: missing polish and animations, unfinished tile-entity renderers, placeholder models for late-game entities, multiplayer sync timing problems, no guarantee with modded dimensions, conflicts with food and hunger mods, combat overhauls and durability or mending mods, and "use in a fresh world". These are what a bridge costs, and also what our native approach must handle on purpose: food and hunger, combat and durability mods collide with BTW's design, so our config needs a "BTW rules on or off" switch per system. (read for the list; the switch is our suggestion)
- Better Than Ocelots says an AI-generated mod handles compatibility between bundled mods. For us: avoid a glue mod; keep one mod with clear extension points.
- Fresh-world requirement: BTW changes world generation and food scale, so plan save-compatibility rules early (see the old-save conversion for food in `hunger.md`).

## What was not studied

- Source code of any port (not read, by rule).
- Better Than Ocelots' licence for individual bundled mods (unknown).
- The BTWR modpack, whose page is not available.
- Whether BTWR Core changes vanilla behaviour by mixins or by events (page does not say; (unknown)).
