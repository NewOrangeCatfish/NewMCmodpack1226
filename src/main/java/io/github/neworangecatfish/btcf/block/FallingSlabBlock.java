package io.github.neworangecatfish.btcf.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * A slab that falls like sand (BTW FallingSlabBlock: the sand and gravel slabs). It checks for a fall two ticks after
 * it is placed or a neighbour changes. A bottom slab that lands on a bottom slab of the same kind joins it into a
 * double slab (BTW: a full block of sand or gravel). Vanilla's falling entity cannot do this alone: it carries no item,
 * so a slab never reports itself replaceable for it ({@link #canBeReplaced} answers yes for exactly that case), and it
 * ignores a landing that would put the same state in place (see {@link #tick}).
 * New code from the idea of BTW's class (read), not a translation.
 */
public class FallingSlabBlock extends SlabBlock implements Fallable {
    /** Ticks between a change and the check for a fall (BTW getTickRate: 2). */
    public static final int CHECK_DELAY = 2;

    public FallingSlabBlock(Properties props) {
        super(props);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, CHECK_DELAY);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        level.scheduleTick(pos, this, CHECK_DELAY);
        return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (FallingBlock.isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            // The falling entity carries the slab as a TOP slab: vanilla only counts a landing as a placement when the new
            // state differs from the old one, and a bottom slab landing on a bottom slab would be the same state (the slab
            // would drop as an item instead of joining). onLand turns it back into a bottom slab or a double slab.
            FallingBlockEntity.fall(level, pos, state.getValue(TYPE) == SlabType.BOTTOM ? state.setValue(TYPE, SlabType.TOP) : state);
        }
    }

    /**
     * True when this slab, falling, may take the place of the bottom slab it landed in: the falling entity's place context
     * has no item, a downward direction and a bottom slab as its target. Used by the join in {@link #onLand}.
     */
    static boolean fallingEntityJoins(BlockState state, BlockPlaceContext ctx) {
        return state.getValue(TYPE) == SlabType.BOTTOM && ctx instanceof DirectionalPlaceContext && ctx.getItemInHand().isEmpty()
                && ctx.getClickedFace() == Direction.UP;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return fallingEntityJoins(state, ctx) || super.canBeReplaced(state, ctx);
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState fallingState, BlockState replaced, FallingBlockEntity entity) {
        if (fallingState.getValue(TYPE) != SlabType.TOP) return; // a double slab landed as it was
        if (replaced.is(this) && replaced.getValue(TYPE) == SlabType.BOTTOM) {
            level.setBlock(pos, fallingState.setValue(TYPE, SlabType.DOUBLE).setValue(WATERLOGGED, false), Block.UPDATE_ALL);
        } else {
            level.setBlock(pos, fallingState.setValue(TYPE, SlabType.BOTTOM), Block.UPDATE_ALL);
        }
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(TYPE) != SlabType.DOUBLE;
    }
}
