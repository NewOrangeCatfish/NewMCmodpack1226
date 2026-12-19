package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW farmland (FarmlandBlockBase and FarmlandBlock): wet or dry, no moisture steps. Water within 4 blocks (2 in a dry
 * biome) on its level or one above, or rain, makes it wet; otherwise a wet farmland dries, and a dry one reverts to loose
 * dirt (1 in 8 per random tick) unless a crop stands on it. Falling on it can break it, a solid block above turns it
 * back to loose dirt. Fertilized farmland is a separate block and never reverts by itself.
 */
public class BtcfFarmlandBlock extends Block {
    public static final BooleanProperty HYDRATED = BooleanProperty.create("hydrated");
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
    private final boolean fertilized;

    public BtcfFarmlandBlock(Properties properties, boolean fertilized) {
        super(properties.randomTicks());
        this.fertilized = fertilized;
        registerDefaultState(stateDefinition.any().setValue(HYDRATED, false));
    }

    public boolean fertilized() {
        return fertilized;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HYDRATED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (irrigated(level, pos) || level.isRainingAt(pos.above())) {
            if (!state.getValue(HYDRATED)) level.setBlock(pos, state.setValue(HYDRATED, true), 2);
        } else if (state.getValue(HYDRATED)) {
            level.setBlock(pos, state.setValue(HYDRATED, false), 2);
        } else if (!fertilized && random.nextInt(8) == 0 && !crop(level.getBlockState(pos.above()))) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
        }
    }

    private static boolean crop(BlockState above) {
        return above.getBlock() instanceof BtcfCropBlock || above.getBlock() instanceof HempTopBlock;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        BlockState above = level.getBlockState(pos.above());
        if (above.isSolidRender(level, pos.above()) || above.isFaceSturdy(level, pos.above(), net.minecraft.core.Direction.DOWN)) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
        }
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (!level.isClientSide && level.random.nextFloat() < fallDistance - 0.75F) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    /** Water on the farmland's level or the level above within the horizontal range (BTW hasIrrigatingBlocks). */
    public static boolean irrigated(LevelReader level, BlockPos pos) {
        int range = hydrationRange(level, pos);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-range, 0, -range), pos.offset(range, 1, range))) {
            if (level.getFluidState(p).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    /** 4 blocks, 2 in biomes without rain (deserts). */
    public static int hydrationRange(LevelReader level, BlockPos pos) {
        return level.getBiome(pos).value().hasPrecipitation() ? 4 : 2;
    }
}
