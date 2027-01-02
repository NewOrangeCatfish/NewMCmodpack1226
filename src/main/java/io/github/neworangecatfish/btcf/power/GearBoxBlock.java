package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Gear box. Input is the face it points to (FACING). When a powered axle (level 1 is enough) points at it from
 * there it turns on after 10 ticks (off after 9) and offers a fresh level 4 to axles on its other 5 faces.
 */
public class GearBoxBlock extends Block implements MechanicalConsumer {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public GearBoxBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, ON);
    }

    @Override
    public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, net.minecraft.world.level.block.Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayer(ctx));
    }

    /** Extra reasons to stay off (the clutch overrides this). */
    protected boolean forcedOff(Level level, BlockPos pos, BlockState state) {
        return false;
    }

    protected boolean wantOn(Level level, BlockPos pos, BlockState state) {
        if (forcedOff(level, pos, state)) return false;
        return MechPower.isPoweredByAxleToSide(level, pos, state.getValue(FACING))
                && PowerWalk.fedByAMill(level, pos, state.getValue(FACING));
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side == state.getValue(FACING);
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(ON)) PowerBreaks.breakGearBox(level, pos, this instanceof RedstoneClutchBlock);
    }

    @Override
    public int powerTickRate(BlockState state) {
        return PowerRules.GEAR_BOX_ON_DELAY;
    }

    private void schedule(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;
        boolean want = wantOn(level, pos, state);
        if (want != state.getValue(ON) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, want ? PowerRules.GEAR_BOX_ON_DELAY
                    : PowerRules.gearBoxOffDelay(io.github.neworangecatfish.btcf.config.BtcfConfig.disableGearBoxPowerDrain()));
        }
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        schedule(level, pos, state);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        schedule(level, pos, s);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        boolean want = wantOn(level, pos, state);
        if (want != state.getValue(ON)) level.setBlock(pos, state.setValue(ON, want), 3);
    }

    /** Turns off at once if the input lost power (used when a mill that fed it is gone). */
    public void recheckNow(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(ON) && !wantOn(level, pos, state)) level.setBlock(pos, state.setValue(ON, false), 3);
    }

    /** Empty-hand right click rotates it, but only while no axle powers it. */
    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player p, InteractionHand h, BlockHitResult r) {
        if (!p.getItemInHand(h).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            for (Direction d : Direction.values()) {
                if (MechPower.isPoweredByAxleToSide(level, pos, d)) return InteractionResult.CONSUME;
            }
            Direction[] all = Direction.values();
            Direction next = all[(s.getValue(FACING).ordinal() + 1) % all.length];
            level.setBlock(pos, s.setValue(FACING, next).setValue(ON, false), 3);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
