package io.github.neworangecatfish.btcf.power;

import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/**
 * Axle (levels 0 to 3) and source axle (the block a mill turns around, always level 4).
 * The level of a plain axle is computed from the whole line by {@link PowerRules#resolveLine}.
 */
public class AxleBlock extends Block {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, PowerRules.MAX_AXLE_LEVEL);

    /** Cells around the changed axle that are read, so providers up to 4 away are seen at the edge of the core. */
    static final int WINDOW = 10;
    /** Cells around the changed axle that are written. */
    static final int CORE = 6;

    private static final VoxelShape X = Block.box(0, 6, 6, 16, 10, 10);
    private static final VoxelShape Y = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape Z = Block.box(6, 6, 0, 10, 10, 16);

    private final boolean source;

    public AxleBlock(Properties props, boolean source) {
        super(props);
        this.source = source;
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y).setValue(LEVEL, 0));
    }

    public boolean isSource() {
        return source;
    }

    public int levelOf(BlockState state) {
        return source ? PowerRules.SOURCE_AXLE_LEVEL : state.getValue(LEVEL);
    }

    public Direction.Axis axisOf(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS, LEVEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(AXIS, ctx.getClickedFace().getAxis());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
        return switch (s.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        if (rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90) {
            return switch (state.getValue(AXIS)) {
                case X -> state.setValue(AXIS, Direction.Axis.Z);
                case Z -> state.setValue(AXIS, Direction.Axis.X);
                default -> state;
            };
        }
        return state;
    }

    /** Empty-hand right click cycles the axis (BTW: up/down, north/south, west/east) and resets the level. */
    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player p, InteractionHand h, BlockHitResult r) {
        if (source || !p.getItemInHand(h).isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Direction.Axis next = switch (s.getValue(AXIS)) {
                case Y -> Direction.Axis.Z;
                case Z -> Direction.Axis.X;
                case X -> Direction.Axis.Y;
            };
            level.setBlock(pos, s.setValue(AXIS, next).setValue(LEVEL, 0), 3);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        if (!level.isClientSide && !level.getBlockTicks().hasScheduledTick(pos, this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        recompute(level, pos);
    }

    /** True when the block beyond an axle end is a gear box that is on and offers power to this side. */
    static boolean endProvides(ServerLevel level, BlockPos gearPos, Direction towardAxle) {
        BlockState g = level.getBlockState(gearPos);
        return g.getBlock() instanceof GearBoxBlock && g.getValue(GearBoxBlock.ON) && g.getValue(GearBoxBlock.FACING) != towardAxle;
    }

    /** Recomputes the whole axle line around {@code pos}. Idempotent: the result only depends on the line itself. */
    public static void recompute(ServerLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos);
        if (!(here.getBlock() instanceof AxleBlock)) return;
        Direction.Axis axis = here.getValue(AXIS);
        Direction pdir = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Direction ndir = pdir.getOpposite();

        int lo = 0;
        while (lo > -WINDOW && isSameAxis(level.getBlockState(pos.relative(ndir, -lo + 1)), axis)) lo--;
        int hi = 0;
        while (hi < WINDOW && isSameAxis(level.getBlockState(pos.relative(pdir, hi + 1)), axis)) hi++;
        // lo..hi are offsets along pdir; cell index i = offset - lo
        int n = hi - lo + 1;
        boolean[] src = new boolean[n];
        BlockPos[] cells = new BlockPos[n];
        for (int i = 0; i < n; i++) {
            cells[i] = pos.relative(pdir, lo + i);
            src[i] = ((AxleBlock) level.getBlockState(cells[i]).getBlock()).isSource();
        }
        boolean leftEnd = endProvides(level, cells[0].relative(ndir), pdir);
        boolean rightEnd = endProvides(level, cells[n - 1].relative(pdir), ndir);
        int[] res = PowerRules.resolveLine(src, leftEnd, rightEnd);

        List<BlockPos> toBreak = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int off = lo + i;
            if (Math.abs(off) > CORE) continue;
            BlockState st = level.getBlockState(cells[i]);
            if (res[i] == PowerRules.BREAK) {
                toBreak.add(cells[i]);
            } else if (!src[i] && st.getValue(LEVEL) != res[i]) {
                level.setBlock(cells[i], st.setValue(LEVEL, res[i]), 3);
            }
        }
        for (BlockPos b : toBreak) PowerBreaks.breakAxle(level, b);
    }

    private static boolean isSameAxis(BlockState s, Direction.Axis axis) {
        return s.getBlock() instanceof AxleBlock && s.getValue(AXIS) == axis;
    }
}
