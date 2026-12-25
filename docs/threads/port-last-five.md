# Port the last five missing features (2026-12-19)

Closes the 5 `missing` rows of `docs/GAPS.md`. Evidence tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

| Row | Result | Where |
|---|---|---|
| `ShovelItemStone` | ported-differently. Owner: a stone shovel is a normal shovel, BTW's "stone shovel digs only clay" rule is not ported. Clay: any shovel gives 4 clay balls (fortune like ore, silk touch keeps the block), a bare hand or any other wrong tool gives 1 clay pile and 4 dirt piles (BTW `ClayBlock.dropComponentItemsOnBadBreak`, piles mode). | `tools/gen_vanilla_block_rules.py` (rule `minecraft:clay`), `loot_tables/blocks/clay.json`, `gametest/ClayGameTests` |
| `ModernBatModel` | ported-differently. BTW backports the modern bat model to 1.6.4, vanilla 1.20.1 already has it. Nothing to port (read). | `audit_features.py` PORTED_AS |
| `ArcaneVesselXPTexture` | needs-playtest. BTW texture `dragon_vessel_xp.png` copied (CC BY 4.0, `docs/assets-register.tsv`). The pulse (red channel 0.25 to 1.0 over 360 ticks, green and blue 0) is a vertex colour, so no animated texture class is needed. The vessel block model is hollow now so the fill shows. | `endgame/client/VesselXpRenderer`, `models/block/dragon_vessel.json` |
| `PlayerModel` | needs-playtest. Torso x and z scale per fat level (1.125/1.625, 1.25/2.25, 1.375/2.875, 1.5/3.5). | `core/status/FatScale`, `mixin/HumanoidModelFatMixin`, `client/ClientFat`, `BtcfNetwork.FatSync` |
| `PlayerArmorModel` | needs-playtest. Armor factors 1.0625/1.4, 1.125/1.8, 1.1875/2.2, 1.25/2.6; the vanilla armor layer copies the body scale from the player model, the mixin replaces it right after the copy. | `mixin/HumanoidArmorLayerFatMixin` |

## Facts for later threads
- Fat level is synced by `BtcfNetwork.FatSync` (id 2) to the player and everyone tracking them: on change, every 200 ticks, and on `PlayerEvent.StartTracking`. Before this only the owner got the status ladder.
- Client mixins that mention client classes must be added to `DIST_EXECUTOR_SITES` in `SideSeparationTest` and to the `client` list of `btcf.mixins.json`.
- The mixin refmap in the built jar has SRG entries for both new mixins (ran: `verifyMixinJar`). The mixins were never applied in a real client (unknown); the GameTest server does not load client mixins.
- Not done on purpose: arms and legs of a fat player stay normal (as in BTW); first-person hand is unchanged; the vessel XP box has no dragon-xp colour variant.
- The clay hand drop follows BTW (1 clay pile plus 4 dirt piles). If the owner wants exactly "1 clay" with nothing else, delete the dirt pile entry in the `minecraft:clay` rule and rerun `python3 -I tools/gen_vanilla_block_rules.py`.
