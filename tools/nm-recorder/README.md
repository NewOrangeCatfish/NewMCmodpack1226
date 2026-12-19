# nm-recorder: logs Nightmare Mode numbers while you play

A small BTW CE 3.1.1 add-on (Legacy Fabric, Minecraft 1.6.4, same loader as Nightmare Mode v1.1.6).
It only watches and writes a log. It changes nothing in the game. MIT, own code.

## Install (2 steps)

1. Copy `nm-recorder-0.1.0.jar` into the `mods` folder of the instance where BTW CE and Nightmare Mode already run, next to the Nightmare Mode jar.
2. Start the game and make or open a world. Create it with cheats ON (the `/nmrec` commands need operator level 2).

Single player is enough. On a dedicated server the add-on must be on the server and on every client (BTW checks add-on versions on join).

## Where the log is

`<game folder>/nm-recorder/<start time>/` (the game folder is the one that holds `mods`, `saves`, `logs`). The game log prints `[nm-recorder] logging to ...` on start.

| File | What |
|---|---|
| `events.jsonl` | One JSON object per line. Field `kind`: `mob`, `state`, `damage`, `boss_entity`, `regen`, `regen_summary`, `achievement`, `summon`, `note`, `catalog`, `error` |
| `mobs.csv` | One row per mob snapshot, for a spreadsheet |
| `entities.json` | Every registered entity name and class. Look here for the exact name of the Twins or any boss |

Send me `events.jsonl` (zip it if big). That is all I need.

## What it logs

- **Every mob** (first seen, 1 second after it exists so Nightmare Mode has set its stats, and again whenever its numbers change): type, class, position, health, max health, attack damage, speed, armor, follow range, knockback resistance, every attribute with base value and modifiers, potion effects, 5 equipment slots, attack target, day, world state (0 to 3), Blood Moon flag, Eclipse flag.
- **World state** (`kind: state`): on every change and once a minute: day count (Nightmare Mode's count), time, world state, Blood Moon, Eclipse, every Nightmare Mode event flag (slime rain, Hell, ...), every public static Nightmare Mode flag, difficulty, rain. If Day of Reckoning exists in your build and is a flag, it shows up here by name.
- **Bosses** (anything with "wither", "dragon", "twin" or "boss" in its name, or 100+ max health): a snapshot every 5 seconds, plus every damage they deal or take, plus every projectile or minion that appears within 48 blocks of them (`boss_entity`, with its owner when it can be found).
- **Damage** (`kind: damage`): victim, attacker, projectile, damage type, raw amount, health before and after (so the real damage after armor), attacker's attack damage. Logged for: every hit on a player, every hit on or by a boss. `/nmrec damage all` logs everything.
- **Achievements** (`kind: achievement`): player, achievement, the event class and data that triggered it, day.
- **Mob health regen** (`kind: regen`): every `heal()` on a non-player, with `side` = `server` or `client` (which world copy ran it), amount, health, and the code that called it (so Nightmare Mode's regen code shows by name). `regen_summary` totals them per side and mob type once a minute. This answers "is the regen client only".
- Heartbeats show `hooks`: how many times each hook ran. If a number is missing or 0 after you played, tell me, that hook did not attach.

## Commands (cheats on)

```
/nmrec status
/nmrec list twin
/nmrec summon <EntityName> [count]
/nmrec snap [radius]
/nmrec note <text>
/nmrec damage all
```

- `list <filter>` prints registered entity names that contain the filter. Use it to find the exact name of the Twins (`/nmrec list twin`, then `/nmrec list wither`). The same list is in `entities.json`.
- `summon` spawns the entity 5 blocks from you. Spawn eggs also work for mobs that have one.
- `snap` writes a snapshot of every mob within the radius now.
- `note` puts a marker in the log (for example `eclipse started`, `twins phase 2`). Use it, it makes the log much easier to read.

## Recipes for the 5 questions

Nightmare Mode's own commands (from the v1.1.6 source): `/state 0|1|2|3` sets the world stage, `/day <n>` sets the day, `/night`, `/event bloodmoon|eclipse true|false`. Check they exist in your build with `/help`.

1. **Eclipse modifiers.** `/state 3`. Then `/nmrec summon Zombie 5`, `Skeleton`, `Spider`, `Creeper`, `Blaze` (eclipse off), then `/event eclipse true` and summon the same again, then `/nmrec snap 40`. The log lines differ only in the `eclipse` flag, so the difference is the eclipse modifier. Also let one real eclipse run (even day, daytime, stage 3) and watch mobs spawn naturally.
2. **Day of Reckoning.** Play or `/day` into it, and `/nmrec note` when it starts. Look at the `state` lines around it (`changed` shows which flag flipped) and at which mobs spawn.
3. **Twins and Bloodwither.** `/nmrec list twin`, `/nmrec summon <name>` (Bloodwither is `NmBloodWither`). Fight them. The `mob` lines with `boss_sample` give health and attack numbers, `damage` lines give every hit with the real amount, `boss_entity` lines give the projectiles. Do it at world state 2 and 3, they may differ.
4. **Achievement list.** Earn them. Each unlock logs what triggered it. For the full list with no playing, say so, it is a different job (read the registry).
5. **Mob regen.** Hit a zombie once, walk away, wait 3 minutes. The `regen` lines say `server` or `client` and the caller. Do it in single player (both worlds exist there) and note whether the zombie actually healed.

## Build it yourself (optional)

Needs JDK 17, `python3`, `curl`, and a clone of the Nightmare Mode repo (only for its MIT-licensed mapping jar):

```
git clone --depth 1 https://github.com/elmi2305/nightmare-mode-ce-3.x work/nm-src
cd tools/nm-recorder && ./build.sh
```

The jar lands in `tools/nm-recorder/build/libs/`. `build.sh` downloads the Minecraft 1.6.4 jars (hash checked) into your Gradle cache only; nothing from Minecraft or BTW is committed. It does not accept the Minecraft EULA.

## Known limits

- Built and checked against BTW CE 3.1.1 and Nightmare Mode 1.1.6 class names. Reading Nightmare Mode is by reflection, so a different NM build still loads; missing names just give empty fields.
- The jar compiled and its mixin targets resolved, but it has **not been run in a game** here (running Minecraft needs the EULA, which I do not accept). First run is the test. If `events.jsonl` has only a `start` line, or `hooks` is empty, send me the game log.
- Mixin hooks are all optional (`required: false`): if one does not attach, the game still starts and the rest keeps logging.
