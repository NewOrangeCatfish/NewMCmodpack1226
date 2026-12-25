package io.github.neworangecatfish.btcf.core.create;

/**
 * Create writes its own saw recipes for every wood it finds while the game loads: log to stripped log, stripped log to
 * six planks, and one plank to a stair, slab, door, trapdoor and so on. The Create saw stands in for the BTW saw here
 * (which cuts a log into four planks, bark and dust, and a plank into sidings), and a saw with several recipes for one
 * input cycles through them, so those generated recipes are left out for vanilla's and this mod's woods. Other mods'
 * woods keep theirs.
 */
public final class CreateWoodCutting {
    private static final String GENERATED = "cutting/runtime_generated/";

    private CreateWoodCutting() {}

    public static boolean replaced(String namespace, String path) {
        if (!namespace.equals("create")) {
            return false;
        }
        if (path.equals("cutting/bamboo_planks")) {
            return true; // the one wooden saw recipe Create ships as data: a plank into bamboo mosaic
        }
        return path.startsWith(GENERATED) && (path.contains("compat/minecraft/") || path.contains("compat/btcf/"));
    }
}
