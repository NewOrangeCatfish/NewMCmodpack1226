# DECISIONS

Written 2026-12-18 (day 1, step 1 of MODPACK_Claude_Capabilities). Tags: (ran) tested today, (read) read from a doc or page, (inferred) my reasoning, (unknown) not checked.

## Goal (owner's words, condensed)

Re-make Better Than Wolves (BTW) as a native mod for a modern Minecraft version, so ordinary mods for that version run next to it and the pack works "perfectly". No compatibility bridge or shim layer (the existing Forge 1.20.1 port uses one; the owner does not want that). Both loaders eventually ("both styles"). Source is either translated from the old code or re-written from the ideas; see decision 2.

## Decision 1: Minecraft version and loader

### Options

| # | Target | For | Against |
|---|---|---|---|
| A | 1.20.1 Forge 47.4.x | The MooMods pack (63 jars) is Forge 1.20.1 (read: MooMods handover). 15 of 15 headline MooMods mods have a Forge build for 1.20.1 (ran: Modrinth API). Java 17 is in apt (read: apt-cache). | Cloud cannot download Forge build files yet: maven.minecraftforge.net returned 403 from the agent proxy (ran). Cannot be smoke-tested online until the owner allows the host. |
| B | 1.20.1 Fabric | Cloud builds work today (ran: maven.fabricmc.net 200; Fabric API 0.92.13+1.20.1 exists on it). | Only 7 of those 15 mods have a Fabric build. Missing: Tinkers', Mekanism, Create, Ice and Fire, Origins, Iron's Spells, Farmer's Delight, Sophisticated Backpacks (ran: Modrinth API; Tinkers' and Ice and Fire from search categories). The owner's pack would not run on it. |
| C | 1.20.1, both loaders, shared game logic | Gives "both styles". Game logic lives in loader-neutral code; Forge and Fabric adapters are thin (registration, events, networking, config). Official Mojang names exist on both loaders for 1.20.1 (inferred), so logic code can be shared. | More build setup than A or B. The Forge half is blocked online today (see A). |
| D | 1.21.1 NeoForge or Fabric | Largest current mod library; Java 21 already in the cloud (read: capabilities doc). | MooMods would have to be rebuilt; the owner asked for 1.20.1 mods. |
| E | 26.1.2 NeoForge | Newest library of the 26.x line (read: capabilities doc). | Java 25, few third-party mods, NeoForge host blocked (ran). Does not fit "install 1.20.1 mods". |
| F | 26.4.1 Fabric | Newest release (ran: Mojang manifest says latest release 26.4.1). | Most third-party mods not ported (read: capabilities doc). Does not fit the goal. |

### Recommendation: C, built in this order

1. Target 1.20.1. Forge is the primary target (it is where the owner's mods live); Fabric second.
2. Write game logic against vanilla (Mojang-named) classes only, in loader-neutral packages. Keep loader code in two thin adapters.
3. Until the Forge host is allowed, develop and test the loader-neutral part through the Fabric adapter. The Fabric toolchain builds online today for 26.4 (ran: smoke build, see STATE.md). For 1.20.1 that is (inferred): same hosts, but not yet built. The first job after the owner's go is a 1.20.1 Fabric smoke build with Java 17. Switch the Forge adapter on when the host is open.
4. 26.x stays out unless the owner changes the goal.

### The one question for the owner

Allow `maven.minecraftforge.net` in claude.ai Settings > Capabilities > allowed domains, so cloud sessions can build the Forge side? (ran: it is blocked now.) ForgeGradle may need more hosts; if so the first Forge build will name them and I will report them, not work around them (inferred).

## Decision 2: translate the old code, or write new code from the ideas?

### Recommendation: write new code from the ideas, using the old code as the specification. Translate only small self-contained pieces.

Reasons:

1. The owner's goal is that normal 1.20.1 mods work next to BTW. That needs 1.20.1 shapes: registries, tags, data-driven recipes and loot, events. A line-by-line translation keeps the 1.6.4 shape, which is what the bridge approach does under another name (inferred).
2. BTW CE patches vanilla classes at runtime from patch files (read: BTW handover, "Key technical findings"). 1.20.1 has no equivalent of that, so those parts cannot be translated; they need mixins or events written fresh (inferred).
3. Much of BTW is data: recipes, loot, tags, language files, models. In 1.20.1 these are JSON. Scripts can generate them from the old data and agents can work on them in parallel, with little Java (inferred; capabilities doc layer 1).
4. The old code stays the reference for exact numbers and rules (growth chances, power rules, hunger, fat, gloom, trade tables). Pure-logic pieces such as those can be copied over and adapted.

Licences (needed before any code is copied):

- BTW CE: CC BY 4.0 (ran: Modrinth API; read: Modrinth page says source is under CC BY 4.0). Code and assets may be adapted with credit.
- BTWR Core (Fabric, 1.20.1 to 1.21.1): CC BY 4.0 (ran: Modrinth API). Reusable with credit.
- "Better Than Wolves [MODERN PORT]" (Forge 1.20.1): the listing page names no licence (read: ModDex page). Ask the author before copying code. Studying it is fine.
- Better Than Ocelots: licence (unknown).

Owner plans to message authors; do that before any of their code goes in. No public action is taken from this repo without the owner's yes.

## Not decided yet

- Size of BTW CE source in lines of code (unknown). First job after the owner's go: measure it, split it into features, estimate.
- Exact Forge and Fabric Loader/API versions to pin (Forge 47.4.x is read from the MooMods doc, not checked online).
