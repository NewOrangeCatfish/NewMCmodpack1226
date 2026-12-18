# Thread D report: vanilla changes (E8), achievements (E10), ideas (I1)

Date: 2026-12-18. Tags: (ran) measured, (read) read from a file or page, (inferred) reasoning, (unknown) not checked.

## What changed

- `docs/vanilla-changes/` (new): README plus 8 area files (hunger, mining, crafting, mobs, world, items, blocks, others). Every area file ends with a generated table of its patched classes. (ran)
- `tools/vanilla_changes_tables.py` (new): reads the two patch files and the Yarn mapping, regenerates the tables (`--write`) and checks completeness (`--check`). Result: `CHECK OK: all 647 patched vanilla classes appear exactly once across 8 area files`. (ran)
- `data/achievements.json` and `tools/extract_achievements.py` (new): 150 registered achievements with tab, position, prerequisites, event, unlock condition, flags, lang name and description. (ran)
- `docs/IDEAS.md` (new): study-only ideas from BTWR Core, Better Than Ocelots and the Forge "MODERN PORT", with licence status. (read)
- Not touched: `docs/STATE.md`, `docs/FEATURES.md`, `docs/DATA_EXTRACTION.md`, `docs/DECISIONS.md`.

## Findings the coordinator should know

1. **The "patch" files are not text diffs.** They are gzip JSON from the asm-delta tool (bytecode patches). They hold only the new code of changed methods, so the vanilla side is read as "what the new version does". `docs/DATA_EXTRACTION.md` says "as diffs": that line should be corrected by whoever owns it. (ran)
2. **Yarn works.** `yarn-1.6.4+build.604-v2.jar` from `repo.legacyfabric.net` maps all 647 patched classes. It needed the hosts `repo.legacyfabric.net` and `maven.legacyfabric.net` (and `api.modrinth.com`, `cdn.modrinth.com`) added to the environment allowlist; I proposed that and the owner approved the cards. E0 will need the same hosts; they are already allowed in this environment. (ran)
3. **The patch also bundles third-party code**: EMI (413 classes), MCPatcher (about 125), Ears (about 75). They are not BTW design and are not ported. (ran)
4. 647 patched vanilla classes: client patch 621, server 485, both 459. By area: hunger 13, mining 15, crafting 36, mobs 102, world 107, items 37, blocks 111, others 226. (ran)

## E10: the achievement count mismatch, settled

True numbers, from `BTWAchievements` (ran):

| Tab | Registered entries | Distinct lang names |
| --- | ---: | ---: |
| Getting Started | 47 | 47 |
| The Iron Age | 45 | 45 |
| Automation | 31 | 30 |
| End Game | 11 | 10 |
| Extras | 16 | 16 |
| Total | **150** | **148** |

- 150 entries are registered. Two are registered twice under the same name, once in a story tab and once as a hidden-start "root" copy in the next tab: `craft_soul_urn` (Iron Age and Automation) and `enter_end` (Automation and End Game). So there are 148 distinct achievement names. The root copies sit at position (0, 0) and are set not to announce.
- The lang file has 154 keys. 148 match registered names. The other 6 are lang leftovers with no registration: `question_mark`, `eatOysters`, `eatOysters.name`, `cleanFarmer`, `milkBucket`, `eatMysteryMeat`. (ran)
- Why the old counts were wrong: **42/51/30/15/16 is the count of lang sections, not tabs.** The lang file groups keys by section headings that do not equal the tabs (for example the "Iron Age Tab" section holds 51 keys while the tab has 45), and it includes the 6 leftovers. **46/43/30/10/16 plus 9 unplaced** cannot be reproduced; only its Automation 30, End Game 10 and Extras 16 match the distinct counts. Neither should be used. Use 47/45/31/11/16 (150 entries) or 47/45/30/10/16 (148 distinct names). (ran)
- `docs/FEATURES.md` line 37 should say: "Achievement tabs: 150 registered (148 distinct names): Getting Started 47, The Iron Age 45, Automation 31, End Game 11, Extras 16; the lang file also holds 6 unused keys, 154 in all." I did not edit FEATURES.md, as asked.
- Other numbers: 6 achievements have no prerequisite (`find_reeds`, `find_bones`, `find_shaft`, `find_dung`, `find_creeper_oysters`, `possess_entity`); 5 prerequisites cross tabs; 12 are hidden, 4 of those also secret, 4 do not announce. Unlock kinds: 82 "get this item", 9 "get an item with this tag", 21 "event fires, no further test", 38 with an extra test written as an expression. 36 distinct event types, 23 of them BTW's own. (ran)
- Tab order and icon of each tab are in the JSON `tabs` list. The `events` list gives each event's meaning (my words) and where it is fired (BTW class or patched vanilla class). Where the hook is a vanilla method I took the class from the patch's BTW references (read), not from a body walk. (read)

## Limits

- The area prose in `docs/vanilla-changes/` rests on member lists for all classes and body reads for the main ones (see its README). A second pass should read the bodies of the classes marked (unknown). (unknown)
- Achievement unlock tests are stored as text expressions with names remapped. They are BTW's logic, short, and used as data; the English `unlock_text` is generated from templates and my event notes. (inferred)
- `work/` is gitignored and holds the jar, patches and Yarn files. Nothing from it is committed. The tables hold class and member names and counts only.

## What is next

1. Owner or coordinator: fix the "diffs" wording in `DATA_EXTRACTION.md` and the achievement counts in `FEATURES.md` and `STATE.md`.
2. A follow-up E8 pass on the (unknown) classes, starting with `World`, `Entity`, `LivingEntity`, `AnimalEntity`, `VillagerEntity`, `PistonBlockEntity`.
3. A port thread can turn `data/achievements.json` into 1.20.1 advancements (tab roots, custom triggers). The event list says which triggers are needed.
4. E0 can reuse `work/yarn` and the Yarn host list.
