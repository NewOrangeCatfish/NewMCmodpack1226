# Thread: Nightmare recipes only when Nightmare is on (item 3 of the finish-everything order)

Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Cause (read)
Recipes are read by the server's `RecipeManager` while the datapacks load, before the world's server config (`nightmare.enabled`) exists. A recipe file, `forge:conditions` or a `ConditionalRecipe` parameter evaluated at load time therefore cannot see Nightmare. A `ConditionalRecipe` checked at match time works on the server, but JEI and the recipe book list every loaded recipe, so Nightmare recipes would still show in plain BTW worlds. Before this thread the 8 `nightmare_*` recipes (bandage x2, blood ingot, blood armour x4, crimson bottle) were craftable in every world (read: they were plain files in `data/btcf/recipes`).

## What was built (ran)
- `core/nightmare/NightmareRecipeRules` (pure): a recipe in namespace `btcf` whose path starts with `nightmare_` exists only with Nightmare on; ids in `HIDDEN_IN_NIGHTMARE` (plain BTW recipes Nightmare replaces) exist only with it off.
- `nightmare/NightmareRecipeSwap` + `mixin/RecipeManagerNightmareMixin` (end of `RecipeManager.apply`): the server manager loads everything, the swap keeps the full list and calls `replaceRecipes` with the list that fits the mode. It runs again at `ServerStartingEvent` (config known), when the server config reloads (`ModConfigEvent.Reloading`), and after every `/reload` (the mixin fires again). A mode change sends a new `ClientboundUpdateRecipesPacket` plus the recipe book to online players. Players who join later get the manager's current recipes from vanilla, so dedicated server, joined client and JEI (reads the client manager) all follow the server. The client's own config is never read.
- First swapped pair (nm071): `btcf:nightmare_flint_and_steel` = 2 flint + 3 iron nuggets, shapeless (read: row text from the NM changelog); the BTW alternate `crafting/shapeless/0282_flint_and_steel` (1 nugget + 1 flint) is hidden while Nightmare is on.
- Tests: JUnit `NightmareRecipeRulesTest` (4, includes a data-file rule: any recipe file with "nightmare" in its name must start with `nightmare_`); GameTests in `NightmareRecipeGameTests`, batch `nightmareRecipes` (6): mixin captured the full list, Nightmare off keeps BTW recipes and hides the others, Nightmare on shows them and the 2 flint + 3 nuggets grid really crafts, switching back and forth keeps the recipe count, packet encode/decode into a fresh client manager gives the same ids and crafting, a fake `/reload` through the real `apply` is cut to the mode.
- `NightmareGameTests.bloodToolsAndArmourWork` now checks the blood armour and ingot recipes in `NightmareRecipeSwap.visibleRecipes(true)` (the manager hides them with Nightmare off).

## How to add a Nightmare recipe
- New recipe only for Nightmare: put the file in `data/recipes_extra/btcf/nightmare_<name>.json`, run `python3 -I tools/generate_recipes.py`. Done.
- Nightmare replaces a BTW recipe: add the BTW recipe id to `HIDDEN_IN_NIGHTMARE` and add the Nightmare version as above.
- Machine recipes (btcf types) work the same way, because `BtcfRecipes.ordered` reads the manager on each lookup (read). The stoked crucible changes stay in `NightmareRecipes` (runtime check, no change needed).

## Row changes (nightmare.tsv is owned by the mob-rows thread; apply these there)
- nm071: missing -> wip. Flint and Steel part built (ran, GameTests above). Not built: "comes after the crafting table" (meaning unclear in the changelog line, (unknown)) and "raw and cooked crops heal much less food" (no numbers, it is a food value change, not a recipe).
- nm074: stays missing. The swap is ready, but the changelog line ("empty planter and potion recipes added; vine trap and carpet recipes restored") gives no ingredients and the NM source is not readable in this session (other repos off limits), so nothing was invented. Question for the owner list: allow reading the NM recipe list again, or give the four recipes.

## Notes
- (ran) Maven Central returns 404 with a long retry-after for this sandbox's IP; builds here need a Gradle init script that points `mavenCentral` at `maven-central.storage-download.googleapis.com` (kept in `~/.gradle/init.d`, not in the repo; the host is covered by `*.googleapis.com`).
- (ran) `tools/gen_nightmare_advancements.py --check` says the lang file is stale on dev already (key order only), not touched here.
- (ran) Gate on this branch: `gradlew build` green (552 JUnit), `tools/run_gametests.sh` 923 of 923 on the second run. The first run failed one test, `aTurntableTurnsCornersAndTheFloorIsNeeded` (ClusterGameTests, counts dropped `stone_piece` items near the cell, no recipes involved); it passed on the rerun with no code change. That is a flaky test for the flaky-test thread (item 4), cause not investigated here (unknown).
