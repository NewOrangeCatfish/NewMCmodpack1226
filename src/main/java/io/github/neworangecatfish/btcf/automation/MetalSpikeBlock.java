package io.github.neworangecatfish.btcf.automation;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW metal spike (iron spike, and the lightning rod, which is the same block with its own texture and its own
 * connection group). FACING is the side the spike is fixed to, like BTW's metadata & 7. It stays placed only while the
 * block on that side has a small centre hard point toward it, or is another spike of the same kind. The four
 * horizontal booleans are the side struts: one toward the fixed side (horizontal spikes) and one toward every
 * neighbouring spike that points back at this one. Geometry follows BTW CE MetalSpikeModel (read, our own boxes).
 */
public class MetalSpikeBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;

    private static final Map<Direction, BooleanProperty> STRUT = new EnumMap<>(Direction.class);

    static {
        STRUT.put(Direction.NORTH, NORTH);
        STRUT.put(Direction.SOUTH, SOUTH);
        STRUT.put(Direction.EAST, EAST);
        STRUT.put(Direction.WEST, WEST);
    }

    private static final VoxelShape CENTER = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape STRUT_NORTH = Block.box(7.5, 7, 0, 8.5, 9, 8);
    /** Collision of a horizontal spike (the strut cross section, BTW boxCollisionStrut): 6..10 wide, full height, 10 deep toward the fixed side. */
    private static final VoxelShape COLLIDE_NORTH = Block.box(6, 0, 0, 10, 16, 10);

    public MetalSpikeBlock(Properties p) {
        super(p.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(NORTH, false).setValue(SOUTH, false)
                .setValue(EAST, false).setValue(WEST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, NORTH, SOUTH, EAST, WEST);
    }

    /** A rotated copy of a north-oriented box for the given horizontal direction. */
    private static VoxelShape rotate(VoxelShape north, Direction d) {
        return switch (d) {
            case NORTH -> north;
            case SOUTH -> Shapes.create(1 - north.max(Axis.X), north.min(Axis.Y),
                    1 - north.max(Axis.Z), 1 - north.min(Axis.X),
                    north.max(Axis.Y), 1 - north.min(Axis.Z));
            case WEST -> Shapes.create(north.min(Axis.Z), north.min(Axis.Y),
                    north.min(Axis.X), north.max(Axis.Z),
                    north.max(Axis.Y), north.max(Axis.X));
            case EAST -> Shapes.create(1 - north.max(Axis.Z), north.min(Axis.Y),
                    north.min(Axis.X), 1 - north.min(Axis.Z),
                    north.max(Axis.Y), north.max(Axis.X));
            default -> north;
        };
    }

    /** Selection box: the centre column plus every strut. */
    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        VoxelShape shape = CENTER;
        for (Map.Entry<Direction, BooleanProperty> e : STRUT.entrySet()) {
            if (s.getValue(e.getValue())) shape = Shapes.or(shape, rotate(STRUT_NORTH, e.getKey()));
        }
        return shape;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        Direction f = s.getValue(FACING);
        return f.getAxis().isHorizontal() ? rotate(COLLIDE_NORTH, f) : CENTER;
    }

    /** BTW hasSmallCenterHardPointToFacing: only a spike fixed up or down (a vertical column) carries things on its end. */
    @Override
    public VoxelShape getBlockSupportShape(BlockState s, BlockGetter g, BlockPos pos) {
        return s.getValue(FACING).getAxis().isVertical() ? CENTER : Shapes.empty();
    }

    /** Fixed to the block on the FACING side: it needs a centre hard point toward us there, or a spike of the same kind. */
    public boolean canConnect(LevelReader level, BlockPos pos, Direction side) {
        BlockPos target = pos.relative(side);
        return Block.canSupportCenter(level, target, side.getOpposite()) || level.getBlockState(target).getBlock() == this;
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return canConnect(level, pos, s.getValue(FACING));
    }

    /** The struts of a state: toward the fixed side (horizontal spikes), and toward neighbour spikes that point back here. */
    private BlockState withStruts(BlockState s, LevelReader level, BlockPos pos) {
        Direction f = s.getValue(FACING);
        for (Map.Entry<Direction, BooleanProperty> e : STRUT.entrySet()) {
            Direction d = e.getKey();
            BlockState n = level.getBlockState(pos.relative(d));
            boolean connected = n.getBlock() == this && n.getValue(FACING) == d.getOpposite();
            s = s.setValue(e.getValue(), d == f || connected);
        }
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
        if (!s.canSurvive(ctx.getLevel(), ctx.getClickedPos())) return null;
        return withStruts(s, ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    public BlockState updateShape(BlockState s, Direction side, BlockState nState, LevelAccessor level, BlockPos pos, BlockPos nPos) {
        if (!s.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return withStruts(s, level, pos);
    }
}
