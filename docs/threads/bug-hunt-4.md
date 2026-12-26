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

## Second round (2026-12-26)

Fixed:
- (ran) After a portal the client forgot the player's statuses for up to ten seconds (no status words, sprint, swim and
  climb limits off), because they are only sent when they change. They are sent again after a dimension change.

Played, no fault found:
- (ran) The new fat limits: walking speed, no climbing when Obese.
- (ran) Grout in the brick oven; Tinkers heater, melter (reload mid-melt), faucet and casting table to an iron pickaxe
  head.
- (ran) Turntable and mill stone on Create motors and the hopper under Create, across a reload; a small turbine forms
  and its screen opens.
- (read) The kiln, cauldron, crucible, loom, campfire and drying brick lose at most two seconds on leaving, and no items.

The fission reactor screen crash: opened in four fresh starts with every exception logged, and no repeat (one crash in
about a dozen openings in all). The NullPointerException means the screen's setup stopped part way; Forge swallows that
error. (read) None of btcf's screen hooks run for that screen during setup, and no loaded mod cancels it there.

Not tested: fusion (Mekanism's own, fixed large build), a turbine with blades and steam, overstress by hand (server
tests cover the stress numbers), the fat limits in water.

