# Config, difficulty modes and commands

Tags: (ran) (read) (inferred) (unknown). Source: `config/BtcfConfig.java`, `command/BtcfCommands.java`, `docs/threads/M1-core.md`.

## Config files

Forge creates these on first start. File names are Forge's defaults for mod id `btcf` (inferred from Forge's naming; not looked at in a real run).

| File | Section | Read by |
|---|---|---|
| `config/btcf-common.toml` | `[general]` | both sides |
| `config/btcf-client.toml` | `[client]` | client only |
| `<world>/serverconfig/btcf-server.toml` | `[server]` and `[nightmare]` | the world's server (single player too) |

The server file is per world. To give new worlds the same settings, copy it into `defaultconfigs/` (standard Forge behaviour, not tested here (unknown)).

The 14 BTW CE options are kept with BTW's names. **Important (read, ran `grep` over the source):** only 6 of the 14 are read by any code today. The other 8 are written to the file but changing them does nothing yet.

| Option | Default | Does something? |
|---|---|---|
| `general.hardcore-buoy` | true | **No.** Nothing reads it |
| `general.disable-end-text` | true | **No** |
| `general.disable-gear-box-power-drain` | false | **No** |
| `general.increase-ghast-spawns` | false | **No** |
| `general.increase-large-biome-HCS` | true | Yes: hardcore spawn radius times 4 on large-biome worlds |
| `general.enable-snow-rework` | false | **No.** The snow rework (piling, melting by layer) is always on through a mixin (read: `SnowLayerBlockMixin`) |
| `client.use-hardcore-hearts-in-survival` | true | **No** |
| `client.nausea-strength` | 3 (range 0 to 10 is a guess) | **No** |
| `server.enable-hardcore-player-names` | 2 (0 to 2 is a guess) | **No** |
| `server.initial-spawn-is-hardcore` | false | Yes |
| `server.always-spawn-together` | false | Yes |
| `server.max-players-per-hardcore-spawn-location` | 4 | Yes |
| `server.enable-local-chat` | false | Yes: `/g` and `/global` are gated by it; local range applies |
| `server.local-chat-range` | 128 | Yes (blocks) |
| `server.hardmode-warning-days` | 3 (0 to 30) | Yes: days between lighting the first Nether portal and the start of the hardmode; 0 = at once. Chat warning when lit and at 2 and 1 days left, a red HUD line counts the days |
| `server.give-starter-guide` | true | Yes: each player gets the starter guide book once, into the guide slot |
| `nightmare.enabled` | false | Yes, see [04-nightmare-mode.md](04-nightmare-mode.md) |
| `nightmare.bloodmare` | false | Yes (needs `nightmare.enabled`) |
| `nightmare.death-explosion` | true | Yes: with Nightmare Mode on, a dying player is always struck by lightning; this option decides whether the spot also explodes (power 3, fire) one tick later and destroys the dropped items. Set false to keep your drops |

Wired later? Re-run `grep -rn "BtcfConfig\.<name>()" src/main/java` to check an option. This table is a snapshot of `dev` after the Nightmare slice 2 merge. (ran)

## Difficulty modes

BTW CE has four modes you pick when you create the world. Same here: on the create-world screen there is a **Difficulty** button at the bottom left that cycles **Standard, Relaxed, Hostile, Classic**, with BTW's description as a tooltip. (read: `docs/REVIEW.md`; the button was only built and unit tested, never seen. (unknown))

| Mode | BTW's own text (lang file) |
|---|---|
| Standard | The standard experience. Recommended for a moderate challenge. New worlds start here. |
| Relaxed | A more relaxed experience, lower pressure survival. |
| Hostile | A much more difficult experience, the greatest challenge. |
| Classic | The old-school BTW experience. Returns BTW to its tech roots. Little survival challenge. Classic skips the hardcore spawn. |

A fifth mode `hostile_locked` exists in the data (BTW's restricted hostile); `/difficulty` will not switch into or out of it. (read) The mode is stored in the overworld data (`btcf_difficulty`). Each mode has the 57 BTW difficulty parameters from BTW CE's tables. (read: `data/player-systems.json`)

## Commands

| Command | What | Who |
|---|---|---|
| `/difficulty` | Shows the current mode | op level 2 |
| `/difficulty <mode>` | Sets the mode. Partial names work (`relaxed` or `btw:relaxed`). Vanilla names `peaceful`, `easy`, `normal`, `hard` still set the vanilla world difficulty (our choice, so other mods keep working) | op level 2 |
| `/difficulty lock` | Locks the difficulty (the world's lock flag, same as the lock button) | op level 2 |
| `/loc` | Prints your block position | anyone |
| `/g <msg>` or `/global <msg>` | Global chat; only exists while `server.enable-local-chat` is true | anyone |
| `/tick rate <multiplier>` | Master of Time: sets the world speed (1 is normal, 10 ten times faster, 0.25 four times slower; 0.01 to 250) | op level 2, or the owner of a single player world |
| `/tick reset`, `/tick freeze`, `/tick unfreeze`, `/tick step [ticks]`, `/tick query` | Back to normal speed; freeze the world (players, chunks and the network keep running); thaw; run some ticks of a frozen world; show the speed | same |
| `/tick speedtest`, `/tick maxspeedtest` | Measure the speed the game really runs at (10 s) or the fastest this machine can run (25 s) | same |
| `/tickkeys`, `/tickkeys up <x>`, `/tickkeys down <x>`, `/tickkeys affected <true/false>` | Client command: show or set the world speed of the speed up key (G, above 1x) and slow down key (V, below 1x), and whether your own game follows the world speed | anyone |

Master of Time keys (rebind under Controls): R normal speed, G speed up, V slow down, H freeze or thaw (the add-on used F, which is the off-hand swap here), N run one tick of a frozen world. The speed is not saved: a world always starts at normal speed.

Tested with GameTests: show, set, partial match, locked, vanilla names, `/loc`, `/g` gating, local chat range. (ran, `M1GameTests`) Not ported: `/panorama`. (read: M1 report)

## Things you will notice from the core rules

(read: `docs/threads/M1-core.md`; effects on the client unverified)

- Four status ladders (gloom, hunger, health, fat; 17 levels) change movement speed, attack damage, mining speed, sprint and jump, with nausea when starving and blindness when dying. Levels are sent to the client in one packet.
- Hunger bar is 0 to 60 (3 per shank). Saturation ("fat") only comes from food that does not fit the bar. Food poisoning blocks eating, milk and cake.
- Hardcore spawn: after death you respawn far away ("Respawn Randomly"), or "Respawn Nearby" within 10800 ticks of your last spawn assignment. Mystery meat drops from a dying player.
- Vanilla armor has weight and hunger cost; plate armor sinks you in water above weight 10. (read: REVIEW)

## The guide book and guide slot

Each player gets "The Catfish Guide" once, at the first login. It is not in a normal slot: the inventory screen has a **guide slot** left of the panel (next to the armor slots). It takes any book of the item tag `btcf:guide_books` (our book and Tinkers' Construct's books, when installed), is not dropped on death, and **G** (Controls: "Open the guide book", rebindable) opens the book from anywhere, also with the inventory open. A lost book is crafted from a book and a stick. (ran: GameTests `GuideGameTests`; the screen and the slot look were not seen in a real client)
