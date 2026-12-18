package io.github.neworangecatfish.btcf.recipe;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.world.level.Level;

/**
 * World conditions that BTW attaches to some crafting recipes (difficulty parameters such as CanMakeEasyStoneTools).
 * The difficulty system registers the real values with {@link #register}. A parameter nobody registered counts as false,
 * which is the value BTW has in its default modes (data/player-systems.json).
 */
public final class RecipeConditions {
    private static final Map<String, Predicate<Level>> PARAMS = new ConcurrentHashMap<>();

    private RecipeConditions() {
    }

    public static void register(String parameter, Predicate<Level> value) {
        PARAMS.put(parameter, value);
    }

    public static boolean value(String parameter, Level level) {
        Predicate<Level> p = PARAMS.get(parameter);
        return p != null && p.test(level);
    }

    /** True when the parameter currently has the value the recipe requires. */
    public static boolean test(String parameter, boolean mustBe, Level level) {
        return value(parameter, level) == mustBe;
    }
}
