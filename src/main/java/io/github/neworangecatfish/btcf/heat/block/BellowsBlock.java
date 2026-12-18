package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bellows: needs mechanical power. When power turns on it contracts and blows: along 3 blocks in front (and on both
 * sides of that line) it stokes plain or stoked fire that has a lit hibachi directly below, and pushes loose items.
 * (data/machines.json "bellows")
 */
public class BellowsBlock extends HorizontalDirectionalBlock implements MechanicalConsumer {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty CONTRACTED = BooleanProperty.create("contracted");
    public static final int BLOW_RANGE = 3;
    public static final double ITEM_PUSH = 0.2;
    private static final VoxelShape FULL = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape SHORT = Block.box(0, 0, 0, 16, 11, 16); // contracted height 0.6875

    public BellowsBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONTRACTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, CONTRACTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(CONTRACTED) ? SHORT : FULL;
    }

    /** Axle from any side except its own front and the top (data/power.json "bellows"); a hand crank works too. */
    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side != Direction.UP && side != state.getValue(FACING);
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side != Direction.UP && side != state.getValue(FACING);
    }

    @Override
    public int powerTickRate(BlockState state) {
        return 35;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel sl) refresh(sl, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level instanceof ServerLevel sl) {
            refresh(sl, pos);
            if (!level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, powerTickRate(state));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rand) {
        refresh(level, pos); // power is re-read every 35 ticks while the neighbourhood changes
    }

    /** Asks the power network and applies the result. */
    public static void refresh(ServerLevel level, BlockPos pos) {
        setMechanicalPower(level, pos, MechPower.isPowered(level, pos));
    }

    /** Power on: contract and blow. Power off: relax. Public for the power network and for tests. */
    public static void setMechanicalPower(ServerLevel level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BellowsBlock) || state.getValue(CONTRACTED) == powered) return;
        level.setBlock(pos, state.setValue(CONTRACTED, powered), 3);
        if (powered) blow(level, pos, state.getValue(FACING));
    }

    /** One blow: stoke fires along the front line and both sides, push light items. */
    public static void blow(ServerLevel level, BlockPos pos, Direction facing) {
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        for (int i = 1; i <= BLOW_RANGE; i++) {
            BlockPos line = pos.relative(facing, i);
            stoke(level, line);
            stoke(level, line.relative(left));
            stoke(level, line.relative(right));
            BlockState s = level.getBlockState(line);
            if (!s.isAir() && !isFire(s) && !s.getCollisionShape(level, line).isEmpty()) break; // blocked by a solid block
        }
        BlockPos end = pos.relative(facing, BLOW_RANGE);
        AABB box = new AABB(pos.relative(facing)).minmax(new AABB(end));
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
            item.push(facing.getStepX() * ITEM_PUSH, 0, facing.getStepZ() * ITEM_PUSH);
        }
    }

    private static boolean isFire(BlockState s) {
        return s.is(Blocks.FIRE) || s.is(HeatRegistry.STOKED_FIRE.get());
    }

    /** Fire (or stoked fire) with a lit hibachi right below becomes stoked fire with the counter at 0. */
    public static boolean stoke(ServerLevel level, BlockPos firePos) {
        if (!isFire(level.getBlockState(firePos))) return false;
        BlockState below = level.getBlockState(firePos.below());
        if (!below.is(HeatRegistry.HIBACHI.get()) || !below.getValue(HibachiBlock.LIT)) return false;
        boolean fresh = !level.getBlockState(firePos).is(HeatRegistry.STOKED_FIRE.get());
        level.setBlock(firePos, HeatRegistry.STOKED_FIRE.get().defaultBlockState(), 3);
        if (fresh) { // advancement "Stoking the Flames": goes to players within 16 blocks (inferred, BTW has no owner of a bellows)
            for (net.minecraft.server.level.ServerPlayer p : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,
                    new AABB(firePos).inflate(16))) {
                io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(p, "stoke_fire");
            }
        }
        return true;
    }
}
