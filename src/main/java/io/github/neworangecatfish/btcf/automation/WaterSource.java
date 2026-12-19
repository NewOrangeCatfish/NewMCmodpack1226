package io.github.neworangecatfish.btcf.automation;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * "Does this water trace back to a real source?" for the screw pump. BTW CE MiscUtils.doesWaterHaveValidSource walks
 * uphill through connected water (to a lower level number, or to falling water, then up) until it meets a source
 * block, with a hop budget; a walk that uses the whole budget counts as valid, so huge lakes work. This is a
 * breadth first version with a visited set (BTW's is a depth first recursion without one) and the same rules.
 * A water source that a screw pump itself placed is not a real source: the walk goes on to that pump's intake.
 */
public final class WaterSource {
    private WaterSource() {}

    /** What the search needs to know about the world. */
    public interface Grid {
        /** 0 = source, 1..7 flowing, 8..15 falling, -1 = no water here. */
        int level(BlockPos pos);

        /** True when the position (and the chunk around it) is loaded; the search answers "valid" for unloaded ground. */
        default boolean loaded(BlockPos pos) {
            return true;
        }

        /** Intake position of a pumping screw pump right below this water, or null when there is none. */
        BlockPos feedingPumpIntake(BlockPos waterPos);
    }

    /** Hard stop for the number of cells visited (a flooded ocean); counts as valid like a used up budget. */
    public static final int MAX_CELLS = 20000;

    public static boolean hasValidSource(Grid g, BlockPos start, int distance) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        ArrayDeque<Integer> depths = new ArrayDeque<>();
        queue.add(start);
        depths.add(0);
        seen.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            int depth = depths.poll();
            if (depth >= distance || seen.size() > MAX_CELLS || !g.loaded(p)) return true;
            int level = g.level(p);
            BlockPos pumpIntake = g.feedingPumpIntake(p);
            if (level == 0 && pumpIntake == null) return true;
            if (pumpIntake != null) {
                if (p.getY() - 1 < start.getY()) return true; // a pump lower than where the walk began cannot loop back
                if (add(g, seen, queue, depths, pumpIntake, depth + 1)) continue;
            }
            if (level >= 8) {
                BlockPos up = p.above();
                if (g.level(up) >= 0) add(g, seen, queue, depths, up, depth + 1);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = p.relative(d);
                    if (g.level(n) == 0 && g.feedingPumpIntake(n) == null) return true;
                }
                continue;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                int nl = g.level(n);
                if (nl < 0) continue;
                if (nl >= 8 || nl < level) add(g, seen, queue, depths, n, depth + 1);
            }
        }
        return false;
    }

    private static boolean add(Grid g, Set<BlockPos> seen, ArrayDeque<BlockPos> queue, ArrayDeque<Integer> depths, BlockPos p, int depth) {
        if (!seen.add(p)) return true;
        queue.add(p);
        depths.add(depth);
        return false;
    }

    /** BTW getRandomDistanceForSourceCheck: roll 0..31 (0 = 512, 1-2 = 256, 3-6 = 128, 7-14 = 64, else 32). */
    public static int randomDistance(int roll) {
        if (roll == 0) return 512;
        if (roll <= 2) return 256;
        if (roll <= 6) return 128;
        if (roll <= 14) return 64;
        return 32;
    }
}
