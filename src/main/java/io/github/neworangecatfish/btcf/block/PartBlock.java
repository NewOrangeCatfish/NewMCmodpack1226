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
 *   <li>{@code quad8}: corner and moulding, one of eight positions (FACING and HALF). Eight edges or corners only:
 *       the four vertical moulding edges are not placeable (approximation, BTW has twelve).</li>
 *   <li>{@code horiz4}: bench and decorative wall, four facings.</li>
 *   <li>{@code none}: column, pedestal, table.</li>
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
        return switch (orient) {
            case "dir6" -> new Dir6(p, boxes);
            case "quad8" -> new Quad8(p, boxes);
            case "horiz4" -> new Horiz4(p, boxes);
            case "none" -> new Fixed(p, boxes);
            default -> throw new IllegalArgumentException("unknown part orientation " + orient);
        };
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

    // ------------------------------------------------------------------------------------------ column, pedestal, table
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
