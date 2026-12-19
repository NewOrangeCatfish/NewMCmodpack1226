package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import net.minecraft.world.level.Level;

/** Difficulty switches the farming code asks for (BTW DifficultyParam names, values in difficulty_modes.json). */
public final class FarmRules {
    private FarmRules() {}

    /** The value of a boolean difficulty parameter in the world's current mode; false when unknown or on the client. */
    public static boolean flag(Level level, String param) {
        if (level == null || level.getServer() == null) return false;
        DifficultyMode mode = DifficultyData.current(level.getServer());
        return mode.has(param) && mode.getBool(param);
    }
}
