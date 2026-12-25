# Bug hunt 4: the new content in a running game (2026-12-25)

Dev client with Create, Mekanism, Tinkers and Ice and Fire, world with Nightmare on, driven by commands.

## Fixed
- (ran) The Awakened Star was destroyed by the Awakened Wither's last skulls. The Awakened Star, Star of the Blood God and
  Wither Soul now survive explosions, as the Nether Star does (`item/BossTrophyItem`).
- (ran) The mill stone and the brick oven lost their progress when the world or chunk was left, and the oven got its
  burned fuel back: they changed their state without marking the chunk for saving. Tests failed before, pass now; the
  oven was also checked across a reload in the client.

## Played, no fault found
- (ran) Portal Core ritual with a reload in the middle, rift into the Underworld, reload there, sanity, Lucid Fruit and
  hearts, Awakened Wither with death, respawn and return, Void Squid.
- (ran) Mekanism ores in new terrain, Reaction Chamber wood gasification, fission reactor forming.
- (ran) Mill stone on a Create creative motor, Storm Capacitor (strikes, reload, taking charges), the three dragon blades.

## Seen once, not reproduced
- (ran) The client crashed the first time the Mekanism fission reactor screen was opened
  (`GuiFissionReactor.containerTick`, `heatGraph` null). Six later opens worked. The screen is Mekanism's; btcf has no
  hook on it. Cause unknown.

## Noticed, not changed
- (read) With Ice and Fire's Jupiter library installed, `config/btcf-create.toml` was once rewritten with one of its two
  keys and once failed to load as "defined twice". Forge puts the default back. The world's `btcf-server.toml` was fine.
  Cause not confirmed (inferred).

## Not tested
Sound, bosses fought by hand, turbine, fusion, a fission reactor burning fuel, the grout to iron pickaxe route by hand
(it has a server test).
