# Thread E7: player systems data

Branch `claude/project-thread-47jsmn`. Source: BTW CE 3.1.1 (CC BY 4.0), read as decompiled source plus the two vanilla patch files. No game run, no EULA step. Vanilla names are Legacy Fabric Yarn 1.6.4.

## What changed

- `data/player-systems.json` (81 KB): the player-state rules of BTW as numbers and names. Sections: `status_ladders` (17 effects in 4 ladders with every flag resolved), `hunger` (food scale, exhaustion, fat burning, regeneration, starvation, eating), `gloom` (server rules and client constants), `difficulty` (57 parameters with defaults, 5 modes with effective values and the concrete ladder bands per mode), `commands` (5), `beacons` (13 effects, 14 block rows, pyramid rule, special behaviours), `respawn_beacon`, `hardcore_spawn`, `death_drops` (partial), `config_options` (14), `lang` (58 strings), `other` (effect combination, armor weight, sleep), `unknowns`, `coverage_of_patched_player_classes`, `checks`. (ran)
- `tools/extract_player_systems.py` and `.sh`: regenerate the file. Run `bash tools/extract_player_systems.sh` after `tools/decompile_btw.sh`. It also downloads the Yarn mapping and decompiles the `api` package if they are missing. (ran)
- `tools/extract_player_dump.py`: reads patched vanilla methods as readable bytecode with Yarn names (local reading only, output stays in `work/`). (ran)
- `tools/check_player_systems.py`: re-checks the JSON on its own, no `work/` needed. Last result: `CHECK OK: 158 checks passed`. (ran)

## How numbers are bound (ran)

Every number comes from a regex over decompiled BTW source, or from a regex over the bytecode token stream of one named patched method (51 such values, listed in `checks.bytecode_bound_values` with class, method and side). A pattern that does not match makes the script fail and write nothing. A negative test with a wrong pattern failed as intended.

## Findings the port needs

1. **Ladders are formula driven, not fixed.** Level L of hunger is active when `food <= start - gap*6*(L-1)` and `food > start - gap*6*L` with `start = 24 - offset*6`. Health uses 10 and 2, fat uses 12 + offset*6 and gap*2 on saturation. The difficulty parameters StatusEffectOffset and StatusEffectGap move the bands. Standard (0, 1): hunger bands 18-24 peckish, 12-18 hungry, 6-12 famished, 0-6 emaciated, food 0 starving; health 8-10 hurt down to 0-2 dying; fat bands 12-14 plump to 18-20 obese. Relaxed (0, 2) widens them: the worst reachable levels are famished (food 0), wounded and chubby, so emaciated, starving, crippled, dying and fat never trigger. Classic (2, 10) leaves only peckish (food 12 or less) and hurt (health 6 or less), and fat never shows. All computed per mode in `difficulty.modes[*].status_ladder_bounds`. (ran)
2. **Food is on a 0-60 scale (3 per vanilla shank).** 1.33 exhaustion costs one point; 0.5 exhaustion burns 0.125 saturation instead when saturation is above `2 * ((food + 5) / 6)`. Exhaustion caps at 40, time adds 0.5 every 600 ticks. Regeneration needs food above 24, heals 1 half heart per `400 * HealthRegenDelayMultiplier` ticks. Starvation: 1 damage every 80 ticks at food 0 and saturation at most 0.01. (ran)
3. **Effect combination**: per stat (movement, mining speed, attack damage) take the smallest multiplier among non-multiplicative effects, times the product of multiplicative ones (gloom, 0.5). Sprinting is blocked by every ladder level; jumping by hunger 3 to 5, health 4 to 5, fat 4. Starving adds nausea, dying adds blindness. (ran)
4. **Gloom**: dark test is brightness under 0.001 with daylight counted; level 1 on the first dark tick, +1 per 1200 ticks to level 3; level 3 gives nausea every 80 ticks and a bite chance of `0.01 + 0.04 * min(counter/1200, 1)` per tick for 1 damage that ignores armor. Off in non-Overworld dimensions unless ShouldNetherHaveGloom. Resets at once in light. (ran)
5. **Difficulty modes** (5): standard (all defaults), relaxed, hostile, classic (extends relaxed), hostile_locked (extends hostile, IsRestricted blocks `/difficulty` changes). `btw:hostile_locked` has no lang name (the lang file has `hostile_restricted`); recorded in `checks`. (ran)
6. **Commands**: `/difficulty` (level 2), `/setworldspawn` (2), `/global` and `/g` (0, only with config `server.enable-local-chat`), `/loc` (0), `/panorama` (client only). (ran)
7. **Beacons**: pyramid levels 1 to 4 re-checked every 80 ticks; ambient ranges 20/40/80/160 per level; effect duration 180, 80-tick cooldown. 14 block rows map to 13 effects (haste, fortune x2 blocks, looting, true sight, night vision, hellfire, magnetic pole, spawn anchor, decorative, nausea, ender antenna, companion, jungle spider repellent). Spawn-anchor beacons also drive respawn: range 160 / 2000 / unlimited same dimension / any dimension for levels 1 to 4. (ran)
8. **Hardcore spawn**: ring of 1000 to 2000 blocks around world spawn, scaled 1.5 / 2.0 / 2.5 after Nether / Wither / End (if the parameter allows), 10800-tick soft-respawn window, groups of up to 4 players within 100 blocks, 8 blacklisted biomes. (ran)

## Not done or partial

- Death drops (mystery meat count, exact head-drop branch) read in part only; marked `confidence: partial`. (read)
- Per damage-source exhaustion, per-item armor weight and food values: belong to E4 data. (unknown)
- Brightness table behind the gloom test, monster refusal when sleeping, difficulty chooser at world creation: not read. (unknown)
- Nothing was run in a game; every value is from static reading. The 1.20.1 route for each rule is in `docs/vanilla-changes/hunger.md` on the E8 branch. (inferred)

## Next

M1 (core rules) can start from this file: a player capability for food/saturation/exhaustion on the 0-60 scale, the ladder evaluator driven by the difficulty parameters, the gloom ticker, the `/difficulty` command and the difficulty world data. Needs the extraction for items (food values, armor weight) from E4.
