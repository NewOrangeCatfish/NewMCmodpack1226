# DECISIONS

Written 2026-12-18 (day 1, step 1). Tags: (ran) tested today, (read) read from a doc or page, (inferred) my reasoning, (unknown) not checked.

## Goal (from the owner)

Re-make Better Than Wolves (BTW) as a native mod for a modern Minecraft version, so ordinary mods for that version run next to it and the pack works without problems. No compatibility bridge or shim layer (the existing Forge 1.20.1 port uses one; the owner does not want that). Both loaders eventually. Source is either translated from the old code or re-written from the ideas; see decision 2.

## Decision 1: Minecraft version and loader

### Options

| # | Target | For | Against |
|---|---|---|---|
| A | 1.20.1 Forge 47.4.x | The owner's earlier mod pack (63 jars) is Forge 1.20.1 (read: earlier notes). 15 of 15 of its headline mods have a Forge build for 1.20.1 (ran: Modrinth API). Java 17 is in apt (read: apt-cache). | Forge 1.20.1 now builds in the cloud (ran, 2026-12-18 evening: see STATE.md). Needs `maven.minecraftforge.net` (owner allowed it) and a local Java 8 because `api.foojay.io` is blocked. |
| B | 1.20.1 Fabric | Cloud builds work today (ran: maven.fabricmc.net 200; Fabric API 0.92.13+1.20.1 exists on it). | Only 7 of those 15 mods have a Fabric build. Missing: Tinkers', Mekanism, Create, Ice and Fire, Origins, Iron's Spells, Farmer's Delight, Sophisticated Backpacks (ran: Modrinth API; Tinkers' and Ice and Fire from search categories). The owner's pack would not run on it. |
| C | 1.20.1, both loaders, shared game logic | Gives both loaders. Game logic lives in loader-neutral code; Forge and Fabric adapters are thin (registration, events, networking, config). Official Mojang names exist on both loaders for 1.20.1 (inferred), so logic code can be shared. | More build setup than A or B. Both halves can now be built online (Forge: ran; Fabric: ran for 26.4, 1.20.1 not yet). |
| D | 1.21.1 NeoForge or Fabric | Largest current mod library; Java 21 already in the cloud (read: planning notes). | The earlier pack would have to be rebuilt; the owner asked for 1.20.1 mods. |
| E | 26.1.2 NeoForge | Newest library of the 26.x line (read: planning notes). | Java 25, few third-party mods, NeoForge host blocked (ran). Does not fit "install 1.20.1 mods". |
| F | 26.4.1 Fabric | Newest release (ran: Mojang manifest says latest release 26.4.1). | Most third-party mods not ported (read: planning notes). Does not fit the goal. |

### Recommendation: C, built in this order

1. Target 1.20.1. Forge is the primary target (it is where the owner's mods live); Fabric second.
2. Write game logic against vanilla (Mojang-named) classes only, in loader-neutral packages. Keep loader code in two thin adapters.
3. Start with Forge only. Add the Fabric adapter after the Forge side has a working core. A 1.20.1 Fabric smoke build is not yet run.
4. 26.x stays out unless the owner changes the goal.

### Owner decision (stated in chat, 2026-12-18 19:50 UTC)

1.20.1 on Forge first; Fabric or other versions later. Applies to point 1 and 3 above.

### Forge access (was the open question, now answered)

Owner allowed `maven.minecraftforge.net`; it returns 200 (ran). The first Forge build also showed that `api.foojay.io` (Java download service) is blocked, and ForgeGradle 7 wants a Java 8 to make the official mappings. Working fix, no network needed: install Java 8 and Java 17 from apt and list them in `~/.gradle/gradle.properties` (ran; see `tools/setup-cloud-env.sh`). Alternative the owner may prefer: allow `api.foojay.io` instead.

## Decision 2: translate the old code, or write new code from the ideas?

### Owner decision (2026-12-18, 20:07 UTC): CONFIRMED. Write new code from the ideas, using the old code as the specification. Translate only small self-contained pieces.

The owner's decision: new code from the ideas; the old code may be read or not, as needed; program absolutely everything about how the modpack works from scratch. The owner also asked for a list of every idea from the other ports (BTWR, Better Than Ocelots, the Forge 1.20.1 port) for him to review; study only, no copying of their code.

Reasons:

1. The owner's goal is that normal 1.20.1 mods work next to BTW. That needs 1.20.1 shapes: registries, tags, data-driven recipes and loot, events. A line-by-line translation keeps the 1.6.4 shape, which is what the bridge approach does under another name (inferred).
2. BTW CE patches vanilla classes at runtime from patch files (read: earlier notes). 1.20.1 has no equivalent of that, so those parts cannot be translated; they need mixins or events written fresh (inferred).
3. Much of BTW is data: recipes, loot, tags, language files, models. In 1.20.1 these are JSON. Scripts can generate them from the old data and agents can work on them in parallel, with little Java (inferred).
4. The old code stays the reference for exact numbers and rules (growth chances, power rules, hunger, fat, gloom, trade tables). Pure-logic pieces such as those can be copied over and adapted.

Licences (needed before any code is copied):

- BTW CE: CC BY 4.0 (ran: Modrinth API; read: Modrinth page says source is under CC BY 4.0). Code and assets may be adapted with credit.
- BTWR Core (Fabric, 1.20.1 to 1.21.1): CC BY 4.0 (ran: Modrinth API). Reusable with credit.
- "Better Than Wolves [MODERN PORT]" (Forge 1.20.1): the listing page names no licence (read: ModDex page). Ask that author (the third-party porter, not the BTW authors and not Forge) only if we ever want to copy their code. We do not plan to: the plan is new code from BTW CE, so nobody needs to be asked beyond giving BTW credit. Studying their code is fine.
- Better Than Ocelots: licence (unknown).

Owner plans to message authors; do that before any of their code goes in. No public action is taken from this repo without the owner's yes.

## Not decided yet

- Size of BTW CE source in lines of code (unknown). First job after the owner's go: measure it, split it into features, estimate.
- Exact Forge and Fabric Loader/API versions to pin (Forge 47.4.x is read from earlier notes, not checked online).

## Decision 3: mod id and package (thread A, 2026-12-18; changed by the owner 2026-12-19)

- Superseded: the placeholder `nbtw` is gone. Mod id is now **`btcf`**, name **Better Than Catfish** (owner, 2026-12-19; BTCF rather than BTC, so it is not confused with Bitcoin). See Decision 4. (read)
- Base package: `io.github.neworangecatfish.btcf`. Group id in `gradle.properties` matches it. Classes are `BtcfMod`, `BtcfInfo`. Data folder `src/main/resources/data/btcf/`. (ran: renamed on `dev`)
- If it ever changes again: `mod_id`, `mod_name`, `mod_group_id` in `gradle.properties`, `BtcfInfo.MOD_ID`, the package and folder names, `src/main/resources/data/btcf/` (the JUnit test `modsTomlDeclaresSameModId` fails if the code constant and `mods.toml` disagree). (read)

## Decision 4: owner answers of 2026-12-19 (overnight run)

Recorded from the owner's chat answers (2026-12-18 22:21 UTC), the coordinator picked the details marked (inferred).

1. **Merging.** Allowed in this repo, as often as needed, as long as every change is recorded. Used: integration branch `dev`, created from `main`. Draft PRs are retargeted to `dev` and merged there. Merging into `main` is not confirmed, so nothing goes to `main`. Every merge is listed in `docs/STATE.md`. (read, inferred for the `dev` name)
2. **Mod id and name.** `btcf`, "Better Than Catfish" (Decision 3). (read)
3. **Licence.** The owner said permissions are in hand and left the choice open; the coordinator picked **MIT for our own code and data** (`LICENSE`, `mod_license=MIT`). Reused BTW CE assets stay CC BY 4.0 and are registered in `CREDITS.md`. (inferred)
4. **Art, textures, sounds.** Reuse BTW CE art, textures, sounds and similar assets, with credit. Credit goes in `CREDITS.md`, the mod metadata, README and in-game credits. Minecraft and Mojang assets are still never committed. (read)
5. **JEI.** Optional dependency, yes. In `build.gradle`: `compileOnly` through the renamer (not on the dev runtime classpath: JEI 15.75 needs the extra mod `mezz_config` and the headless GameTest run failed with it, ran; put the JEI and mezz_config jars into `run/mods` by hand to see JEI in a dev client), from the Modrinth maven (JEI 15.75.0.244 for 1.20.1 Forge, version id `8v3RFqan`), because `maven.blamejared.com` is not reachable from the cloud workspace. `mods.toml` does not require JEI. Mod code must not load JEI classes outside one plugin class. (read, ran for the host check)
6. **Strata.** Keep vanilla deepslate. Stone strata are three layers: stone on top, vanilla deepslate in the middle, then a custom third strata block (the BTW deepest layer). This replaces the open question "surface rule or post-pass": the port thread picks the method, the layers are fixed. (read)
7. **Parallel threads.** Up to 10 at once, hard maximum 15. (read)
8. **Approvals.** Anything that would need an approval overnight is skipped and done another way that needs none. (read)


## Decision 5: food scale and food values (thread port-food-death, 2026-12-19)

Read from BTW CE 3.1.1 (CC BY 4.0), decompiled `FoodItem`, `HungerManager`, `CakeBlock`, `Item.<clinit>` (patch). Evidence (read). Data: `data/food.json`, `tools/extract_food.py`.

1. **`hunger_healed` scale: vanilla shanks, times 3.** The food bar holds 0 to 60 points (3 per shank). `FoodItem.getHungerRestored` returns `hunger_healed * 3`. The four classes that return the value unchanged (already points) are mushroom, cocoa beans, seed foods (carrot, potato, pumpkin seeds) and high resolution foods (melon slice, mashed melon). `data/food.json` has a `points` field for every item, so nobody has to repeat this rule.
2. **Saturation (fat) comes only from food that does not fit.** `food = min(food + points, 60)`; the excess is `points - gained`; `saturation = min(saturation + excess * item_saturation / 3, 20)`. The earlier M1 reading ("gained points times saturation") was wrong and is fixed in `HungerModel.eat`. A food at 0.0 saturation (apple, carrot, melon) never makes fat.
3. **BTW values win for every food in the table**: the 43 BTW foods and 25 vanilla foods BTW redefines (apple 1 shank, bread 3, raw pork/beef 4 and cooked 5, raw/cooked chicken 3 and 4, fish 3 and 4, cookie 1 at saturation 1.0, golden apple 1, pumpkin pie 2 at 2.5, ...). They replace the item's `FoodProperties` at common setup (reflection on `Item.foodProperties`, no mixin), so effects, always-edible and the meat flag follow BTW. Any other food (other mods, 1.20.1-only vanilla foods): vanilla nutrition times 3 points and its own saturation modifier. (inferred: BTW has no rule for foods that did not exist in 1.6.4)
4. **Food poisoning blocks eating.** While the Hunger effect is active a player cannot start eating, cannot drink milk and cannot eat cake (BTW `canConsume` and `canDrink`). Raw meats and eggs poison for 60 s at 50 %, rotten flesh and foul food at 80 %.
5. **Cake**: 4 points per slice at saturation 4.0, always edible, 6 slices (vanilla has 7). Implemented on the right-click event; the vanilla cake code is skipped.
6. **No spoilage timer.** BTW has none: food does not rot with time. The only "spoilage" is the cauldron turning food into foul food (heat port).
7. **Death drops** (`data/death-drops.json`): a dying player always runs `customModDrops` (also with keepInventory). Mystery meat: unless the last hardcore spawn assignment was within 10800 ticks, `2 + fat level / 2` single items of raw mystery meat; rotten flesh if a respawn beacon is bound; cooked mystery meat (relaxed mode) or burned meat when burning. Head: roll 0 to 199 minus looting, below 5 drops a player head with the owner's name; always with the battleaxe or the chopping block.

## Decision 6: standing rules after day 1 (consolidated 2026-12-25, docs clean-up thread)

These replace the day 1 rules in `docs/CODE_PROJECT_SETUP.md` ("never merge", "draft PRs only", "never make the repo public", "no textures or sounds"). Sources are the owner's chat messages, recorded in project memory. (read)

1. **Repo is public** (owner, 2026-12-19) and stays public (see Decision 7, item 19, for the move to a cleaned repository). Actions are free again. Nothing private goes into it. No releases, no Modrinth or CurseForge uploads, no contacting anyone.
2. **Merging** (owner, 2026-12-19 to 2026-12-20): threads merge into `dev` freely after build, GameTests and the `--check` tools pass; keep pushes few and big. `dev` is for everyone. The coordinator decides when `dev` goes to `main`: after a playtest passes, and once on 2026-12-25 (a single approval, items 1 to 7 green first). Playtest fixes then go onto `dev` again. Never force-push, never delete branches, never rewrite history.
3. **Playtest zips** only when the owner asks (owner, 2026-12-20). The 2026-12-25 finish order asks for exactly one, from the `dev` to `main` merge commit, with Nightmare on and a change list since the last zip the owner played. Zips only, because the owner cannot download `.jar` from chat.
4. **Assets**: BTW CE art, textures and sounds may be reused with credit (CC BY 4.0, `CREDITS.md`, `docs/assets-register.tsv`). Own art is fine. Minecraft and Mojang files, BTW jars and other mods' jars are never committed.
5. **Other mods** (Tinkers, Create, Mekanism, Ice and Fire CE, JEI) are optional, compileOnly or test-only, never bundled. Tech tree balance and gate changes need the owner's OK; fixing something broken does not.
6. **Nightmare Mode and M.E.A.** are in scope and ship on in the pack. M.E.A.: its `fabric.mod.json` declares MIT and there is no LICENSE file; its source was read on 2026-12-19 after the owner's OK and the code is new. Pot_Tx agreed on 2026-12-25 ([issue 17](https://github.com/BTW-Community/Mobs-Enhancement-Addon/issues/17)) to public sharing with credit and a link to [M.E.A.](https://github.com/BTW-Community/Mobs-Enhancement-Addon), and said a LICENSE file (MIT) is coming. A release still needs the owner to ask. Numbers that are not in the source are not invented: they go on the owner's question list.
7. **Hand-dug clay** = 1 clay + 4 dirt piles. **Twins** boss dropped. **Glitch Creeper** never kicks. Speed-ups over BTW listed in `docs/STATE_LOG.md` ("Grind cut and Create balance") are on purpose.
8. **Not now**: Fabric and server hosting.
9. **Minecraft EULA** (owner, 2026-12-25): never accepted. A test that needs it is skipped and reported.
10. **Threads** (owner, 2026-12-25): up to 8 at once. Each writes `docs/threads/<id>.md`; only the docs thread edits `docs/STATE.md`. The number was lowered on 2026-12-27 (Decision 8, item 9).
11. **Flaky tests** (owner, 2026-12-25) are fixed at the cause, not with reruns.
12. **Upstream sources** (owner, 2026-12-25): reading the BTW CE, Nightmare Mode and M.E.A. sources is fine.
13. **Privacy** (owner, 2026-12-25): private notes, names, email addresses and personal details never go in the public repo. The public GitHub name and the credits stay.

## Decision 7: owner answers of 2026-12-25 (after the first merge to `main`)

The owner answered the question lists in chat. Where an answer changed later the same day, the later one is given. (read)

**Feel and difficulty**
1. Hand digging stays very slow, as in BTW.
2. Hunger costs follow BTW CE 3.1.1, and Nightmare Mode's costs while Nightmare is on.
3. Natural stone drops BTW rough stone.
4. Broken anvils drop metal scrap, as in BTW. Falling anvils stay as in vanilla but take more damage.
5. The golden apple no longer cures zombie villagers. Only the soul urn does.
6. Villages start with zombie villagers, as in BTW.
7. Early hemp stays behind iron (no new hoe).

**Nightmare Mode and M.E.A.**
8. M.E.A.'s dried End crystals are on.
9. With Nightmare on, a bed in the End can be slept in.
10. Invisible shadow blazes and splitting slimes stay. Blaze health follows Nightmare (16 up to 46). Nightmare's stronger skeleton arrows are on.
11. The Merchant's odd trades are in, as one potion and as buckets. Blood Bones come from the Merchant only.
12. Nightmare Mode's unreleased Underworld is ported, with credit (`CREDITS.md`, `docs/threads/underworld.md`).

**Tech tree (the owner's OK for gate and balance changes)**
13. No Eye of Ender cast in Tinkers.
14. Dragon weapons: new dragon bone blades, optional. Charges come from our own storm block and Mekanism's chamber. Spark is strong against the Ender Dragon.
15. Create: BTW machines use Create stress (they no longer run free). The stone hand crank costs as much hunger as the BTW crank.
16. Mekanism Generators is in the pack, with the easy generators off.
17. An iron pickaxe must be possible before the Nether through the Tinkers melter: seared bricks cook in the brick oven, singly or as a block of 4. The big smeltery stays after the Nether.
18. The three trial dragons of the End fight give XP and an advancement. (Trial chambers are not in 1.20.1, so there is nothing to do for them.)

**Repository**
19. Old Mojang files in the git history: the owner chose a cleaned copy in a new public repository, with this one made private before the pack is shown to others. Done 2026-12-25: this repository (`NewMCmodpack1226`) holds `main` and `dev` with the Mojang files left out of the history; the old one is `NewMCmodpack1218-old`, private, kept as a backup and never pushed to.

Open: Create's saw also cuts stone, which BTW's cannot (kept until the owner says otherwise). The XP amount and the blade and stress numbers are first picks. The older defaults not named above (fat indicator, Horde and NITE modes) stay.

## Decision 8: owner answers of 2026-12-26 and 2026-12-27 (speed work, mobs, threads)

Recorded from the owner's chat answers. (read)

**OAT, our own optimization mod**
1. Make our own optimization mod. Study the others, copy no code, do not test them on the pack. It is a mod of its own, named OAT (Optimizing All Things), with a switch per part.
2. Picks: no Sodium (risk for Create); only the safe parts of Embeddium (Minecraft's block renderer stays); the ideas of OptiFine, ModernFix, FerriteCore, Lithium and Entity Culling, the last one also for Create and Tinkers blocks.
3. Mobs far from every player (beyond about 48 blocks) may think more slowly; bosses and hunting mobs always think at full speed.
4. No catching up on burning time for unloaded chunks: speed over realism.
5. Spawning happens in a circle of 6 chunks, not 8.
6. **Mob limit in that circle: the full 100, and 130 during a Blood Moon or a solar eclipse.** A better experience a few percent slower beats a worse one a few percent faster. This replaces the limit that rose with the world stage (100, 110, 120, 130) and the idea of an optional harder mode.
7. Machines must not work faster; they should only cost less server time.

**Other**
8. Silverfish split (M.E.A.): our harder rule stays. Any hit a silverfish survives splits it. The diamond pile searches 128 chunks for temples.
9. **At most 4 threads at once** (2 to 4) for now, and keep working.
10. Playtest zips: do not ask about one. The owner asks when at the PC, together with the list of things to check. An F3 screenshot belongs on that list.


## Decision 9: owner answers of 2026-12-28 (Nightmare gate changes, donkey egg)

Recorded from the owner's chat answers. (read)

**The five Nightmare recipe changes that move mod gates** (all only in Nightmare worlds; PR 46, details in `docs/threads/port-last-features.md`)
1. Diamond gear from refined diamonds: **yes**.
2. Two gears from planks: **yes**, and fix anything that is a problem.
3. Obsidian: **breaks into blocks, with a crafting recipe that breaks a block into shards**. The count of 4 shards is our pick (inferred); Nightmare's source drops 3 to 6 shards from the mined block instead.
4. New netherrack and ground netherrack recipes: **yes**.
5. The librarian's Eye of Ender trade for a corpse eye and Blood Orbs: **yes**.

**Donkey egg** (PR 45, `docs/threads/donkey-egg.md`)
6. If a donkey enters the End, there are 2 eggs.
7. Eggs appear only after the dragon fight.

Our picks on top of 6 and 7 (not the owner's words): "eggs" means dragon eggs, once per world, mules do not count, the donkey does not have to live until the kill, and a donkey that arrives after the first kill pays out on the next respawned dragon.
