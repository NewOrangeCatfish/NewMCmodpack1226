package io.github.neworangecatfish.btcf.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Hook for "possession", the effect souls have when a soul-sand hopper spends them (BTW: it possesses creatures near the
 * hopper). The effect is the end game port's {@code Possession.attemptAroundBlock}; this package only counts souls and calls it.
 */
public final class HopperSouls {
    private HopperSouls() {
    }

    @FunctionalInterface
    public interface Possession {
        /** Possess up to {@code creatures} creatures within {@code radius} blocks of {@code pos}; {@code source} is the advancement fact. */
        void possess(ServerLevel level, BlockPos pos, int creatures, int radius, String source);
    }

    /** The end game port's rule (BTW attemptToPossessCreaturesAroundBlock). Tests may swap it. */
    private static Possession possession = (level, pos, creatures, radius, source) ->
            io.github.neworangecatfish.btcf.endgame.soul.Possession.attemptAroundBlock(level, pos, creatures, radius, source);

    public static void setPossession(Possession p) {
        possession = p;
    }

    /** Souls spent by a soul sand hopper (a soul filter at work). */
    public static void possess(ServerLevel level, BlockPos pos, int creatures, int radius) {
        possession.possess(level, pos, creatures, radius, io.github.neworangecatfish.btcf.endgame.soul.Possession.SRC_HOPPER_FILTERING);
    }

    /** The hopper overloaded and blew up. */
    public static void possessOnExplosion(ServerLevel level, BlockPos pos, int creatures, int radius) {
        possession.possess(level, pos, creatures, radius, io.github.neworangecatfish.btcf.endgame.soul.Possession.SRC_HOPPER_EXPLOSION);
    }

    public static Possession current() {
        return possession;
    }
}
