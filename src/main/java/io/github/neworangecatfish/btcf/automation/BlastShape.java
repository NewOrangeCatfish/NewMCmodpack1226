package io.github.neworangecatfish.btcf.automation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Which blocks a mining charge destroys (BTW CE MiningChargeExplosion, read). The charge sits in cell S and points at the
 * block it is anchored to, in direction F. A block is "hard" when its blast resistance is at least {@link #HARD}.
 * <ol>
 *   <li>If S itself holds a hard block, nothing breaks.</li>
 *   <li>The centre is S+F, or S when S+F is hard.</li>
 *   <li>Every soft block in the 3x3x3 cube around the centre goes.</li>
 *   <li>If the next cell along F (centre+F) is not hard, the cell after it (centre+2F) goes too, when it holds a soft block.</li>
 * </ol>
 */
public final class BlastShape {
    private BlastShape() {}

    /**
     * BTW compares its resistance (raw / 5) with 20, so raw 100 and up is hard; our resistances are raw * 0.6, which gives 60.
     * Obsidian (1200), bedrock and the fluids (100) are hard, ordinary stone (6) is soft. (inferred conversion)
     */
    public static final double HARD = 60.0;

    /** @param resistance blast resistance at a position, or a negative number for air */
    public static List<BlockPos> blocks(BlockPos source, Direction f, ToDoubleFunction<BlockPos> resistance) {
        List<BlockPos> out = new ArrayList<>();
        if (hard(resistance, source)) return out;
        BlockPos centre = source.relative(f);
        if (hard(resistance, centre)) centre = source;
        Set<BlockPos> set = new LinkedHashSet<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = centre.offset(dx, dy, dz);
                    if (soft(resistance, p)) set.add(p);
                }
            }
        }
        BlockPos next = centre.relative(f);
        if (!hard(resistance, next)) {
            BlockPos far = next.relative(f);
            if (soft(resistance, far)) set.add(far);
        }
        out.addAll(set);
        return out;
    }

    private static boolean hard(ToDoubleFunction<BlockPos> r, BlockPos p) {
        return r.applyAsDouble(p) >= HARD;
    }

    private static boolean soft(ToDoubleFunction<BlockPos> r, BlockPos p) {
        double v = r.applyAsDouble(p);
        return v >= 0 && v < HARD;
    }
}
