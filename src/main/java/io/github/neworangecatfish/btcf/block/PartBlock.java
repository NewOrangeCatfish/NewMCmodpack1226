package io.github.neworangecatfish.btcf.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * A partial block that BTW packs into one id with metadata: siding, corner, moulding, bench, decorative wall, column,
 * pedestal and table. The boxes come from the generated spec ({@code tools/gen_registry.py}, field {@code boxes}), in
 * pixels, in the default pose. The block model and the shape are rotated by the same steps the blockstate file uses
 * (x first, then y, a step is 90 degrees), so what you see is what you collide with.
 * <ul>
 *   <li>{@code dir6}: siding, hugs one of six faces (FACING).</li>
 *   <li>{@code quad8}: corner, one of eight positions (FACING and HALF).</li>
 *   <li>{@code edge12}: moulding, one of the twelve edges of the block (FACING and EDGE: bottom, top or vertical).</li>
 *   <li>{@code horiz4}: four facings (no part uses it now).</li>
 *   <li>{@code half2}: pedestal, wide base at the bottom or hanging from the top (HALF).</li>
 *   <li>{@code fence4}: decorative wall, a post with arms toward each connected side (fence for wood, cobblestone-wall
 *       style for stone). Collision is 1.5 blocks tall like a fence.</li>
 *   <li>{@code none}: column, bench, table (BTW's leg-or-no-leg rule is not ported, the leg is always there).</li>
 * </ul>
 * Not ported: waterlogging, merging two parts into a full block, BTW's hit-position placement rules.
 */
public abstract class PartBlock extends Block {
    private final double[][] boxes;
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    protected PartBlock(BlockBehaviour.Properties p, double[][] boxes) {
        super(p);
        this.boxes = boxes;
    }

    public static PartBlock create(String orient, BlockBehaviour.Properties p, double[][] boxes) {
        return create(orient, p, boxes, null);
    }

    public static PartBlock create(String orient, BlockBehaviour.Properties p, double[][] boxes, double[][] arms) {
        return switch (orient) {
            case "dir6" -> new Dir6(p, boxes);
            case "quad8" -> new Quad8(p, boxes);
            case "edge12" -> new Edge12(p, boxes);
            case "horiz4" -> new Horiz4(p, boxes);
            case "half2" -> new Half2(p, boxes);
            case "fence4" -> new Fence4(p, boxes, arms);
            case "none" -> new Fixed(p, boxes);
            default -> throw new IllegalArgumentException("unknown part orientation " + orient);
        };
    }

    protected final double[][] boxes() {
        return boxes;
    }

    /** {x steps, y steps} of 90 degrees that turn the default pose into this state. */
    protected abstract int[] rotation(BlockState state);

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapeOf(state);
    }

    public VoxelShape shapeOf(BlockState state) {
        return shapes.computeIfAbsent(state, s -> {
            int[] r = rotation(s);
            return shapeFor(boxes, r[0], r[1]);
        });
    }

    public static VoxelShape shapeFor(double[][] boxes, int xSteps, int ySteps) {
        VoxelShape out = Shapes.empty();
        for (double[] b : boxes) {
            double[] r = rotate(b, xSteps, ySteps);
            out = Shapes.or(out, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
        }
        return out;
    }

    public static double[] rotate(double[] b, int xSteps, int ySteps) {
        return PartGeometry.rotate(b, xSteps, ySteps);
    }

    static int yStepsOf(Direction d) {
        return switch (d) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    // ------------------------------------------------------------------------------------------ siding
    public static final class Dir6 extends PartBlock {
        public static final DirectionProperty FACING = BlockStateProperties.FACING;

        Dir6(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return switch (s.getValue(FACING)) {
                case DOWN -> new int[]{0, 0};
                case UP -> new int[]{2, 0};
                case SOUTH -> new int[]{1, 0};
                case WEST -> new int[]{1, 1};
                case NORTH -> new int[]{1, 2};
                case EAST -> new int[]{1, 3};
            };
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
        }
    }

    // ------------------------------------------------------------------------------------------ corner, moulding
    public static final class Quad8 extends PartBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Half> HALF = BlockStateProperties.HALF;

        Quad8(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, Half.BOTTOM));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, HALF);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{s.getValue(HALF) == Half.TOP ? 2 : 0, yStepsOf(s.getValue(FACING))};
        }

        /** Pick the one of the eight positions whose box is nearest to where the player clicked. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Vec3 hit = ctx.getClickLocation().subtract(Vec3.atLowerCornerOf(ctx.getClickedPos()));
            BlockState best = defaultBlockState();
            double bestDist = Double.MAX_VALUE;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (Half h : Half.values()) {
                    BlockState st = defaultBlockState().setValue(FACING, d).setValue(HALF, h);
                    net.minecraft.world.phys.AABB box = shapeOf(st).bounds();
                    double dist = box.getCenter().distanceToSqr(hit);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = st;
                    }
                }
            }
            return best;
        }
    }

    // ------------------------------------------------------------------------------------------ moulding
    public enum Edge implements net.minecraft.util.StringRepresentable {
        BOTTOM("bottom"), TOP("top"), VERTICAL("vertical");
        private final String id;

        Edge(String id) {
            this.id = id;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    /** Moulding: a 16 x 8 x 8 bar along one of the twelve edges. Horizontal edges turn with FACING (x axis bar, then y turns);
     *  the vertical ones use the same box with x and y swapped. */
    public static final class Edge12 extends PartBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Edge> EDGE =
                net.minecraft.world.level.block.state.properties.EnumProperty.create("edge", Edge.class);

        Edge12(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EDGE, Edge.BOTTOM));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, EDGE);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{s.getValue(EDGE) == Edge.TOP ? 2 : 0, yStepsOf(s.getValue(FACING))};
        }

        @Override
        public VoxelShape shapeOf(BlockState state) {
            if (state.getValue(EDGE) != Edge.VERTICAL) return super.shapeOf(state);
            return shapeCache.computeIfAbsent(state, s -> {
                double[][] v = new double[boxes().length][];
                for (int i = 0; i < v.length; i++) {
                    double[] b = boxes()[i];
                    v[i] = new double[]{b[1], b[0], b[2], b[4], b[3], b[5]};
                }
                return shapeFor(v, 0, yStepsOf(s.getValue(FACING)));
            });
        }

        private final Map<BlockState, VoxelShape> shapeCache = new HashMap<>();

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapeOf(state);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Vec3 hit = ctx.getClickLocation().subtract(Vec3.atLowerCornerOf(ctx.getClickedPos()));
            BlockState best = defaultBlockState();
            double bestDist = Double.MAX_VALUE;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                for (Edge e : Edge.values()) {
                    BlockState st = defaultBlockState().setValue(FACING, d).setValue(EDGE, e);
                    double dist = shapeOf(st).bounds().getCenter().distanceToSqr(hit);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = st;
                    }
                }
            }
            return best;
        }
    }

    // ------------------------------------------------------------------------------------------ bench, decorative wall
    public static final class Horiz4 extends PartBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

        Horiz4(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{0, yStepsOf(s.getValue(FACING))};
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        }
    }

    // ------------------------------------------------------------------------------------------ pedestal
    /** BTW pedestal up (wide base below) or down (hangs from the ceiling). Click in the top half or on the bottom face for down. */
    public static final class Half2 extends PartBlock {
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Half> HALF = BlockStateProperties.HALF;

        Half2(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
            registerDefaultState(stateDefinition.any().setValue(HALF, Half.BOTTOM));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HALF);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{s.getValue(HALF) == Half.TOP ? 2 : 0, 0};
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Direction face = ctx.getClickedFace();
            double y = ctx.getClickLocation().y - ctx.getClickedPos().getY();
            boolean down = face == Direction.DOWN || (face != Direction.UP && y > 0.5);
            return defaultBlockState().setValue(HALF, down ? Half.TOP : Half.BOTTOM);
        }
    }

    // ------------------------------------------------------------------------------------------ decorative wall
    public static final class Fence4 extends PartBlock {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty NORTH = BlockStateProperties.NORTH;
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty EAST = BlockStateProperties.EAST;
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty SOUTH = BlockStateProperties.SOUTH;
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty WEST = BlockStateProperties.WEST;
        private final double[][] arms;
        private final Map<BlockState, VoxelShape> collision = new HashMap<>();

        Fence4(BlockBehaviour.Properties p, double[][] boxes, double[][] arms) {
            super(p, boxes);
            this.arms = arms == null ? new double[0][] : arms;
            registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false));
        }

        public static net.minecraft.world.level.block.state.properties.BooleanProperty prop(Direction d) {
            return switch (d) {
                case NORTH -> NORTH;
                case EAST -> EAST;
                case SOUTH -> SOUTH;
                default -> WEST;
            };
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(NORTH, EAST, SOUTH, WEST);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{0, 0};
        }

        @Override
        public VoxelShape shapeOf(BlockState state) {
            return collision.computeIfAbsent(state, s -> build(s, false));
        }

        private final Map<BlockState, VoxelShape> outline = new HashMap<>();

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return outline.computeIfAbsent(state, s -> build(s, true));
        }

        @Override
        public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapeOf(state);
        }

        private VoxelShape build(BlockState s, boolean visual) {
            VoxelShape out = Shapes.empty();
            for (double[] b : boxes()) {
                out = Shapes.or(out, Block.box(b[0], b[1], b[2], b[3], visual ? b[4] : Math.max(b[4], 24), b[5]));
            }
            if (arms.length == 0) return out;
            double[] u = {99, 99, 99, -99, -99, -99};
            for (double[] a : arms) {
                for (int i = 0; i < 3; i++) {
                    u[i] = Math.min(u[i], a[i]);
                    u[i + 3] = Math.max(u[i + 3], a[i + 3]);
                }
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!s.getValue(prop(d))) continue;
                if (visual) {
                    for (double[] a : arms) {
                        double[] r = PartGeometry.rotate(a, 0, yStepsOf(d));
                        out = Shapes.or(out, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
                    }
                } else {
                    double[] r = PartGeometry.rotate(new double[]{u[0], 0, u[2], u[3], 24, u[5]}, 0, yStepsOf(d));
                    out = Shapes.or(out, Block.box(r[0], r[1], r[2], r[3], r[4], r[5]));
                }
            }
            return out;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return connections(defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
        }

        private BlockState connections(BlockState base, net.minecraft.world.level.LevelReader level, BlockPos pos) {
            BlockState out = base;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                out = out.setValue(prop(d), connects(level, pos.relative(d), d));
            }
            return out;
        }

        private static boolean connects(net.minecraft.world.level.LevelReader level, BlockPos pos, Direction from) {
            BlockState n = level.getBlockState(pos);
            Block b = n.getBlock();
            if (b instanceof Fence4 || b instanceof net.minecraft.world.level.block.FenceBlock
                    || b instanceof net.minecraft.world.level.block.FenceGateBlock || b instanceof net.minecraft.world.level.block.WallBlock) {
                return true;
            }
            return !n.is(net.minecraft.tags.BlockTags.LEAVES) && n.isFaceSturdy(level, pos, from.getOpposite());
        }

        @Override
        public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, net.minecraft.world.level.LevelAccessor level,
                                      BlockPos pos, BlockPos neighborPos) {
            if (dir.getAxis().isHorizontal()) {
                return state.setValue(prop(dir), connects(level, neighborPos, dir));
            }
            return state;
        }
    }

    // ------------------------------------------------------------------------------------------ column, bench, table
    public static final class Fixed extends PartBlock {
        Fixed(BlockBehaviour.Properties p, double[][] boxes) {
            super(p, boxes);
        }

        @Override
        protected int[] rotation(BlockState s) {
            return new int[]{0, 0};
        }
    }
}
