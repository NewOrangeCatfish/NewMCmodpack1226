# Thread report: port advancements, config, server pack

Date: 2026-12-18. Branch `claude/project-thread-uja04z`, from `dev`. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What changed

- `tools/gen_advancements.py` (new): turns `data/achievements.json` into **155 advancement files** (150 achievements + 5 tab roots) under `src/main/resources/data/btcf/advancements/<tab>/<id>.json`, `assets/btcf/lang/en_us.json`, 7 item tags under `data/btcf/tags/items/`, and `docs/advancement-events.md`. `--check` fails when the committed files are stale. Hand tables inside: vanilla 1.6.4 name to 1.20.1 id, icon fallbacks, and the 38 unlock expressions translated by hand. `tools/advancement_ids.json` holds overrides (empty now). (ran)
- Java in `io.github.neworangecatfish.btcf.advancement`: two custom criterion triggers (`btcf:item_obtained`, `btcf:event`), the hook API `BtcfAdvancementApi`, Forge hooks `AdvancementHooks`, pure-logic `FactMatcher` and `ItemSpec`. Registered by `AdvancementSetup` on the mod bus, so `BtcfMod` needed no change for them.
- `io.github.neworangecatfish.btcf.config.BtcfConfig`: the 14 BTW options (general to COMMON, client to CLIENT, server to SERVER). One line added to `BtcfMod` (`BtcfConfig.register`). The 57 difficulty parameters are left to M1 core rules.
- `tools/build_server_pack.sh`: server pack zip (mod jar, install and start scripts for Linux and Windows, JVM args, README). It never writes `eula.txt`.
- `README.md` rewritten. `docs/features/achievements.tsv`: 148 distinct rows from `todo` to `wip` (not `done`: the unlock hooks and the items most of them name do not exist yet).
- Tests: 13 new JUnit tests (`FactMatcherTest`, `AdvancementDataTest`, `BtcfConfigTest`) and 3 new GameTests (`AdvancementGameTests`).

## Evidence

- `./gradlew build --no-daemon`: BUILD SUCCESSFUL, 17 JUnit tests passed, 0 failed (ran). After merging `dev` (worldgen PR 12 and power PR 14) into the branch: 39 JUnit tests passed and `tools/run_gametests.sh` printed "All 24 required tests passed" (ran).
- `tools/run_gametests.sh`: "All 5 required tests passed" (2 old + 3 new) (ran). The 3 new: all 155 advancement files are accepted by the running server (counts loaded advancements, so a bad file would show), a stack in the inventory completes `find_reeds` through the trigger, and `max_level_butcher` waits for its prerequisite and ignores the wrong profession and level.
- Server pack: built, unzipped, `install-forge.sh` ran and installed Forge 1.20.1-47.4.29 from maven.minecraftforge.net; `start.sh` stopped at the EULA check with `eula=false` written by Forge. Nothing accepted the EULA. A real dedicated-server boot with our mod is **not** tested (needs the EULA, owner decision). (ran)

## Design decisions (all inferred unless tagged)

1. **Prerequisites are enforced in the trigger, not by the tree.** A vanilla advancement has one parent and vanilla does not stop a child from being earned before its parent. BTW does. Every criterion carries `requires` (advancement ids that must be done). Parent in the tree is the first prerequisite in the same tab, else the tab root. Cross-tab prerequisites (5) are `requires` only.
2. **Tab roots are synthetic** (`btcf:<tab>/root`, auto-granted with `minecraft:tick`). BTW's own "root copies" (`craft_soul_urn_root`, `enter_end_root`) stay as normal achievements.
3. **Icons use vanilla items for now.** An advancement that names an unregistered item fails to load. The generator uses `btcf:<name>` once `.register("<name>"` appears in `src/main/java`, so rerun it after items land. (ran: all 155 load)
4. **Item and tag ids are strings in the criteria**, so achievements can name `btcf:` items that are not registered yet. Id rule: `BTWItems.fooBar` and `BTWBlocks.fooBar` become `btcf:foo_bar`. This is a guess until the id-mapping decision; override in `tools/advancement_ids.json`.
5. **Tag files**: `cooked_meats`, `iron_armor`, `diamond_armor` hold their vanilla members. `wool_armor`, `steel_armor`, `bark_boxes`, `stone_brick_items` are empty files for the owning feature thread to fill (they can add optional `btcf:` members).
6. **Inventory scan**: `item_obtained` fires from a scan of the player's inventory every 20 ticks (one stack per distinct item). BTW fires on pickup and craft; the scan is simpler and also catches items already held when a prerequisite completes. Cost: small, a few hundred cheap checks per player per second (inferred).
7. **Config types**: `general.*` is COMMON (readable at once), `server.*` is the per-world SERVER config; getters give the BTW default while it is not loaded. The ranges for `nausea-strength` (0 to 10) and `enable-hardcore-player-names` (0 to 2) are guesses; BTW's ranges are not in the data. (inferred)

## Limits and what is next

- **Layout**: vanilla 1.20.1 places advancements in a tree automatically, so BTW's x and y positions are not used and only the first prerequisite draws a line. (inferred from vanilla behaviour, not looked at in game; needs a human playtest)
- **Hooks still missing**: 32 of 37 event names (`docs/advancement-events.md`) need the feature thread that owns the thing to call `BtcfAdvancementApi.fire(...)`. Done here: `item_obtained`, `equip_armor`, `entity_killed`, `player_death`, `dimension_travel`. `player_death` with `source = btcf:blasting_oil` needs that damage type to exist.
- Item-based achievements only work once the named `btcf:` items exist (the 82 item rows use ids such as `btcf:bone_club`).
- `EatenEvent` (2 rows) is mapped to a `item_eaten` event, from the event note "finishes eating"; the item names look odd for that (bone carving, knitting), so the meaning may be wrong. (unknown)
- Translated expressions (38) are my reading of short Java expressions: villagers become a `profession` fact, metadata variants become separate ids (`btcf:runed_skull`, `btcf:infused_skull`, `btcf:packed_earth`, `btcf:nether_plant`, `btcf:companion_slab`). (inferred)
- Not done: lang for other languages, tab icons with real art (BTW CE textures are reusable with credit, none copied yet), a CI step for `gen_advancements.py --check`, a JEI plugin.
- The shared `assets/btcf/lang/en_us.json` is written by many threads: the generator now keeps every key outside the `advancements.btcf.` prefix and only replaces its own (a first version overwrote the file and conflicted with the worldgen thread).
- Merge note: another thread editing `BtcfMod.java` will conflict on its constructor; keep the `BtcfConfig.register(...)` line.
