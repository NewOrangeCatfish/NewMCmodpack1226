package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW brown mushroom (read from BTW MushroomBlockBrown.onTick, checkForSpread, canSpreadToOrFromLocation): only in the overworld a
 * brown mushroom ticks at all. On mycelium it grows into a huge mushroom one tick in 50. Otherwise it spreads one tick in 25, but
 * only from or to a spot that has mycelium below or no light at all (inferred: BTW's check is {@code getBlockLightValue == 0},
 * 1.20.1's {@code getMaxLocalRawBrightness}). It gives up when 5 other brown mushrooms are in the 9 x 3 x 9 box around it,
 * wanders up to 4 times (x and z by 1, y by -1 to 1) and plants on the last air spot where one can stand.
 */
public final class BrownMushroomSpread {
    private BrownMushroomSpread() {}

    public static final int HORIZONTAL_RANGE = 4;
    public static final int NEIGHBOUR_LIMIT = 5;

    /** Replaces the vanilla random tick of a brown mushroom; returns nothing, vanilla's own tick is cancelled. */
    public static void tick(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (level.dimension() != Level.OVERWORLD) return;
        if (level.getBlockState(pos.below()).is(Blocks.MYCELIUM) && random.nextInt(50) == 0) {
            ((MushroomBlock) state.getBlock()).growMushroom(level, pos, state, random);
        } else if (random.nextInt(25) == 0) {
            spread(level, pos, random);
        }
    }

    static boolean canSpreadToOrFromLocation(Level level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Blocks.MYCELIUM) || level.getMaxLocalRawBrightness(pos) == 0;
    }

    private static boolean canGoTo(Level level, BlockPos p) {
        return level.isEmptyBlock(p) && Blocks.BROWN_MUSHROOM.defaultBlockState().canSurvive(level, p) && canSpreadToOrFromLocation(level, p);
    }

    /** The spread itself, without the 1 in 25 gate. Returns the spot a mushroom was planted at, or null. */
    public static BlockPos spread(Level level, BlockPos pos, RandomSource random) {
        if (!canSpreadToOrFromLocation(level, pos)) return null;
        int countdown = NEIGHBOUR_LIMIT;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-HORIZONTAL_RANGE, -1, -HORIZONTAL_RANGE), pos.offset(HORIZONTAL_RANGE, 1, HORIZONTAL_RANGE))) {
            if (level.getBlockState(p).is(Blocks.BROWN_MUSHROOM) && --countdown <= 0) return null;
        }
        BlockPos from = pos;
        BlockPos to = from.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        for (int i = 0; i < 4; i++) {
            if (canGoTo(level, to)) from = to;
            to = from.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        }
        if (!canGoTo(level, to)) return null;
        level.setBlock(to, Blocks.BROWN_MUSHROOM.defaultBlockState(), 2);
        return to.immutable();
    }
}
