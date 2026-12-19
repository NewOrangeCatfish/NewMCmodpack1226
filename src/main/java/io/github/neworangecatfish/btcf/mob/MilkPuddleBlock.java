package io.github.neworangecatfish.btcf.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW MilkBlock (and ChocolateMilkBlock): a puddle one sixteenth of a block high that falls like sand and dries up. It checks for a
 * fall, then waits 40 ticks twice (decay level 0, 1) and vanishes. Squirting cows and pushed milk buckets make it.
 */
public class MilkPuddleBlock extends FallingBlock {
    public static final IntegerProperty DECAY = IntegerProperty.create("decay", 0, 1);
    public static final int DECAY_TICK_RATE = 40;
    private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0);

    public MilkPuddleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DECAY, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(DECAY);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** BTW: an empty bucket under a puddle takes it (the falling milk entity fills it). True when the puddle was used up. */
    private boolean fillBucketBelow(net.minecraft.world.level.Level level, BlockPos pos) {
        var content = this == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("chocolate_milk_fluid")
                ? io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.Content.CHOCOLATE
                : io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.Content.MILK;
        if (io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.tryFill(level, pos.below(), content)) {
            level.removeBlock(pos, false);
            return true;
        }
        return false;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (fillBucketBelow(level, pos)) {
            return;
        }
        if (isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            super.tick(state, level, pos, random);
            return;
        }
        if (state.getValue(DECAY) < 1) {
            level.setBlock(pos, state.setValue(DECAY, 1), 2);
            level.scheduleTick(pos, this, DECAY_TICK_RATE);
        } else {
            level.removeBlock(pos, false);
        }
    }

    /** A falling block asks for a tick on every neighbour change; that would speed up the drying, so only ask when it can fall. */
    @Override
    public BlockState updateShape(BlockState state, net.minecraft.core.Direction dir, BlockState neighbour,
            net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (isFree(level.getBlockState(pos.below()))) {
            level.scheduleTick(pos, this, 2);
        }
        return state;
    }

    @Override
    public void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, isFree(level.getBlockState(pos.below())) ? 2 : DECAY_TICK_RATE);
    }
}
