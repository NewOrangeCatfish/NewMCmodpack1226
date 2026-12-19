# Mixins in this mod

Set up in the cooking thread (round 3). Evidence tags: (ran) measured, (read) read from a file, (unknown) not checked.

## What exists
- `src/main/resources/btcf.mixins.json` lists the mixin classes in `io.github.neworangecatfish.btcf.mixin`. New mixin: add the class, add its name to `mixins` (or `client` for client only classes).
- Dev runs get the config from the program argument `-mixin.config=btcf.mixins.json` (`build.gradle`, `runs.configureEach`). The built jar gets it from the manifest attribute `MixinConfigs` (jar task). `[[mixins]]` in mods.toml does NOT work on Forge 1.20.1 (ran: the config was never loaded until the argument was added).
- Mixin 0.8.5 comes with Forge (already on the compile classpath, nothing to add). `injectors.defaultRequire` is 1, so a mixin that cannot find its target fails loudly at start (ran: GameTest server boots with the mixin applied).
- First mixin: `AbstractCookingRecipeMixin` lifts vanilla smelting recipes from 200 to 400 ticks (BTW `400 << 0`). Checked by GameTest `vanillaFurnaceRecipesTake400Ticks`, which also checks this mod's recipes: unfired bricks 1600 (`400 << 2`), ore chunks 3200 (`400 << 3`). (ran)

## Rules for new mixins
- No refmap and no annotation processor are set up (the Sponge maven is not reachable from the cloud workspace and the processor is unverified). Constructor targets (`<init>`) work everywhere. Method targets by Mojang name worked in the dev GameTest run (ran, probe mixin on `SmeltingRecipe#getToastSymbol`, then removed). Whether the same names resolve in the production jar is (unknown): the jar uses SRG names at runtime. Before shipping a mixin with a method target, test the built jar on a server, or add the refmap generation and write that down here.
- Prefer a Forge event or a registry hook over a mixin when one exists.
- Keep handlers `private static` when injecting into a constructor `HEAD`.
- Read the BTW source as the spec, but write the mixin new (decision 2).
