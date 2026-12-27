package io.github.neworangecatfish.oat.hiding.check;

import net.minecraft.core.BlockPos;

/** Mobs, items, chests and signs in the open and behind walls with windows, holes, glass and leaves. */
final class Walls {
    private final HidingCheck.Script script;

    Walls(HidingCheck.Script script) {
        this.script = script;
    }

    private static String still(String what, double x, double z, String extra) {
        return "summon " + what + " " + x + " -60 " + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Invulnerable:1b,"
                + "Rotation:[150f,0f]" + extra + "}";
    }

    void build() {
        script.calmWorld();
        script.command(
                // a wall with a glass window and a column of leaves at its end
                "fill -14 -60 6 -3 -55 6 minecraft:stone", "fill -9 -59 6 -8 -58 6 minecraft:glass",
                "fill -3 -60 6 -3 -58 6 minecraft:oak_leaves[persistent=true]",
                // a wall with a two block window and a one block hole
                "fill 3 -60 6 14 -55 6 minecraft:stone_bricks", "fill 7 -59 6 8 -59 6 minecraft:air", "setblock 12 -59 6 minecraft:air",
                // a closed room, a shelf of rock and a wall of slabs, which hides nothing
                "fill 17 -60 7 24 -55 14 minecraft:cobblestone hollow", "fill -6 -55 16 4 -55 22 minecraft:stone",
                "fill 26 -60 6 30 -57 6 minecraft:smooth_stone_slab");
        String[] kinds = {"cow", "pig", "sheep", "villager", "zombie", "skeleton", "creeper", "spider", "enderman", "chicken",
                "iron_golem", "armor_stand", "witch", "wolf"};
        int n = 0;
        for (double x = -13; x <= 14; x += 1.8) {
            script.command(still(kinds[n++ % kinds.length], x, 9.5, ""));
            script.command(still(kinds[n++ % kinds.length], x + 0.5, 12.5, ""));
        }
        script.command(still("slime", 20.5, 10.5, ",Size:3"), still("magma_cube", 22.5, 12.5, ",Size:2"),
                still("cow", 19.5, 12.5, ""), still("zombie", 18.5, 9.5, ",IsBaby:1b"), still("pig", 28.5, 9.5, ""),
                still("cow", 0.5, 8.5, ""), still("sheep", 1.5, 11.5, ""), still("pig", -1.5, 15.5, ""),
                "summon item -6.5 -60 8.5 {Item:{id:\"minecraft:diamond\",Count:40b},Age:-32768,PickupDelay:32767}",
                "summon item 5.5 -60 8.5 {Item:{id:\"minecraft:stone\",Count:40b},Age:-32768,PickupDelay:32767}",
                "summon item 1.5 -60 6.5 {Item:{id:\"minecraft:bread\",Count:1b},Age:-32768,PickupDelay:32767}",
                "summon painting -5 -58 7 {facing:2b,variant:\"minecraft:pool\"}",
                "setblock -12 -60 8 minecraft:chest[facing=north]", "setblock -10 -60 8 minecraft:ender_chest[facing=north]",
                "setblock -5 -60 8 minecraft:oak_sign{front_text:{messages:['\"seen?\"','\"\"','\"\"','\"\"']}}",
                "setblock -1 -60 9 minecraft:chest[facing=north]", "setblock 2 -60 9 minecraft:oak_sign{front_text:{messages:['\"open\"','\"\"','\"\"','\"\"']}}",
                "setblock 4 -60 8 minecraft:red_banner", "setblock 6 -60 8 minecraft:skeleton_skull", "setblock 9 -60 8 minecraft:shulker_box",
                "setblock 11 -60 8 minecraft:enchanting_table", "setblock 13 -60 8 minecraft:chest[facing=north]",
                "setblock 19 -60 9 minecraft:chest[facing=north]", "setblock 7 -59 7 minecraft:player_head", "setblock 12 -60 8 minecraft:lectern");
        script.pause(100);
        script.then(() -> script.still = true);
        script.pause(10);

        Scenes.Compare compare = new Scenes.Compare(script);
        compare.at("front", 0.5, -60, 0.5, 0, 8);
        compare.at("glass window", -8, -60, 2, 0, 0);
        compare.at("through the slit", 7.5, -60, 3, 0, 0);
        compare.at("eye at the hole", 12.5, -60.12, 5.4, 0, 0);
        compare.at("along behind the wall", -18, -59, 10, -90, 8);
        compare.at("from above", 0.5, -50, -5, 0, 32);
        compare.at("from the back", 0.5, -58, 26, 180, 8);
        compare.at("closed room from outside", 20.5, -60, 0.5, 0, 0);
        compare.at("inside the closed room", 18.2, -60, 13.4, -135, 5);
        compare.at("at the end of the wall", -2.2, -60, 4.6, 40, 5);
        compare.at("slab wall", 28, -60, 1, 0, 5);
        compare.walk("walking past", Scenes.line(-17, -60, 3, 27, -60, 3, 0.3, 0, 5));
        compare.walk("close past the end of the wall", Scenes.line(-7, -60, 5.4, 4, -60, 5.4, 0.12, 25, 0));
        compare.walk("sprinting past the hole", Scenes.line(9, -60, 4.8, 16, -60, 4.8, 0.36, 0, 0));
        compare.walk("rising over the wall", Scenes.line(-6, -61 + 1, 1, -6, -50, 1, 0.3, 0, 20));
        compare.walk("fast flight", Scenes.line(-30, -58, 0, 40, -58, 0, 1.8, 0, 8));
        Scenes.openHole(script, compare, "hole in the first wall", new BlockPos(-6, -59, 6), -6, -60, 2, 0, 5);
        Scenes.openHole(script, compare, "hole in the closed room", new BlockPos(20, -59, 7), 20.5, -60, 2, 0, 0);
        compare.summary();
    }
}
