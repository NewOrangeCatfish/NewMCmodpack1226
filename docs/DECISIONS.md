# DECISIONS

Written 2026-12-18 (day 1, step 1 of MODPACK_Claude_Capabilities). Tags: (ran) tested today, (read) read from a doc or page, (inferred) my reasoning, (unknown) not checked.

## Goal (owner's words, condensed)

Re-make Better Than Wolves (BTW) as a native mod for a modern Minecraft version, so ordinary mods for that version run next to it and the pack works "perfectly". No compatibility bridge or shim layer (the existing Forge 1.20.1 port uses one; the owner does not want that). Both loaders eventually ("both styles"). Source is either translated from the old code or re-written from the ideas; see decision 2.

## Decision 1: Minecraft version and loader

### Options

| # | Target | For | Against |
|---|---|---|---|
| A | 1.20.1 Forge 47.4.x | The MooMods pack (63 jars) is Forge 1.20.1 (read: MooMods handover). 15 of 15 headline MooMods mods have a Forge build for 1.20.1 (ran: Modrinth API). Java 17 is in apt (read: apt-cache). | Forge 1.20.1 now builds in the cloud (ran, 2026-12-18 evening: see STATE.md). Needs `maven.minecraftforge.net` (owner allowed it) and a local Java 8 because `api.foojay.io` is blocked. |
| B | 1.20.1 Fabric | Cloud builds work today (ran: maven.fabricmc.net 200; Fabric API 0.92.13+1.20.1 exists on it). | Only 7 of those 15 mods have a Fabric build. Missing: Tinkers', Mekanism, Create, Ice and Fire, Origins, Iron's Spells, Farmer's Delight, Sophisticated Backpacks (ran: Modrinth API; Tinkers' and Ice and Fire from search categories). The owner's pack would not run on it. |
| C | 1.20.1, both loaders, shared game logic | Gives "both styles". Game logic lives in loader-neutral code; Forge and Fabric adapters are thin (registration, events, networking, config). Official Mojang names exist on both loaders for 1.20.1 (inferred), so logic code can be shared. | More build setup than A or B. Both halves can now be built online (Forge: ran; Fabric: ran for 26.4, 1.20.1 not yet). |
| D | 1.21.1 NeoForge or Fabric | Largest current mod library; Java 21 already in the cloud (read: capabilities doc). | MooMods would have to be rebuilt; the owner asked for 1.20.1 mods. |
| E | 26.1.2 NeoForge | Newest library of the 26.x line (read: capabilities doc). | Java 25, few third-party mods, NeoForge host blocked (ran). Does not fit "install 1.20.1 mods". |
| F | 26.4.1 Fabric | Newest release (ran: Mojang manifest says latest release 26.4.1). | Most third-party mods not ported (read: capabilities doc). Does not fit the goal. |

### Recommendation: C, built in this order

1. Target 1.20.1. Forge is the primary target (it is where the owner's mods live); Fabric second.
2. Write game logic against vanilla (Mojang-named) classes only, in loader-neutral packages. Keep loader code in two thin adapters.
3. Start with Forge only. Add the Fabric adapter after the Forge side has a working core. A 1.20.1 Fabric smoke build is not yet run.
4. 26.x stays out unless the owner changes the goal.

### Owner decision (stated in chat, 2026-12-18 21:50 local)

"1.20.1 Forge first, then Fabric or other versions later." Applies to point 1 and 3 above.

### Forge access (was the open question, now answered)

Owner allowed `maven.minecraftforge.net`; it returns 200 (ran). The first Forge build also showed that `api.foojay.io` (Java download service) is blocked, and ForgeGradle 7 wants a Java 8 to make the official mappings. Working fix, no network needed: install Java 8 and Java 17 from apt and list them in `~/.gradle/gradle.properties` (ran; see `tools/setup-cloud-env.sh`). Alternative the owner may prefer: allow `api.foojay.io` instead.

## Decision 2: translate the old code, or write new code from the ideas?

### Owner decision (2026-12-18, 22:07 local): CONFIRMED. Write new code from the ideas, using the old code as the specification. Translate only small self-contained pieces.

Owner's words: new code from the ideas; the old code may be read or not, as needed; program absolutely everything about how the modpack works from scratch. He also asked for a list of every idea from the other ports (BTWR, Better Than Ocelots, the Forge 1.20.1 port) for him to review; study only, no copying of their code.

Reasons:

1. The owner's goal is that normal 1.20.1 mods work next to BTW. That needs 1.20.1 shapes: registries, tags, data-driven recipes and loot, events. A line-by-line translation keeps the 1.6.4 shape, which is what the bridge approach does under another name (inferred).
2. BTW CE patches vanilla classes at runtime from patch files (read: BTW handover, "Key technical findings"). 1.20.1 has no equivalent of that, so those parts cannot be translated; they need mixins or events written fresh (inferred).
3. Much of BTW is data: recipes, loot, tags, language files, models. In 1.20.1 these are JSON. Scripts can generate them from the old data and agents can work on them in parallel, with little Java (inferred; capabilities doc layer 1).
4. The old code stays the reference for exact numbers and rules (growth chances, power rules, hunger, fat, gloom, trade tables). Pure-logic pieces such as those can be copied over and adapted.

Licences (needed before any code is copied):

- BTW CE: CC BY 4.0 (ran: Modrinth API; read: Modrinth page says source is under CC BY 4.0). Code and assets may be adapted with credit.
- BTWR Core (Fabric, 1.20.1 to 1.21.1): CC BY 4.0 (ran: Modrinth API). Reusable with credit.
- "Better Than Wolves [MODERN PORT]" (Forge 1.20.1): the listing page names no licence (read: ModDex page). Ask that author (the third-party porter, not the BTW authors and not Forge) only if we ever want to copy their code. We do not plan to: the plan is new code from BTW CE, so nobody needs to be asked beyond giving BTW credit. Studying their code is fine.
- Better Than Ocelots: licence (unknown).

Owner plans to message authors; do that before any of their code goes in. No public action is taken from this repo without the owner's yes.

## Not decided yet

- Size of BTW CE source in lines of code (unknown). First job after the owner's go: measure it, split it into features, estimate.
- Exact Forge and Fabric Loader/API versions to pin (Forge 47.4.x is read from the MooMods doc, not checked online).

## Decision 3: placeholder mod id and package (thread A, 2026-12-18)

- Mod id: `nbtw` ("new Better Than Wolves"). **Placeholder, owner may rename.** (inferred)
- Base package: `io.github.neworangecatfish.nbtw`. Group id in `gradle.properties` matches it.
- To rename: change `mod_id`, `mod_name`, `mod_group_id` in `gradle.properties`, `NbtwInfo.MOD_ID`, the package and folder names, and `src/main/resources/data/nbtw/` (the JUnit test `modsTomlDeclaresSameModId` fails if the code constant and `mods.toml` disagree). (read)
