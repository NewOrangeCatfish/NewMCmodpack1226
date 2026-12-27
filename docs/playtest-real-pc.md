## Sound and movement (the cloud machine has neither ears nor hands)

The game was told to play these sounds in the cloud; how they sound is unchecked.

1. **Machines and animals.** Milk a cow, run a saw and a mill stone (also jammed), light a mining charge, walk up to an
   infernal enchanter.
2. **Scares and weather.** A Glitch Creeper's buzz. In Dark Stormy Night, thunder is only heard from a strike within about
   80 blocks.
3. **Movement.** Ride a platform down and up: no rubber-banding or kick on a server with lag.

## Only a real PC can tell (OAT, speed and respawning)

The cloud machine has no graphics card, so none of this is measured. The playtest pack installs OAT next to btcf. Switches
are lines in `config/oat.properties`; restart the game after a change.

1. **F3 screenshot.** Stand in a normal world for a minute, press F3 and send a screenshot (it shows frame rate, graphics
   card and memory; OAT adds two lines on the right). Take a second one next to a big Create base. Send them in chat; never
   add them to this repo.
2. **Meter.** F8 shows it. Shift+F8 records one minute into `oat-reports/` in the game folder: record one in a normal
   night, one flying, one in your base.
3. **Items on belts and depots.** Stand still in front of full belts and compare frame rate with
   `drawing.itemquads=false` and `drawing.itemsort=false`, then both `true`.
4. **Drawing.** Water, lava, fire and portals still move, also after flying far and back. Nothing pops in late. The mouse
   feels the same with `drawing.frames` on and off.
5. **Hiding.** Walk around walls: no mob, chest or machine appears late or stays missing (`/oathiding` shows how many are
   skipped). A Create base, a Tinkers smeltery and a Mekanism multiblock look complete.
6. **Mobs.** A normal night feels full (up to 100 around you) and a Blood Moon fuller (up to 130). Does it lag? Mobs far
   away behave normally.
7. **Start time and memory.** Compare the time to the title screen and the memory on F3 with and without OAT's jar.
8. **Respawn wait.** Die and click Respawn at once. You may stay on the death screen for a few seconds; the game must not
   freeze, and you then appear in a new random place. Die a few times: the places differ. If you can, also try it with a
   second player.
