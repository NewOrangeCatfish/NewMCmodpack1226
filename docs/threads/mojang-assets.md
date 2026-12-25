# Mojang files out of the repo (2026-12-25)

BTW CE's jar carries Mojang textures and sounds next to BTW's own art, and `tools/gen_registry.py` had copied some of them.

## What changed
- Copies are deleted. Models and `sounds.json` name the vanilla resource instead. List (names only): `tools/vanilla_refs.json`.
- `tools/vanilla_refs.py apply` repeats this after a generator run (`gen_registry.py` calls it). `--check` fails if a listed file is back.
- `tools/gen_own_art.py` draws our own versions of the screens (hamper, millstone, block dispenser, soulforge), tree stumps, mattock, battleaxe, two buckets and three block faces. Needs Pillow.
- Hungry animals: their own skin drawn darker. Villagers: vanilla skin plus vanilla profession clothes. Plate armour, faux villager, mill sails, anvil screen: vanilla files by name.
- Guard: `MojangAssetGuardTest` (JUnit, hashes only) fails the build when a file equals a Minecraft 1.20.1 texture or sound.

## Not covered
- The guard finds copies of 1.20.1 files only. Edits of older, since redrawn Mojang art are not found. (unknown)
- Git history still holds the earlier copies (not rewritten).

## Needs a playtest (client only, not seen in a client)
Screens and stumps look different; hungry animals and farmer/librarian/priest/butcher villagers look different; plate armour on the player; mill sails; anvil screen.
