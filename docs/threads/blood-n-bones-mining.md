# Blood N Bones pickaxe levels, and how to bring them into BTCF

Research and plan only. Nothing in the game changed. The plan changes tech tree gates, so it waits for the owner's OK.

Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## What was read

- The pack: CurseForge "Blood N Bones" (now titled "Blood N Bones Classic"), version 1.1.5, Minecraft 1.6.4, file `BloodNBones-1.1.5-1.6.4.zip`, file id 2235105. (read)
- The mining rules come from the mod `tictweaks-1.6.4-1.0.3` inside the pack (a fork of Iguana Tweaks for Tinkers' Construct) and its configs in `config/TiC Tweaks/`. (read)
- `config/IguanaTweaksTConstruct.cfg` is also in the zip, but no mod in the 1.1.5 file list reads it. It is a leftover. (inferred)
- Nothing from the pack is committed here. Only names and numbers.

## How Blood N Bones does it

1. **A new pickaxe starts one rung low.** A head from copper or better mines only what the rung below mines. Flint and stone are not affected. (read: code shifts every block level above 1 up by one)
2. **You earn the rung with a boost. One boost per pickaxe.** Either way works:
   - Use the pickaxe enough (`levelingPickaxeBoost`, 50 percent setting). By the mod's formula a copper pickaxe needs about 200 points and an iron one about 365. One block being one point is (inferred).
   - Put a mob head on it. Each head only works up to a certain rung.
3. **Heads are rare.** 1 percent base drop chance, plus 3 percent per Beheading level. (read: config)
4. **Diamonds do not raise the rung** (`diamondPickaxeBoost=false`). (read)
5. **No vanilla pickaxes** (`allowAllTools=false`). (read)

### The ladder

| Pickaxe head | New, it mines | Boosted, it mines |
| --- | --- | --- |
| Flint | coal, copper, aluminium | no boost |
| Copper | coal, copper, aluminium | iron |
| Iron or bronze | iron | gold, tin |
| Steel and the other rung 4 metals | gold, tin | diamond, redstone, lapis, emerald, obsidian, netherrack, quartz |
| Rung 5 to 11 metals (Metallurgy) | one rung at a time | up to End stone and Ender metals |

### Heads (which rung each can boost you to)

| Head | Boosts up to |
| --- | --- |
| Skeleton, zombie | iron ore |
| Creeper, or an emerald | gold and tin |
| Blaze, zombie pigman | diamond |
| Wither skeleton | rung 5 (ardite) |
| Enderman | rung 6 (cobalt) |
| Nether star | rung 7 |

## BTCF today

- Four Tinkers rungs: stone, iron, diamond, netherite, plus BTW's soulforged steel. (read)
- Gold, redstone, diamond and emerald ore all need only an iron pickaxe. Iron ore needs stone. (read: `tools/gen_strata_data.py`)
- Ways to skip rungs today:
  - A **seared stone** head is iron rung, and it comes from seared bricks before the Nether. (read: Tinkers head stats; the pre-Nether part is from `docs/MODPACK_TECH_TREE.md`)
  - A **copper** head is iron rung (cast only). (read)
  - An **amethyst bronze** head is diamond rung, made from copper and amethyst with no iron and no diamond. (read: alloy recipe) Whether it can be alloyed and cast before the Nether is (unknown).
  - The **diamond** and **emerald** upgrades raise the rung. (read)

## Plan: "climb and boost" (recommended)

### Rules

1. Add one rung, copper, between stone and iron (a Forge tier, like soulforged steel is now).
2. Every pickaxe and hammer with a copper or better head mines one rung lower until boosted.
3. One boost per tool: use it enough, or add a mob head.
4. Nothing else changes: axes, shovels, swords, ore drop amounts, soulforged steel.

One side effect to know about: other blocks that need an iron pickaxe today, such as the deepest stone layer (`deep_strata_stone`), would also stop a new iron pickaxe until it is boosted. Sandstone, which needs a diamond pickaxe today, would stop a new diamond one the same way. (read: `needs_iron_tool.json`, `needs_diamond_tool.json`)

### The BTCF ladder

| Pickaxe head | New, it mines | Boosted, it mines | Head that boosts |
| --- | --- | --- | --- |
| Flint, stone | stone, coal, copper, lapis | no boost | |
| Copper | same as stone | iron | skeleton or zombie |
| Iron | iron | gold, redstone | creeper |
| Diamond rung (amethyst bronze, cobalt, steel, and so on) | gold, redstone | diamond, emerald, obsidian | blaze or zombified piglin |
| Netherite rung (manyullyn, hepatizon, and so on) | diamond, emerald, obsidian | ancient debris | wither skeleton |
| Soulforged steel | everything, as today | no boost | |

The starting numbers for boost by use are Blood N Bones' (about 200 blocks for copper, 365 for iron). Numbers for diamond and netherite rungs are to be set from the same formula and tuned in a playtest. (inferred)

### Things that break if they are not changed at the same time

1. **Deadlock.** Iron ore would need a copper pickaxe. A copper head must be cast, casting needs the melter, and the melter needs an iron ingot. Fix: the melter takes a copper ingot instead. (read: `docs/MODPACK_TECH_TREE.md`)
2. **Seared stone head** would mine iron ore without boosting anything. Fix: make it copper rung.
3. **Amethyst bronze** would skip the iron pickaxe. Fix: amethyst drops shards only to an iron rung pickaxe.
4. **Diamond and emerald upgrades** would skip the boost. Fix: they stop raising the rung and keep their other bonuses.
5. **Skeleton and zombie heads** almost never drop in plain 1.20. Fix: give them Blood N Bones' drop chance (1 percent, plus 3 per Beheading level). Tinkers' Severing already gives the other heads. (read: Tinkers severing recipes)
6. Found vanilla pickaxes keep their vanilla rung. They are rare loot. Default: leave them.

### Work

- Java: one new tier, one Tinkers modifier (lower until boosted, count blocks), head boost recipes, head drops, tooltip line "needs a boost".
- Data: block tags, head material tiers, melter recipe, amethyst loot.
- Tests: GameTests with real Tinkers for each rung, and `tools/check_obtainable.py` rules for the new gates so a deadlock fails the run.
- Without Tinkers installed, BTCF's own tools stay as they are today. (inferred)

## Other options

| Option | What it is | Why not first choice |
| --- | --- | --- |
| Copper rung only | Iron ore needs a copper pickaxe, no boosting | Small change, but loses most of the feel |
| Heads only | As the plan, but use never boosts | A 1 percent drop can stall a run for hours |
| Leave it | Four rungs as today | No climb |

## Not checked

- Nothing was run. No game was started with the pack or with these changes. (unknown)
- Rungs 5 and up of Blood N Bones need Metallurgy, which BTCF does not have, so they are not carried over.
- Whether Create or Mekanism can mine past these gates (Create drills, Mekanism's disassembler and Meka-Tool). (unknown)

## Built (2027-01-02, owner approved)

Owner's answers: stone in 3 hits; copper heads cast only; bucket, saw, cauldron, iron chisel and hemp take bronze; hammers dig 3x3 on BTW stone and iron ore; blood pickaxe unchanged; soulforged steel pickaxe takes an adamantium head; more ancient debris.

The 12 rungs: flint or stone, copper, bronze, iron, deep iron, steel, cobalt, mithril, manyullyn, netherite, adamantium, soulforged steel. The ladder is on only with Tinkers' Construct installed.

- Tiers: `ladder/LadderTiers`. Locked ores: block tags in the data pack `src/main/resources/btcf_ladder` (`btcf:ladder_gated` lists every block a weak hit leaves standing).
- New ores: tin, deep iron, manganese, mithril, ardite, adamantium, plus extra ancient debris. Mekanism's tin generation is switched off.
- Tinkers data is written by `tools/gen_ladder_tinkers.py <tconstruct jar>`, the rest by `tools/gen_ladder.py`.
- Hammers and after-break traits now work on the stone and ore BTCF breaks itself (`tinkers/TinkersAfterBreak`).

Tests (ran): 1330 GameTests pass alone, with Tinkers, and with all four mods; JUnit passes; the four `--check` tools pass; a real client with Tinkers reaches the title screen. Nothing was played by hand.

Not in this change (own threads): closing the shortcuts (loot picks, Create drill, geodes, bastion loot and others) and showing players which pickaxe a block needs. Until the shortcut fixes are in, steps can be skipped.

## Full climb check (2027-01-02)

(ran) All GameTests pass, 1388 with Create, Mekanism, Tinkers and Ice and Fire, 1388 without; JUnit and the generator checks pass; obtainability shows no new gap.

Passed:
- (ran) `LadderClimbGameTests`: each pick head from copper to the soulforged ingredient is made from ore mined with the pick before it, in a real melter, alloyer and casting table.
- (ran) Each of the Tinkers picks takes its own rung's ores and not the next one's.

Broken and fixed:
- (ran) The Tinkers adamantium pick could not mine Nightmare steel ore before the Wither (`SteelOreBlock` asked for a vanilla-style tier).
- (ran) Zombies and iron golems in a smeltery, and melted zombie heads, gave iron before the bronze pickaxe.
- (ran) Nether ichor geodes grew cobalt crystals, minable with any pick.
- (ran) A farmland test failed by chance when weeds sprouted at night (test fault, not a game fault).

Owner's answers (2027-01-02), after the check:
- Mekanism's steel keeps counting as Tinkers steel. The bronze bucket stays.
- (ran) The Digital Miner leaves ladder ores: block tag `btcf:ladder_ores` is in `mekanism:miner_blacklist` (ladder pack). It still digs rock and the other ores around them. `LadderMinerGameTests` runs a real miner: it takes none of the 30 ladder ores, and took all of them with the tag emptied. A tooltip on the miner and a one-time chat line on first opening it say why (neither seen on screen).

Notes:
- (ran) An iron chisel made from bronze nuggets also takes iron ore. It needs bronze, so no step is skipped.
- (inferred) Iron gear that cannot be melted back strands nobody: ore does not run out and picks can be repaired.
- (read) `check_obtainable.py` counts Foundry by-products although the Foundry is off. Counting them correctly lists cinderslime, ichor and molten nickel items as unobtainable; not changed here.

Not tested: nothing was played by hand; how the climb feels (time per step) needs a playtest.
