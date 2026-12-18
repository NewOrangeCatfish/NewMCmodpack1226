package io.github.neworangecatfish.btcf.heat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * What the heat machines ask the mechanical power network (rules in data/power.json, code in the {@code power}
 * package). The default {@link #source} asks {@link io.github.neworangecatfish.btcf.power.MechPower#isPowered}, so
 * the block must implement {@link io.github.neworangecatfish.btcf.power.MechanicalConsumer}. {@link #force} pins an
 * answer per position (the tests use it).
 */
public final class MechPower {
    private MechPower() {}

    @FunctionalInterface
    public interface Source {
        boolean isPowered(Level level, BlockPos pos);
    }

    public static volatile Source source = (level, pos) ->
            io.github.neworangecatfish.btcf.power.MechPower.isPowered(level, pos, level.getBlockState(pos));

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
