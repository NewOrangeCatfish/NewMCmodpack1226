package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** BTW chewed log: damage 0..3 narrows the log, axis follows the clicked face, a stump is three times as hard. */
public class ChewedLogBlock extends Block {
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, 3);
    public static final BooleanProperty STUMP = BooleanProperty.create("stump");
    /** The end toward the negative / positive axis direction joins another log: no cap there (model only). */
    public static final BooleanProperty JOIN_NEG = BooleanProperty.create("join_neg");
    public static final BooleanProperty JOIN_POS = BooleanProperty.create("join_pos");
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private static final VoxelShape[] SHAPES = new VoxelShape[3 * 4 * 4]; // [axis][damage][join_neg * 2 + join_pos]

    static {
        for (Direction.Axis axis : Direction.Axis.values()) {
            for (int d = 0; d < 4; d++) {
                for (int j = 0; j < 4; j++) {
                    SHAPES[(axis.ordinal() * 4 + d) * 4 + j] = ChewedLogShapes.shape(axis, ChewedLogShapes.boxes(d, (j & 2) != 0, (j & 1) != 0));
                }
            }
        }
    }

    public ChewedLogBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(DAMAGE, 0).setValue(STUMP, false).setValue(AXIS, Direction.Axis.Y)
                .setValue(JOIN_NEG, false).setValue(JOIN_POS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DAMAGE, STUMP, AXIS, JOIN_NEG, JOIN_POS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(AXIS, ctx.getClickedFace().getAxis());
    }

    @Override
    public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
        BlockState joined = withJoins(level, pos, s);
        if (joined != s) level.setBlock(pos, joined, 2);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction dir, BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        Direction.Axis axis = s.getValue(AXIS);
        if (dir.getAxis() != axis) return s;
        boolean positive = dir.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        return s.setValue(positive ? JOIN_POS : JOIN_NEG, LogChewing.joined(neighbor, axis, dir.getOpposite()));
    }

    /** The state with both join flags read from the neighbours on its axis. */
    public static BlockState withJoins(BlockGetter level, BlockPos pos, BlockState s) {
        Direction.Axis axis = s.getValue(AXIS);
        Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        return s.setValue(JOIN_POS, LogChewing.joined(level.getBlockState(pos.relative(positive)), axis, positive.getOpposite()))
                .setValue(JOIN_NEG, LogChewing.joined(level.getBlockState(pos.relative(positive.getOpposite())), axis, positive));
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        int j = (s.getValue(JOIN_NEG) ? 2 : 0) | (s.getValue(JOIN_POS) ? 1 : 0);
        return SHAPES[(s.getValue(AXIS).ordinal() * 4 + s.getValue(DAMAGE)) * 4 + j];
    }

    @Override
    public float getDestroyProgress(BlockState s, Player player, BlockGetter g, BlockPos pos) {
        return super.getDestroyProgress(s, player, g, pos) / ChewedLogRules.hardnessFactor(s.getValue(STUMP));
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide) LogChewing.turnToSpikeIfOpen(level, pos, s);
    }

    @Override
    public int getFlammability(BlockState s, BlockGetter level, BlockPos pos, Direction face) {
        return 5;
    }

    @Override
    public int getFireSpreadSpeed(BlockState s, BlockGetter level, BlockPos pos, Direction face) {
        return 5;
    }

    /** BTW {@code onDestroyedByFire}: a burnt stump keeps its damage and becomes a charred stump. */
    @Override
    public void onCaughtFire(BlockState s, Level level, BlockPos pos, @javax.annotation.Nullable Direction face,
                             @javax.annotation.Nullable net.minecraft.world.entity.LivingEntity igniter) {
        if (s.getValue(STUMP)) LogChewing.charr(level, pos, s.getValue(DAMAGE));
    }
}
