package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW stake. FACING is the way the stake points; it sits on the block behind it, which needs a centre hard point toward
 * it. A right click with string runs a string to the next stake in line (as many cells as the stack holds); a right click
 * toward an existing string takes it back. The line is picked from where the player looks, then east/west, north/south
 * and up/down in BTW's order (read from StakeBlock.onActivated).
 */
public class StakeBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        // 6..10 wide and 10 tall, pointing up, then tilted to every facing
        SHAPES.put(Direction.UP, Block.box(6, 0, 6, 10, 10, 10));
        SHAPES.put(Direction.DOWN, Block.box(6, 6, 6, 10, 16, 10));
        SHAPES.put(Direction.NORTH, Block.box(6, 6, 6, 10, 10, 16));
        SHAPES.put(Direction.SOUTH, Block.box(6, 6, 0, 10, 10, 10));
        SHAPES.put(Direction.WEST, Block.box(6, 6, 6, 16, 10, 10));
        SHAPES.put(Direction.EAST, Block.box(0, 6, 6, 10, 10, 10));
    }

    public StakeBlock(Properties p) {
        super(p.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return SHAPES.get(s.getValue(FACING));
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        Direction f = s.getValue(FACING);
        return Block.canSupportCenter(level, pos.relative(f.getOpposite()), f);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getClickedFace());
        if (s.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return s;
        for (Direction d : Direction.values()) {
            s = defaultBlockState().setValue(FACING, d);
            if (s.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return s;
        }
        return null;
    }

    @Override
    public BlockState updateShape(BlockState s, Direction side, BlockState nState, LevelAccessor level, BlockPos pos, BlockPos nPos) {
        return s.canSurvive(level, pos) ? s : Blocks.AIR.defaultBlockState();
    }

    private static StakeStringBlock stringBlock() {
        return (StakeStringBlock) BtcfBlocks.get("stake_string");
    }

    public static boolean hasStringTo(BlockGetter level, BlockPos pos, Direction d) {
        BlockState n = level.getBlockState(pos.relative(d));
        return n.getBlock() instanceof StakeStringBlock && n.getValue(StakeStringBlock.axisProp(d.getAxis()));
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        Direction target = Direction.orderedByNearest(player)[0];
        if (hasStringTo(level, pos, target)) {
            if (!level.isClientSide) {
                int count = clearString(level, pos, target);
                if (count > 0) popResource(level, pos, new ItemStack(Items.STRING, count));
                level.playSound(null, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.25F, level.random.nextFloat() * 0.4F + 1.2F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!held.is(Items.STRING) || held.isEmpty()) return InteractionResult.PASS;
        int max = held.getCount();
        int dist = distanceToStake(level, pos, target, max);
        if (dist <= 0) {
            int octant = Mth.floor(player.getYRot() * 8.0F / 360.0F) & 7;
            target = octant <= 3 ? Direction.WEST : Direction.EAST;
            dist = distanceToStake(level, pos, target, max);
            if (dist <= 0) {
                target = octant >= 2 && octant <= 5 ? Direction.NORTH : Direction.SOUTH;
                dist = distanceToStake(level, pos, target, max);
                if (dist <= 0) {
                    target = player.getXRot() > 0.0F ? Direction.DOWN : Direction.UP;
                    dist = distanceToStake(level, pos, target, max);
                }
            }
        }
        if (dist > 0) {
            if (!level.isClientSide) {
                placeString(level, pos, target, dist);
                if (!player.getAbilities().instabuild) held.shrink(dist);
                level.playSound(null, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.25F, level.random.nextFloat() * 0.2F + 0.8F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Cells of string needed to reach the next stake in a line, or 0 when there is none within {@code maxCells} or the way is blocked. */
    public static int distanceToStake(Level level, BlockPos pos, Direction d, int maxCells) {
        BlockPos p = pos;
        for (int i = 0; i <= maxCells; i++) {
            p = p.relative(d);
            BlockState n = level.getBlockState(p);
            if (n.isAir()) continue;
            if (n.getBlock() instanceof StakeBlock) return i;
            if (n.getBlock() instanceof StakeStringBlock) {
                if (n.getValue(StakeStringBlock.axisProp(d.getAxis()))) return 0;
            } else if (!n.canBeReplaced() || !n.getFluidState().isEmpty()) {
                return 0;
            }
        }
        return 0;
    }

    private static void placeString(Level level, BlockPos pos, Direction d, int cells) {
        StakeStringBlock sb = stringBlock();
        BlockPos p = pos;
        for (int i = 0; i < cells; i++) {
            p = p.relative(d);
            BlockState cur = level.getBlockState(p);
            BlockState next = cur.getBlock() == sb ? cur : sb.defaultBlockState();
            level.setBlock(p, next.setValue(StakeStringBlock.axisProp(d.getAxis()), true), 2);
        }
        p = pos;
        for (int i = 0; i < cells; i++) {
            p = p.relative(d);
            level.updateNeighborsAt(p, sb);
        }
    }

    /** Removes the string leaving this stake toward {@code d} without drops; returns how many cells it spanned. */
    private static int clearString(Level level, BlockPos pos, Direction d) {
        StakeStringBlock sb = stringBlock();
        BlockPos p = pos;
        int count = 0;
        java.util.List<BlockPos> touched = new java.util.ArrayList<>();
        while (true) {
            p = p.relative(d);
            BlockState n = level.getBlockState(p);
            if (n.getBlock() != sb || !n.getValue(StakeStringBlock.axisProp(d.getAxis()))) break;
            BlockState cleared = n.setValue(StakeStringBlock.axisProp(d.getAxis()), false);
            level.setBlock(p, StakeStringBlock.hasAnyAxis(cleared) ? cleared : Blocks.AIR.defaultBlockState(), 2);
            touched.add(p);
            count++;
        }
        for (BlockPos t : touched) level.updateNeighborsAt(t, sb);
        return count;
    }
}
