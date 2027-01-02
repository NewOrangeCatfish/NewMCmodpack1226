package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The call of the Bloodwither (Nightmare Mode 1.1.6 by elmi2305, MIT; new code): the same build as the Wither, a row of three infused
 * skulls on a row of three Blood Bones with a fourth under the middle one, hit by a soul urn, in the overworld, while Nightmare
 * Mode is on. The Bloodwither hangs at height 200 and everybody within 25 blocks is moved onto its first platform.
 * {@code SoulStructures.wither} asks this first.
 */
public final class BloodRitual {
    private BloodRitual() {}

    public static final int HEIGHT = 200;

    private static boolean bones(Level l, BlockPos p) {
        return l.getBlockState(p).is(BloodWitherMobs.BLOOD_BONES.get());
    }

    private static boolean head(Level l, BlockPos p) {
        return l.getBlockState(p).is(EndgameRegistry.INFUSED_SKULL.get()) || l.getBlockState(p).is(EndgameRegistry.INFUSED_WALL_SKULL.get());
    }

    /** True when a Bloodwither build stands at {@code headPos} and was turned into the boss. */
    public static boolean attempt(ServerLevel level, BlockPos headPos) {
        if (!NightmareState.enabled() || level.dimension() != Level.OVERWORLD || headPos.getY() < level.getMinBuildHeight() + 2) {
            return false;
        }
        for (int axis = 0; axis < 2; axis++) {
            for (int off = -2; off <= 0; off++) {
                BlockPos start = axis == 0 ? headPos.offset(0, 0, off) : headPos.offset(off, 0, 0);
                BlockPos step = axis == 0 ? new BlockPos(0, 0, 1) : new BlockPos(1, 0, 0);
                BlockPos h0 = start;
                BlockPos h1 = start.offset(step);
                BlockPos h2 = h1.offset(step);
                if (head(level, h0) && head(level, h1) && head(level, h2)
                        && bones(level, h0.below()) && bones(level, h1.below()) && bones(level, h2.below()) && bones(level, h1.below(2))) {
                    for (BlockPos p : new BlockPos[] {h0, h1, h2, h0.below(), h1.below(), h2.below(), h1.below(2)}) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                    BloodWither.summonFrom(level, h1.getX(), HEIGHT, h1.getZ(), h1);
                    return true;
                }
            }
        }
        return false;
    }
}
