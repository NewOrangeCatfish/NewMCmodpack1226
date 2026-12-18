package io.github.neworangecatfish.btcf.difficulty;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.recipe.RecipeConditions;

/**
 * Registers every boolean difficulty parameter (CanMakeEasyStoneTools, CanCraftTorchesFromCoal, ...) as a
 * recipe condition, so conditional recipes follow the world's difficulty mode. On a client (no server) the
 * default mode answers.
 */
public final class DifficultyRecipeConditions {
    public static void registerAll() {
        DifficultyMode std = DifficultyModes.get().defaultMode();
        for (String name : std.booleanParamNames()) {
            RecipeConditions.register(name, level -> DifficultyData.current(level.getServer()).getBool(name));
        }
    }

    private DifficultyRecipeConditions() {}
}
