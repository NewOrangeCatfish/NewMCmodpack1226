# Mobs after MITE

Eighteen mobs after **Minecraft Is Too Easy** (MITE) by Avernite (https://avernite.ca/MITE/, R196 for Minecraft 1.6.4). The owner asked for them on 2027-01-02, in every world, without MITE's hunger and experience rules.

MITE states no licence, so all rights stay with its author. Only the ideas are used: new code, nothing copied, its jar not decompiled (read: its website, wiki, change log and README). **Every number below is our own guess (inferred).** None of it was played by a person (unknown).

## Switches (`serverconfig/btcf-server.toml`, section `mite`)

- `enabled` (default true): off stops all natural spawning of these mobs. Spawn eggs and commands still work.
- `wight-drains-levels` (default false): a Wight's touch takes one experience level instead of weakening.

## The mobs

In the overworld, every "dark" and "below y" spawn also needs a roof: none of them appears on open ground at night (Wood Spiders do). Nothing of this list spawns in mushroom fields, the deep dark or the warped forest (the Nether's quiet biome).

| Mob | Health / hit | Where (overworld unless said) | What it does |
|---|---|---|---|
| Ghoul | 20 / 3 | dark, any height, under a roof | fast; 1 bite in 3 gives Slowness VI for 2 s; also hunts villagers, golems, chickens; burns in sun |
| Revenant | 30 / 5 | dark, any height, under a roof | mail and iron sword (never dropped); burns in sun |
| Wight | 24 / 4 | below y 40 | weapons rule below; Weakness on touch |
| Shadow | 20 / 3 | below y 30 | weapons rule below; knocks out torches and lit pumpkins (the torch drops; off with mob griefing off); Weakness and Darkness on touch |
| Invisible Stalker | 18 / 4 | below y 40 | nearly invisible, no footsteps |
| Hellhound | 20 / 4 | Nether | breathes fire at 2 to 6 blocks |
| Wood Spider | 8 / 2 | forests, shade or night | small, poisonous |
| Phase Spider | 16 / 3 | below y 40 | teleports next to its prey, or away from a hit |
| Vampire Bat | 6 / 2 | below y 50 | heals by what it bites off; one bite from livestock, then leaves animals alone for 5 minutes |
| Giant Vampire Bat | 18 / 4 | below y 20 | same, bigger |
| Nightwing | 10 / 3 | below y 0 | same, bite gives Darkness |
| Fire Elemental | 30 / 5 | in lava: Nether, or below y 0 | only the weapons below, magic and water hurt it (rain, water bucket) |
| Earth Elemental | 30 / 6 | below y 20 on rock; Nether | only a tool that mines its rock hurts it (clay: shovel or axe), also explosions and iron golems; digs through rock (no block drops, never obsidian) and wooden doors (the door drops) |
| Bone Lord | 40 / 5 | below y 30, rare, one per 64 blocks | calls up to 8 skeletons in its life; skeletons near it are faster, stronger and heal |
| Jelly | slime +1 | below y 40 | acid wears leather and wool |
| Blob | slime +2 | below y 10 | as Jelly, 1 touch in 3 paralyses |
| Ooze | slime +2 | below y 0 | strong acid, climbs walls; only lava and the weapons below hurt it |
| Pudding | slime +3 | below y -20 | strong acid; only fire, lava and the weapons below hurt it |

**Weapons rule** (MITE asks for silver or enchantment): an enchanted weapon; a soulforged steel tool, Battle Axe and Mattock included (tag `btcf:harms_the_unliving`); **silver** (owner, 2027-01-02); or a Tinkers' tool with Smite. Fire, water and lava work as the table says, and the player is told when a blow passes through. Silver is Ice and Fire's, so it exists only with that mod installed (the pack's installer adds it unless run with `-NoIceAndFire`): its ore in the overworld (y -16 to 112), smelted, then cast into any part of a Tinkers' tool (Tinkers gives silver Smite of its own), long before enchanting. Ice and Fire's own silver tools count too (tag `btcf:silver_weapons`), though the pack has no recipe for them. Silver is no step of the pickaxe ladder. Silver ingots and silver tools say what they hurt in their tooltip, and so does the guide book.

**Acid** wears armour on a touch (4 points) and the weapon on a blow against Ooze or Pudding (2 points). It never destroys an item and never touches blocks. A creative player's weapon does not wear. Proof against it: gold, diamond, netherite, stone tools, soulforged steel (tag `btcf:acid_proof`).

**Drops:** experience only. No items, so no mob is a way around the progression. Spawn weights are in `data/btcf/forge/biome_modifier/mite_*.json`.

**Looks:** vanilla shapes, repainted at run time from the player's own textures; no picture is stored.

**Nightmare Mode and M.E.A.** stat rules leave these mobs' health and damage alone. Blood Moon orbs, M.E.A. slime cores and skeleton riders pass them by. Nightmare's spider venom and web spit do apply to the two spiders.

## Left out

Dire Wolf and Black Widow (already here from BTW and Nightmare Mode); Infernal Creeper (close to the creeper variants); Demon Spider (close to Black Widow and Fire Spider); Longdead (a tougher skeleton); Copperspine, Hoary and Netherspawn silverfish (small variants); MITE's changes to witches, skeletons, animals and its Underworld.

Nightmare Mode's own nod to MITE is its **NITE** challenge (3 hearts and shanks, no new mobs), already ported as `nightmare.nite`.
