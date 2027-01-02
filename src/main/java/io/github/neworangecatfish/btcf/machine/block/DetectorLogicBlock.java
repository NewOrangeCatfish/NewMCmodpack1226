package io.github.neworangecatfish.btcf.machine.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible helper block. A detector block puts one in the air in front of it to feel entities ({@link #ENTITY}); a lens
 * puts a line of them (the beam, {@link #BEAM}) and lights them ({@link #LIT}) while the lens is lit. A lit cell gives off
 * light ({@link #GLOW}) only where something is in it or the beam runs into a block (BTW CE glowing detector logic,
 * CC BY 4.0, rules only).
 */
public class DetectorLogicBlock extends Block {
    public static final BooleanProperty ENTITY = BooleanProperty.create("entity");
    public static final BooleanProperty LIT = BooleanProperty.create("lit");
    public static final BooleanProperty BEAM = BooleanProperty.create("beam");
    public static final BooleanProperty GLOW = BooleanProperty.create("glow");
    private static final int TICK_RATE = 4;

    public DetectorLogicBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ENTITY, false).setValue(LIT, false).setValue(BEAM, false)
                .setValue(GLOW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ENTITY, LIT, BEAM, GLOW);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || state.getValue(ENTITY)) {
            return;
        }
        level.setBlock(pos, state.setValue(ENTITY, true), 3);
        level.updateNeighborsAt(pos, this);
        level.scheduleTick(pos, this, TICK_RATE);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!level.isClientSide && !state.getValue(BEAM) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // A logic block placed by a detector disappears when no detector looks at it any more.
        if (!state.getValue(BEAM) && !state.getValue(LIT) && !hasDetector(level, pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            return;
        }
        boolean inside = !level.getEntitiesOfClass(Entity.class, new AABB(pos)).isEmpty();
        if (inside != state.getValue(ENTITY)) {
            level.setBlock(pos, state.setValue(ENTITY, inside), 3);
            level.updateNeighborsAt(pos, this);
        }
        if (inside || !state.getValue(BEAM)) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    /** A block put into a beam cuts it: the cells behind it go, unless another lens also reaches them. */
    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !newState.isAir() && !newState.is(this)) {
            for (Direction toLens : Direction.values()) {
                if (LensBlock.lensAlong(level, pos, toLens) != null) {
                    LensBlock.clearBeyond(level, pos, toLens.getOpposite());
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** True if a detector block next to this one faces it. */
    public static boolean hasDetector(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.getBlock() instanceof DetectorBlock && s.getValue(DetectorBlock.FACING) == d.getOpposite()) {
                return true;
            }
        }
        return false;
    }
}
