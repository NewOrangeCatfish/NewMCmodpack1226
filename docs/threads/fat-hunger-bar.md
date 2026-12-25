# Body fat on the hunger bar

The hunger bar now draws body fat as BTW CE does: a white outline round the drumsticks.

Rule (read: BTW CE 3.1.1 `InGameHud.drawFoodOverlay`, from the client patch): fat is the saturation (0 to 20), 2 points a drumstick in 8 steps,
`steps = (int) ((saturation + 0.124) * 4)`, rightmost drumstick first, a part drumstick is outlined from its right edge (rest + 1 pixel columns),
nothing while the Hunger effect (food poisoning) is on.

- Picture: the game's own white outlined food sprite (`icons.png` at 25,27), the one BTW uses. Taken from the player's resources; no image added.
- Code: `core/hud/FatBar` (rule), `client/FatBarHud` (drawn after the vanilla food bar).
- Sync: vanilla re-sends saturation only with a food or health change, and clients guess it when eating, so the server sends the steps in
  `StatusSync` (network protocol 5).

## Checks
- (ran) build with 630 unit tests, 1272 GameTests, the four `--check` tools, `boot_check.py`.
- (ran) real dev client: 3 outlined drumsticks after `/effect give @s saturation 1 5` with food full, a part outline with status words
  "Peckish" and "Fat", outline gone under food poisoning and after death and respawn. Test command added to the screenshot driver:
  `food <points> <saturation>`.
- (unknown) with other HUD mods that redraw the food bar.

## Not done
BTW draws food itself in finer steps (60 points, part drumsticks); ours still shows vanilla half drumsticks.
