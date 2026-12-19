package io.github.neworangecatfish.btcf.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW AshGroundCoverBlock: a thin layer of ash on the ground. It has no collision, can be replaced, needs a solid top
 * face below, drops nothing and is washed away by rain on a random tick. {@link #attemptToPlaceAt} is the BTW placement
 * helper (wood cinders call it in BTW; nothing here does yet).
 */
public class AshCoverBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public AshCoverBlock(Properties properties) {
        super(properties.noCollission().randomTicks().replaceable());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos.above())) level.removeBlock(pos, false);
    }

    /** BTW attemptToPlaceAshAt: ash goes into air or a replaceable block that rests on a solid top face. */
    public static boolean attemptToPlaceAt(Level level, BlockPos pos, Block ash) {
        BlockState there = level.getBlockState(pos);
        if (!(there.isAir() || there.canBeReplaced()) || there.is(ash)) return false;
        BlockState state = ash.defaultBlockState();
        if (!state.canSurvive(level, pos)) return false;
        return level.setBlock(pos, state, 3);
    }
}
