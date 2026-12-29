# Trial dragons tougher per player (2026-12-29)

Owner's choice: double for each player after the first, late joiners included. XP rule unchanged (dead = no XP).
Rule and config: docs/END_FIGHT.md section 16.

- Before: +50% of base health per extra player, counted once when the dragons appeared (1x, 1.5x, 2x). (read)
- Now: damage taken and crystal healing are divided by 2^(players-1), so the count can rise mid-fight and pass the
  game's 1024 health cap. Players are counted by UUID per attempt, saved with the world.
- Config `endfight.toughness-per-player` (2.0) replaces `per-player-scale`; a new key, so old config files get 2.0.
- (ran) build; 1325 GameTests; 1325 with REAL_MODS=iaf, where a hit of 40 takes 40 from each real dragon with one
  player and 10 with three; the four `--check` tools.
- (unknown) not fought by hand; no real-client run for this change.
