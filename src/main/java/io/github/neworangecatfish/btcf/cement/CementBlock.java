package io.github.neworangecatfish.btcf.cement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW cement (CementBlock and CementTileEntity, read): a poured liquid that spreads like a fluid and dries into stone.
 * A bucket places a source (spread distance 0). A cement block with open space below pours down (distance + 1, up to
 * 16); on a floor it spreads to its four sides. Every tick (20 game ticks) the dry time counts up, held back by
 * neighbours closer to the source that are still wetter; above 12 the block becomes stone. A block whose neighbours
 * are closer to a source than it is takes the smaller distance and starts drying again.
 * BTW keeps distance and dry time in a tile entity; here they are block state properties (221 states), so no block
 * entity is needed. Written new; the rules above are BTW CE's.
 * The model height follows BTW's render height (see tools/gen_registry.py) and cement from 8 of 12 dry time uses the
 * drying texture. The collision box stays half height (BTW getBoundingBox).
 */
public class CementBlock extends Block {
    public static final int MAX_SPREAD = 16;
    public static final int TICKS_TO_DRY = 12;
    public static final int TICK_RATE = 20;
    /** Nightmare Mode (1.1.6 CementBlockMixin, MIT): cement ticks every 10 game ticks, so it spreads and dries twice as fast. */
    public static final int NIGHTMARE_TICK_RATE = 10;

    public static int tickRate() {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? NIGHTMARE_TICK_RATE : TICK_RATE;
    }
    public static final IntegerProperty DIST = IntegerProperty.create("dist", 0, MAX_SPREAD);
    public static final IntegerProperty DRY = IntegerProperty.create("dry", 0, TICKS_TO_DRY);
    private static final VoxelShape HALF = Block.box(0, 0, 0, 16, 8, 16);

    public CementBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DIST, 0).setValue(DRY, 0));
    }

    /** A fresh cement block as a bucket places it. */
    public BlockState source() {
        return defaultBlockState();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIST, DRY);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return level.getBlockState(pos.above()).is(this) ? net.minecraft.world.phys.shapes.Shapes.block() : HALF;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(state, level, pos, random);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) level.scheduleTick(pos, this, tickRate());
    }

    @Override
    public boolean canBeReplaced(BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return true;
    }

    // ---------------------------------------------------------------- the BTW tick

    private int dist(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.is(this) ? s.getValue(DIST) : -1;
    }

    private int dry(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.is(this) ? s.getValue(DRY) : 0;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) return;
        int dist = dist(level, pos);
        if (dist > 0) {
            int newDist = -100;
            for (Direction d : new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.UP}) {
                newDist = lesserDist(level, pos.relative(d), newDist);
            }
            newDist = newDist < 0 ? -1 : newDist + 1;
            int up = dist(level, pos.above());
            if (up >= 0 && up < newDist) newDist = up + 1;
            if (newDist > 0 && newDist < dist) {
                dist = newDist;
                level.setBlock(pos, level.getBlockState(pos).setValue(DIST, dist).setValue(DRY, 0), 3);
            }
        }
        int dry = dry(level, pos) + 1;
        int minDry = minDryOfCloserNeighbours(level, pos, dist);
        if (minDry <= dry) dry = minDry <= 0 ? 0 : minDry - 1;
        if (dry > TICKS_TO_DRY) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            return;
        }
        level.setBlock(pos, level.getBlockState(pos).setValue(DRY, dry), 3);
        level.scheduleTick(pos, this, tickRate());
        BlockPos below = pos.below();
        if (open(level, below)) {
            if (dist + 1 <= MAX_SPREAD) place(level, below, dist + 1);
        } else if (dist >= 0 && (dist == 0 || blocksFlow(level, below))) {
            int spread = dist + 1;
            if (spread <= MAX_SPREAD) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos side = pos.relative(d);
                    if (!blocksFlow(level, side) && !(level.getBlockState(side).is(this) && dist(level, side) == 0)) {
                        if (open(level, side)) place(level, side, spread);
                    }
                }
            }
        }
    }

    private int lesserDist(Level level, BlockPos p, int src) {
        int target = dist(level, p);
        if (target < 0) return src;
        return src >= 0 && target >= src ? src : target;
    }

    private int minDryOfCloserNeighbours(Level level, BlockPos pos, int dist) {
        int min = 1000;
        for (Direction d : new Direction[]{Direction.UP, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH}) {
            BlockPos n = pos.relative(d);
            BlockState s = level.getBlockState(n);
            if (s.is(this) && s.getValue(DIST) < dist && s.getValue(DRY) < min) min = s.getValue(DRY);
        }
        return min;
    }

    private void place(Level level, BlockPos p, int dist) {
        if (!level.getBlockState(p).isAir()) level.destroyBlock(p, true); // BTW drops what cement washes away
        level.setBlock(p, defaultBlockState().setValue(DIST, dist).setValue(DRY, 0), 3);
    }

    private boolean open(Level level, BlockPos p) {
        if (p.getY() < level.getMinBuildHeight()) return false;
        return !level.getBlockState(p).is(this) && !blocksFlow(level, p);
    }

    /**
     * BTW getPreventsFluidFlow: the vanilla 1.6.4 rule (solid blocks, doors, signs and ladders stop a fluid) except
     * for placed buckets, baskets and sugar cane, which BTW lets fluids run through. Other blocks (flowers, grass,
     * snow, water) do not stop cement and are replaced by it. (read for the three exceptions, inferred for the base rule)
     */
    private boolean blocksFlow(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.is(this)) return false;
        if (s.getBlock() instanceof io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock || s.is(Blocks.SUGAR_CANE)) return false;
        var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock());
        if (key != null && key.getNamespace().equals("btcf") && key.getPath().contains("basket")) return false;
        return s.blocksMotion() || s.is(net.minecraft.tags.BlockTags.DOORS) || s.is(net.minecraft.tags.BlockTags.ALL_SIGNS)
                || s.is(net.minecraft.tags.BlockTags.CLIMBABLE);
    }
}
