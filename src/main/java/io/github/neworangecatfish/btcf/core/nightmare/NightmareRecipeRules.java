package io.github.neworangecatfish.btcf.core.nightmare;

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

    /** BTW recipes that Nightmare Mode replaces with a Nightmare-only recipe of its own. */
    public static final Set<String> HIDDEN_IN_NIGHTMARE = Set.of(
            // BTW: one iron nugget and one flint. Nightmare: nightmare_flint_and_steel (2 flint, 3 nuggets).
            "btcf:crafting/shapeless/0282_flint_and_steel",
            // Nightmare: nightmare_ender_chest (needs a Blood Chest).
            "minecraft:ender_chest");

    private NightmareRecipeRules() {}

    public static boolean nightmareOnly(String namespace, String path) {
        return namespace.equals("btcf") && path.startsWith(ONLY_PREFIX);
    }

    /** True when the recipe exists while Nightmare Mode is {@code nightmare}. */
    public static boolean visible(String namespace, String path, boolean nightmare) {
        if (nightmareOnly(namespace, path)) {
            return nightmare;
        }
        if (HIDDEN_IN_NIGHTMARE.contains(namespace + ":" + path)) {
            return !nightmare;
        }
        return true;
    }
}
