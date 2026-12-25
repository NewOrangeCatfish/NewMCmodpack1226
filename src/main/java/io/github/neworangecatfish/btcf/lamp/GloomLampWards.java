package io.github.neworangecatfish.btcf.lamp;

import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * The lit Gloom Lamps of each server level. A lamp adds itself while it is powered and takes itself out when it goes
 * dark, is broken or its chunk unloads. Lookups are a plain loop over the lamps of one level, so the cost is the
 * number of lit lamps, not the radius.
 */
public final class GloomLampWards {
    private GloomLampWards() {}

    private static final Map<Level, Map<BlockPos, Integer>> LAMPS = new WeakHashMap<>();

    private static synchronized Map<BlockPos, Integer> lamps(Level level, boolean create) {
        return create ? LAMPS.computeIfAbsent(level, l -> new ConcurrentHashMap<>()) : LAMPS.get(level);
    }

    public static void set(Level level, BlockPos pos, int radius) {
        if (!level.isClientSide) {
            lamps(level, true).put(pos.immutable(), radius);
        }
    }

    public static void remove(Level level, BlockPos pos) {
        Map<BlockPos, Integer> m = lamps(level, false);
        if (m != null) {
            m.remove(pos);
        }
    }

    /** True when a lit lamp's ward holds this position. Always false on the client. */
    public static boolean covers(Level level, double x, double y, double z) {
        if (level.isClientSide) {
            return false;
        }
        Map<BlockPos, Integer> m = lamps(level, false);
        if (m == null || m.isEmpty()) {
            return false;
        }
        for (Map.Entry<BlockPos, Integer> e : m.entrySet()) {
            BlockPos p = e.getKey();
            if (GloomLampRules.inside(x - (p.getX() + 0.5), y - (p.getY() + 0.5), z - (p.getZ() + 0.5), e.getValue())) {
                return true;
            }
        }
        return false;
    }

    /** True when a lit lamp is next to this spot (3x3x3 cube): the only place natural hostile spawns are denied. */
    public static boolean blocksSpawns(Level level, double x, double y, double z) {
        if (level.isClientSide) {
            return false;
        }
        Map<BlockPos, Integer> m = lamps(level, false);
        if (m == null || m.isEmpty()) {
            return false;
        }
        int bx = (int) Math.floor(x);
        int by = (int) Math.floor(y);
        int bz = (int) Math.floor(z);
        for (BlockPos p : m.keySet()) {
            if (GloomLampRules.blocksSpawnAt(bx - p.getX(), by - p.getY(), bz - p.getZ())) {
                return true;
            }
        }
        return false;
    }

    public static boolean covers(Level level, BlockPos pos) {
        return covers(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    public static int count(Level level) {
        Map<BlockPos, Integer> m = lamps(level, false);
        return m == null ? 0 : m.size();
    }
}
