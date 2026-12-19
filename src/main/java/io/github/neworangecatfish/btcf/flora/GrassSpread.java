package io.github.neworangecatfish.btcf.flora;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW grass and mycelium spread onto loose dirt (new code from the ideas of LooseDirtBlock, LooseSparseGrassBlock and
 * MyceliumBlock): grass turns loose dirt into sparse loose grass, mycelium turns it into mycelium, the sparse loose grass
 * grows into a grass block later. Plain dirt keeps its vanilla behaviour.
 */
public final class GrassSpread {
    private GrassSpread() {}

    /** Grass may live where the block above is not opaque to full light and holds no water. */
    public static boolean canSurvive(ServerLevel level, BlockPos pos) {
        BlockPos up = pos.above();
        BlockState above = level.getBlockState(up);
        if (above.getFluidState().is(FluidTags.WATER)) return false;
        return above.getLightBlock(level, up) < 15;
    }

    /** Grass spreads only with enough light above (vanilla uses 9). */
    public static boolean canSpread(ServerLevel level, BlockPos pos) {
        return canSurvive(level, pos) && level.getMaxLocalRawBrightness(pos.above()) >= 9;
    }

    /** Called after vanilla's random tick of a grass block or mycelium: tries to turn one nearby loose dirt block. */
    public static void tryFromVanilla(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        boolean grass = state.is(Blocks.GRASS_BLOCK);
        boolean mycelium = state.is(Blocks.MYCELIUM);
        if (!grass && !mycelium) return;
        if (level.getBlockState(pos) != state) return;
        if (!canSpread(level, pos)) return;
        BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
        spreadInto(level, target, grass ? BtcfBlocks.get("loose_sparse_grass").defaultBlockState() : BtcfBlocks.get("sparse_mycelium").defaultBlockState());
    }

    /** Turns loose dirt at the position into the given block when the block above lets it grow. */
    public static boolean spreadInto(ServerLevel level, BlockPos target, BlockState into) {
        if (!level.getBlockState(target).is(BtcfBlocks.get("loose_dirt"))) return false;
        BlockState above = level.getBlockState(target.above());
        if (above.getFluidState().is(FluidTags.WATER) || above.getLightBlock(level, target.above()) >= 15) return false;
        level.setBlockAndUpdate(target, into);
        return true;
    }

    /** Random tick of the sparse loose grass: dies back to loose dirt in the dark, spreads, and matures into a grass block. */
    public static void tickSparseGrass(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
        } else if (canSpread(level, pos)) {
            if (random.nextFloat() <= 0.8F) {
                spreadInto(level, pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1),
                        BtcfBlocks.get("loose_sparse_grass").defaultBlockState());
            }
            if (random.nextInt(12) == 0) level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
        }
    }

    /** Random tick of sparse mycelium: dies back to dirt in the dark, spreads onto loose dirt, and grows into mycelium (1 in 4). */
    public static void tickSparseMycelium(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(level, pos)) {
            level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            return;
        }
        spreadInto(level, pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1),
                BtcfBlocks.get("sparse_mycelium").defaultBlockState());
        if (random.nextInt(4) == 0) level.setBlockAndUpdate(pos, Blocks.MYCELIUM.defaultBlockState());
    }
}
