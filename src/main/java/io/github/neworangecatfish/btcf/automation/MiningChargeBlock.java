package io.github.neworangecatfish.btcf.automation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Mining charge block (BTW CE MiningChargeBlock, read). FACING is the side of the block it is stuck to: it fills the half of
 * the cell next to that block. It lights from flint and steel, a redstone signal, fire or an explosion next to it (an
 * explosion starts a 1 tick fuse), and falls off as a normal item when its block goes. The block entity-free part of the
 * rules; the lit charge is {@link MiningChargeEntity}.
 */
public class MiningChargeBlock extends Block {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", Direction.values());
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        SHAPES[Direction.DOWN.get3DDataValue()] = Block.box(0, 0, 0, 16, 8, 16);
        SHAPES[Direction.UP.get3DDataValue()] = Block.box(0, 8, 0, 16, 16, 16);
        SHAPES[Direction.NORTH.get3DDataValue()] = Block.box(0, 0, 0, 16, 16, 8);
        SHAPES[Direction.SOUTH.get3DDataValue()] = Block.box(0, 0, 8, 16, 16, 16);
        SHAPES[Direction.WEST.get3DDataValue()] = Block.box(0, 0, 0, 8, 16, 16);
        SHAPES[Direction.EAST.get3DDataValue()] = Block.box(8, 0, 0, 16, 16, 16);
    }

    public MiningChargeBlock(Properties props) {
        super(props.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return SHAPES[s.getValue(FACING).get3DDataValue()];
    }

    /** The block in direction d must offer a sturdy face toward the charge. */
    public static boolean validAnchor(LevelReader level, BlockPos pos, Direction d) {
        BlockPos at = pos.relative(d);
        return level.getBlockState(at).isFaceSturdy(level, at, d.getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return validAnchor(level, pos, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // stuck to the block that was clicked; if that cannot hold it, to the first side that can (BTW order: down, up, n, s, w, e)
        Direction want = ctx.getClickedFace().getOpposite();
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (validAnchor(level, pos, want)) return defaultBlockState().setValue(FACING, want);
        for (Direction d : new Direction[] {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            if (validAnchor(level, pos, d)) return defaultBlockState().setValue(FACING, d);
        }
        return null;
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(FACING)));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 1);
    }

    /** BTW ticks every second tick at random too, so a missed update cannot leave a powered charge sitting there. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (level.hasNeighborSignal(pos)) {
            prime(level, pos, state, MiningChargeEntity.DEFAULT_FUSE);
        } else if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true); // comes off as an item
        }
    }

    /** Replaces the block by the lit entity. */
    public static MiningChargeEntity prime(Level level, BlockPos pos, BlockState state, int fuse) {
        level.removeBlock(pos, false);
        MiningChargeEntity e = new MiningChargeEntity(level, pos, state.getValue(FACING), fuse);
        level.addFreshEntity(e);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return e;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.FLINT_AND_STEEL)) {
            if (!level.isClientSide) {
                prime(level, pos, state, MiningChargeEntity.DEFAULT_FUSE);
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** Fire next to it (Forge hook): it goes off. */
    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, Direction face, LivingEntity igniter) {
        if (!level.isClientSide) prime(level, pos, state, MiningChargeEntity.DEFAULT_FUSE);
    }

    @Override
    public boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return false;
    }

    /** An explosion sets it off with a 1 tick fuse (BTW method_468). */
    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (!level.isClientSide) prime(level, pos, state, 1);
    }
}
