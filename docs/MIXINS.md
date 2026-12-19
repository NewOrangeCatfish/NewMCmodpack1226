# Mixins in this mod

Set up in the cooking thread (round 3). Evidence tags: (ran) measured, (read) read from a file, (unknown) not checked.

## What exists
- `src/main/resources/btcf.mixins.json` lists the mixin classes in `io.github.neworangecatfish.btcf.mixin`. New mixin: add the class, add its name to `mixins` (or `client` for client only classes).
- Dev runs get the config from the program argument `-mixin.config=btcf.mixins.json` (`build.gradle`, `runs.configureEach`). The built jar gets it from the manifest attribute `MixinConfigs` (jar task). `[[mixins]]` in mods.toml does NOT work on Forge 1.20.1 (ran: the config was never loaded until the argument was added).
- Mixin 0.8.5 comes with Forge (already on the compile classpath, nothing to add). `injectors.defaultRequire` is 1, so a mixin that cannot find its target fails loudly at start (ran: GameTest server boots with the mixin applied).
- First mixin: `AbstractCookingRecipeMixin` lifts vanilla smelting recipes from 200 to 400 ticks (BTW `400 << 0`). Checked by GameTest `vanillaFurnaceRecipesTake400Ticks`, which also checks this mod's recipes: unfired bricks 1600 (`400 << 2`), ore chunks 3200 (`400 << 3`). (ran)

## Method-target mixins and the refmap (round 4)
- The Mixin annotation processor (`annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'`, from the Forge maven) writes `btcf.refmap.json` at compile time. `renamer.enableMixinRefmaps` in `build.gradle` turns the Mojang names in it into SRG names when the jar is renamed. The renamed jar (`build/libs/btcf-<version>.jar`) then holds the refmap and `btcf.mixins.json` points to it. (ran) Example from the built jar: `SmeltingRecipeCanaryMixin getToastSymbol -> Lnet/minecraft/world/item/crafting/SmeltingRecipe;m_8042_()...`.
- In dev runs the refmap is not on the class path and Mixin logs one harmless warning; Mojang names resolve there (ran).
- `SmeltingRecipeCanaryMixin` is a method-target mixin that changes nothing. Keep it: it is the canary for this setup.
- `./gradlew build` runs `verifyMixinJar` (part of `check`): the renamed jar must have the `MixinConfigs` manifest entry, the mixin config, every listed mixin class and a refmap with only SRG entries including the canary. A broken refmap name made it fail (ran). There is no GitHub workflow in this repo; the build task is the check.
- Not checked: starting the production jar in a real Forge server (that needs the Minecraft EULA). The refmap content is the evidence that SRG remapping works. (inferred for the rest)
- Do not hand-write SRG names in `@Inject(method = ...)`; write the Mojang name and let the processor and the renamer do it.

## Rules for new mixins
- Constructor targets (`<init>`) need no refmap entry and work everywhere.
- Prefer a Forge event or a registry hook over a mixin when one exists.
- Keep handlers `private static` when injecting into a constructor `HEAD`.
- Read the BTW source as the spec, but write the mixin new (decision 2).
