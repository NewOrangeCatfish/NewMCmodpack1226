# No shields, swords block

Thread "Replace shields with sword blocking", 2027-01-02. Tags: (ran) measured, (read) read from a file, (inferred) reasoning, (unknown) not checked.

## Owner's words
Remove all shields and add back sword blocking. Use Nightmare Mode's block damage, for the Tinkers sword too.

## The number
A blocked hit of d becomes (1 + d) / 2 before armor, and the held item loses 1 durability. Armor-bypassing damage is not blocked. This is BTW's rule (the 1.6.4 one). Nightmare Mode CE and M.E.A. do not change it (read: no blocking or player damage override in either source). The owner's recorder run has no hit on the player, so it says nothing (read).

## Changes
- Tinkers Sword and Cleaver (tag `tconstruct:modifiable/melee/sword`) block. Not the Dagger. A broken one does not.
- The off hand goes first when it has a job (block to place, food, drink, bow, Tinkers dagger). BTW has no off hand, so this is our own rule (inferred).
- A blocking sword or tool is now drawn raised in first person. Tinkers draws its own block for its swords; the Sword is lifted a little so it does not hide behind the hotbar, and the Cleaver is drawn smaller so its tip stays on screen.
- No shields: recipes off (vanilla shield and its banner recipe, Traveler's and Plate Shield, shield core, Tinkers' Blocking upgrade); a loot modifier takes shields out of every loot table; piglins and the wandering trader get no Battlesign; shields are not in the creative tabs; the two advancements that asked for one are adjusted. Shields given by command still work.
- The Dagger's Parrying upgrade stays: it is a short parry, not a shield (our pick).
- Fixed: vanilla's `Player.isBlocking` is true only for shields, so a raised sword never parried a Nightmare squid tentacle and a squid never knocked a raised sword out of a hand (BTW does).

## Checked
- GameTests without other mods, with Tinkers and with all real mods; JUnit; the `--check` tools (ran).
- Built jar starts to the title screen; built jar with Tinkers and Mantle: a Tinkers Sword and a vanilla iron sword are drawn raised, in first and third person (ran).
- Not played by a human: how blocking feels (unknown).

## A test fixed on the way
`iafDragonThatWantsToLandOverTheVoidFliesOn` failed once (lowest y=-7, it wanted above 0). Cause: after the rescue, Ice and Fire's flight AI can steer the flying dragon slowly down over the void (traced: 0.15 to 0.29 blocks per tick, ending at y=-4). The test now fails only below -64, where the void hurts. With the rescue switched off it still fails: lowest -1403 to -5458 (ran, 3 of 3).

## Left for others
- The `techtree/pack` side (bastion and barter loot that handed out the Battlesign) was done by the shortcuts thread and is merged.
- Tinkers' guide books and station screens may still mention shields (unknown).
