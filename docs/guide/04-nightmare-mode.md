# Nightmare Mode

Tags: (ran) (read) (inferred) (unknown). The full rule list is in `docs/features/nightmare.tsv` and `docs/NIGHTMARE.md`.

Nightmare Mode is a BTW CE add-on by elmi2305 (MIT). We read its source with the owner's approval and wrote new code for 1.20.1; no code is copied. M.E.A. (Mobs Enhancement Addon by Pot_Tx) declares MIT in its `fabric.mod.json` and has no LICENSE file. We read its source after the owner's OK and wrote new code; no M.E.A. code or assets are copied. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask. (read: `docs/NIGHTMARE.md`, `CREDITS.md`)

## How to switch it on

It is off by default, so a normal BTW world is unchanged.

1. Find (or create) the world's server config: `<world>/serverconfig/btcf-server.toml`. Stop the game or server first.
2. Set:

```
[nightmare]
	enabled = true
	bloodmare = false
	death-explosion = true
```

(Forge adds its own `#` comment lines above each option when it writes the file.)

3. Start the world. The change takes effect at world load.

Notes:
- With `enabled = true`, dying always brings lightning. `death-explosion` (default true) decides whether the spot also explodes. **Dying destroys your dropped items** unless you set it to false. (read: `BtcfConfig`, `docs/NIGHTMARE.md`)
- A **new** Nightmare world starts at tick 18000 (deep night). That only happens when `enabled` is already true the first time the world loads: the server checks "game time under 20 ticks and day time under 1000" at startup. If you switch it on later, the world just keeps its time. (read: `NightmareEvents.onServerStarted`)
- A dedicated server writes the file only after its first boot, so for a night start put a `btcf-server.toml` with `enabled = true` into `defaultconfigs/` before the first boot. Standard Forge behaviour, not tested here. (unknown)
- The mod's section is `[nightmare]` at the top level of the file, not `[server.nightmare]`. (read: `BtcfConfig`) The old README said `server.*` for everything; that is wrong for these two options.
- The dragon kill is saved in the world's progress data even while Nightmare Mode is off, so switching it on later sees it. (read)
- The Nightmare numbers were written for BTW's **Hostile** difficulty. Nothing forces that: the code scales mobs whatever mode the world has. For the intended challenge pick Hostile on the create-world screen. (inferred from `docs/NIGHTMARE.md` and the code)

## What works (ran: GameTests; most of it not played by a person)

Both add-ons are ported: in `docs/features/nightmare.tsv` 128 rules are done, 1 waits for a playtest and 1 is skipped (the Twins boss). Nightmare's unreleased Underworld is in too (`docs/threads/underworld.md`).

| Rule | Value |
|---|---|
| Start time | tick 18000 on a new world |
| Hostile mob cap | 100, and 130 while a Blood Moon or a solar eclipse is on (the owner's choice; 90 without Nightmare) |
| Blood Moon | from hardmode on, on a full moon when the day count mod 16 is 9. With `bloodmare = true`, every night |
| Eclipse | after the dragon, in daylight on even days |

Recipes and trades that differ from plain BTW (the ones most likely to matter to a player):

- Diamond armour is made from refined diamonds only.
- Four sticks around any planks give 2 gears.
- A mined obsidian block can be crafted into 4 obsidian shards.
- The mill stone turns netherrack into 8 ground netherrack, and 8 craft back into netherrack.
- A librarian sells the Eye of Ender for a corpse eye and Blood Orbs, not for an ender pearl and emeralds.
- The diamond pile, the loom and the wool helmet, chestplate and leggings cannot be crafted.

## Hand-dug clay

Nightmare Mode changes digging clay. We did not port that: hand-dug clay stays the BTW way, 1 clay pile plus 4 dirt piles (owner decision 2026-12-19).
