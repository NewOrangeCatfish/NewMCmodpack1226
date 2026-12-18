package io.github.neworangecatfish.btcf.heat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Seam to the mechanical power network (owned by another thread, rules in data/power.json). The bellows and the
 * vessels ask this one question. Until the power network lands the default says "no power"; tests and the power
 * code replace {@link #source}.
 */
public final class MechPower {
    private MechPower() {}

    @FunctionalInterface
    public interface Source {
        boolean isPowered(Level level, BlockPos pos);
    }

    public static volatile Source source = (level, pos) -> false;

    private static final java.util.Map<String, Boolean> FORCED = new java.util.concurrent.ConcurrentHashMap<>();

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "@" + pos.asLong();
    }

    /** Pins the answer for one position (tests, or the power network pushing a state). null removes the pin. */
    public static void force(Level level, BlockPos pos, Boolean powered) {
        if (powered == null) FORCED.remove(key(level, pos)); else FORCED.put(key(level, pos), powered);
    }

    public static boolean isPowered(Level level, BlockPos pos) {
        Boolean f = FORCED.get(key(level, pos));
        return f != null ? f : source.isPowered(level, pos);
    }
}
