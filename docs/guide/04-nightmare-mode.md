# Nightmare Mode

Tags: (ran) (read) (inferred) (unknown). Status: **first two slices only.** The full rule list (118 rows) is in `docs/features/nightmare.tsv` and `docs/NIGHTMARE.md`.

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

## What works now (ran: JUnit and GameTests in `NightmareGameTests`; the last report was build green and 662 GameTests passing)

| Rule | Value | Source |
|---|---|---|
| World stage | 0 pre-hardmode, 1 hardmode (Nether reached), 2 post-wither (Wither summoned or End reached), 3 post-dragon (dragon killed) | NM source (read) |
| Hostile mob cap | 100, and 130 while a Blood Moon or a solar eclipse is on (owner's choice; 90 without Nightmare). Nightmare Mode's own source raises it 100/110/120/130 with the world stage instead | owner decision 2026-12-27 |
| Start time | tick 18000 on a new world | read |
| Night window | ticks 12541 to 23459 | read |
| Blood Moon | stage 1 or higher, in the overworld, at night, on a full moon, when the day count mod 16 is 9. With `bloodmare = true`, every night | read, ran for the clock |
| Eclipse | after the dragon, in daylight on even days (**clock only: the effects are not ported**) | read |
| Death | Lightning strikes a dying player; with `death-explosion` on, the spot explodes one tick later (power 3, with fire) and destroys the dropped items | read (slice 2, `docs/NIGHTMARE.md`) |
| Creepers | Blast radius by stage, fuse range, charged chance, speed effect, one fifth explosion damage, shear detonation, fire priming, no drowning on a Blood Moon. Two mixins (`CreeperMixin`, `SwellGoalMixin`) | read: the exact numbers are in `core/nightmare/MobScaling.java` and the NM source; not repeated here |
| Other slice 2 rules | Blood Moon experience (20, 40 after the Wither); wither skeletons replacing skeletons; invisible spiders. NIGHTMARE.md lists them in this order; which of them are Blood Moon only is not stated there | read, details unknown |
| Mob stats | New zombies, zombified piglins, skeletons, wither skeletons, creepers, spiders, jungle spiders and endermen get stage-scaled health, damage, armor, knockback resistance, follow range or speed; Blood Moon multiplies some. Loaded mobs keep what they have. | NM formulas (read); speeds are scaled relative to vanilla because 1.6.4 and 1.20.1 base speeds differ (inferred) |

## What is not there yet

Everything else in `nightmare.tsv` is `missing`: most mob AI rules for both add-ons (zombie, skeleton, spider, enderman, witch, ghast, wither, passive mobs), about 30 new mobs and bosses (Twins, Bloodwither), 12 new items and blocks, Blood Moon spawn and block-break rules, eclipse mobs, gloom nights after the Wither, the Nightmare achievements and the other 21 challenge configs. Numbers still missing from the source: eclipse mob modifiers, Day of Reckoning, the boss fights, the per-achievement list. (read: `docs/NIGHTMARE.md`) So **today's Nightmare Mode is Nightmare-flavoured scaling, not the full add-on.**

## Hand-dug clay

Nightmare Mode changes digging clay. We did not port that: hand-dug clay stays the BTW way, 1 clay pile plus 4 dirt piles (owner decision 2026-12-19).

## For the modpack author

The owner plans to keep the existing Nightmare advancements and add new tech-tree paths to them. The 155 BTW advancements and their trigger engine are in (`docs/advancement-events.md`); the 100+ Nightmare Mode achievements are not ported, so there is nothing to attach new paths to yet. (inferred) Ask the Nightmare Mode author for the achievement list first. (read: open questions in `docs/NIGHTMARE.md`)
