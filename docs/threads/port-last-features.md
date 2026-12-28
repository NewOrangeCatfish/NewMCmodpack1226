# Thread: port the last missing features (2026-12-27)

## Done
- Recipes (Nightmare worlds only): the rest of Nightmare Mode CE 1.1.6's recipe changes. New ones are `data/recipes_extra/btcf/nightmare_*.json`; the BTW ones they replace are listed in `core/nightmare/NightmareRecipeRules`.
- Villager trades (Nightmare worlds only): what Nightmare adds, takes away and re-prices for farmer, librarian, priest, blacksmith and butcher. All in `tools/gen_mob_resources.py`. Inputs are halved like BTW's (owner's grind cut).
- Fear meter (darker screen edges, a blink when the portal core opens, client switch `fear-vignette`), hunger bar twitch on effort, the 7 Underworld advancements, squid-on-head view lock.
- Plate armour has 729 uses in Nightmare. Locator items wait a sixth as long in Nightmare.
- Bug fixed: players were never told their own passengers (vanilla), so a squid on the head was not drawn for its carrier.
- Bug fixed: the farmer bought ink sacs and the librarian bone meal. BTW has it the other way round.

## Gone in Nightmare, as in the source
The diamond pile, the loom and the wool helmet, chestplate and leggings can no longer be crafted. The BTW achievements for using a diamond pile and wearing wool armour still show and cannot be earned (the source removes them; no other achievement depends on them).

## Already done or impossible
- Vessel XP texture, fat player model and armour, modern bat model: done before (`port-last-five.md`).
- Honey ball, Underworld titanium and tungsten gear: the source cannot make them either.

## Left out on purpose (owner's call, they move tech mod gates)
- Diamond armour and tools from refined diamonds (moves netherite and MekaSuit).
- Gear recipe from planks, two gears (moves Create).
- Obsidian breaking into shards, and obsidian made again after the Wither (moves Nether portals and tech mods).
- Netherrack and ground netherrack recipes (hellfire dust is used in the pack).
- Librarian: corpse eye and Blood Orbs instead of ender pearl for an eye of ender (changes what Mekanism parts cost).

## Not ported: the mod has no such block
Custom wicker basket (so BTW's basket and bark box recipes stay), blood saw, crude obsidian, the server-only sign recipe.

## Choices made here (inferred)
- Source removes some trades with numbers that may not match the BTW version it runs on; they are removed here, as meant. The librarian's paper trade stays with its new count, because the source also re-prices it.
- The fear meter's gloom and night steps only raise fear; in the source they can also lower it.
- Locator wait: a sixth for every locator item (the source divides the diamond pile twice).

## Eclipse mob skins (second pass)
During a solar eclipse, mobs outside the End change skin: zombie, zombified piglin, skeleton and its fire, ice and ender variants, wither skeleton, creeper, fire creeper, shadow zombie, spider, enderman, squid, cow, pig, sheep, chicken (changes colour), ghast, witch, blaze, slime (colour by size), horse, donkey and mule. The source's pictures are edits of Mojang art, so the game recolours its own textures instead (`core/nightmare/EclipseRecolor`, `client/EclipseSkins`); resource packs are recoloured too. (ran) `EclipseRecolorTest`, scene `62-eclipse-mobs-fat-player` looked at.

Not covered: zombie villagers keep their normal skin (the 1.20.1 model has another layout).

## Fat player model
Was already in dev (`HumanoidModelFatMixin`, `HumanoidArmorLayerFatMixin`). (ran) now seen in the real client, with and without armor, and from a second player (`multiplayer.sh`). Both rows are `done`.

## Untested
Nothing here was played by hand. Screen effects, the view lock and the trade screens need a look in a client.
