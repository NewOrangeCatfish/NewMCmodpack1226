package io.github.neworangecatfish.btcf.core.nightmare;

import java.util.HashSet;
import java.util.Set;

/**
 * Which data recipes exist in which world. Recipes are read before the server config is, so a recipe file cannot
 * ask "is Nightmare on?"; instead every recipe is loaded and {@code nightmare.NightmareRecipeSwap} hides the ones that do
 * not belong to the current mode. This class holds the rule, with no Minecraft types, so JUnit can test it.
 * <ul>
 *   <li>A recipe in namespace {@code btcf} whose path starts with {@value #ONLY_PREFIX} exists only while Nightmare is on.</li>
 *   <li>A recipe in {@link #HIDDEN_IN_NIGHTMARE} (a plain BTW recipe that Nightmare replaces) exists only while it is off.</li>
 * </ul>
 */
public final class NightmareRecipeRules {
    /** Path prefix of a Nightmare-only recipe, e.g. {@code btcf:nightmare_blood_ingot}. */
    public static final String ONLY_PREFIX = "nightmare_";

    /**
     * BTW recipes that Nightmare Mode takes away or replaces with a Nightmare-only one (NMInitializer of Nightmare Mode CE 1.1.6, MIT).
     * One string per recipe folder; the names are those under {@code data/btcf/recipes/}.
     */
    public static final Set<String> HIDDEN_IN_NIGHTMARE = hidden(
            "stoked_crucible",
            "0000_gold_ingot 0001_gold_nugget 0002_gold_nugget 0003_gold_nugget 0004_gold_nugget " +
            "0005_gold_nugget 0006_gold_nugget 0007_gold_nugget 0008_gold_nugget 0009_gold_nugget " +
            "0014_gold_nugget 0015_gold_nugget 0016_gold_nugget 0017_gold_nugget 0018_gold_nugget " +
            "0019_gold_nugget 0020_gold_ingot 0024_iron_nugget 0039_iron_nugget 0040_iron_nugget " +
            "0041_iron_nugget 0042_iron_nugget 0073_iron_nugget 0111_emerald_pile 0112_diamond_pile " +
            "0113_glass 0082_diamond_ingot 0083_diamond_ingot 0084_diamond_ingot 0085_diamond_ingot",
            "cauldron",
            "0094_blood_wood_sapling 0095_loose_dirt 0111_hearty_stew",
            "soulforge",
            "0059_canvas 0061_mail 0062_mail",
            "piston_packing",
            "0038_creeper_oyster_block 0039_spider_eye_block",
            "crafting/shaped",
            "0090_hamper 0109_wool_helmet 0110_wool_chest 0111_wool_leggings 0112_wool_leggings 0185_barrel " +
            "0193_loom 0194_gear 0271_diamond_helmet 0272_diamond_chestplate 0273_diamond_leggings 0274_diamond_boots 0198_sail 0211_dynamite 0253_bookshelf 0254_chest 0260_tnt 0297_map 0302_golden_carrot",
            "crafting/shapeless",
            "0007_creeper_oysters 0008_creeper_oysters 0010_spider_eye 0011_spider_eye 0017_bow_drill " +
            "0123_fishing_rod 0152_bread_dough 0189_tasty_sandwich 0190_tasty_sandwich 0191_tasty_sandwich 0281_gunpowder " +
            "0288_sinew_extracting_beef 0289_sinew_extracting_wolf 0290_book",
            "mill_stone",
            "0017_ground_netherrack");

    /**
     * Recipes that exist only when a tech tree pack is loaded and are hidden like the ones above: the Create twin of the BTW
     * netherrack grinding (nightmare_ground_netherrack is turned into its own Create recipe).
     */
    public static final Set<String> HIDDEN_PACK_TWINS = Set.of("btcf_techtree:create/millstone/0017_ground_netherrack");

    /** Pairs of a folder and its space-separated recipe names. Three single recipes are added as well. */
    private static Set<String> hidden(String... folders) {
        Set<String> out = new HashSet<>();
        // BTW: one iron nugget and one flint. Nightmare: nightmare_flint_and_steel (2 flint, 3 nuggets).
        out.add("btcf:crafting/shapeless/0282_flint_and_steel");
        // Nightmare: nightmare_ender_chest (needs a Blood Chest), nightmare_golden_apple (8 nuggets; vanilla's 8 ingots make the enchanted one).
        out.add("minecraft:ender_chest");
        out.add("minecraft:golden_apple");
        for (int i = 0; i < folders.length; i += 2) {
            for (String name : folders[i + 1].split(" ")) {
                out.add("btcf:" + folders[i] + "/" + name);
            }
        }
        return Set.copyOf(out);
    }

    private NightmareRecipeRules() {}

    public static boolean nightmareOnly(String namespace, String path) {
        return namespace.equals("btcf") && path.startsWith(ONLY_PREFIX);
    }

    /** True when the recipe exists while Nightmare Mode is {@code nightmare}. */
    public static boolean visible(String namespace, String path, boolean nightmare) {
        if (nightmareOnly(namespace, path)) {
            return nightmare;
        }
        if (HIDDEN_IN_NIGHTMARE.contains(namespace + ":" + path) || HIDDEN_PACK_TWINS.contains(namespace + ":" + path)) {
            return !nightmare;
        }
        return true;
    }
}
