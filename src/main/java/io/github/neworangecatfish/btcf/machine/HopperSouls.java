package io.github.neworangecatfish.btcf.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Hook for "possession", the effect souls have when a soul-sand hopper spends them (BTW: it possesses creatures near the
 * hopper). The effect itself belongs to the mobs port; this package only counts souls and calls the hook.
 */
public final class HopperSouls {
    private HopperSouls() {
    }

    @FunctionalInterface
    public interface Possession {
        /** Possess up to {@code creatures} creatures within {@code radius} blocks of {@code pos}. */
        void possess(ServerLevel level, BlockPos pos, int creatures, int radius);
    }

    private static Possession possession = (level, pos, creatures, radius) -> {
    };

    public static void setPossession(Possession p) {
        possession = p;
    }

    public static void possess(ServerLevel level, BlockPos pos, int creatures, int radius) {
        possession.possess(level, pos, creatures, radius);
    }
}
