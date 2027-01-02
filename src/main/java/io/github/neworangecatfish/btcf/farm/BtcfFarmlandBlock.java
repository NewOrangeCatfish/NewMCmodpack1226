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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW farmland (FarmlandBlockBase and FarmlandBlock): wet or dry, no moisture steps. Water within 4 blocks (2 in a dry
 * biome) on its level or one above, or rain, makes it wet; otherwise a wet farmland dries, and a dry one reverts to loose
 * dirt (1 in 8 per random tick) unless a crop stands on it. Falling on it can break it, a solid block above turns it
 * back to loose dirt. Fertilized farmland is a separate block that behaves the same and turns into plain farmland when a plant on it is fully grown.
 */
public class BtcfFarmlandBlock extends Block {
    public static final BooleanProperty HYDRATED = BooleanProperty.create("hydrated");
    /** Weed level 0 to 7 (BTW keeps it in the farmland). Weeds above block the growth of crops. */
    public static final IntegerProperty WEEDS = IntegerProperty.create("weeds", 0, 7);
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
    private final boolean fertilized;

    public BtcfFarmlandBlock(Properties properties, boolean fertilized) {
        super(properties.randomTicks());
        this.fertilized = fertilized;
        registerDefaultState(stateDefinition.any().setValue(HYDRATED, false).setValue(WEEDS, 0));
    }

    public boolean fertilized() {
        return fertilized;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HYDRATED, WEEDS);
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
        } else if (random.nextInt(8) == 0 && !crop(level.getBlockState(pos.above()))) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
        }
        BlockState now = level.getBlockState(pos);
        if (now.is(this) && !snowedOn(level, pos, random) && FarmRules.flag(level, "ShouldWeedsGrow")) updateWeeds(now, level, pos, random);
    }

    /** BTW checkForSnowReversion: while snow falls on it, unlit farmland turns into loose dirt under snow (1 in 2). */
    private static boolean snowedOn(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        if (!level.isRaining() || !openSky(level, above)
                || level.getBiome(above).value().getPrecipitationAt(above) != net.minecraft.world.level.biome.Biome.Precipitation.SNOW) {
            return false;
        }
        if (random.nextInt(2) == 0 && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, above) < 10) {
            level.setBlockAndUpdate(pos, BtcfBlocks.get("loose_dirt").defaultBlockState());
            if (level.isEmptyBlock(above) && Blocks.SNOW.defaultBlockState().canSurvive(level, above)) {
                level.setBlockAndUpdate(above, Blocks.SNOW.defaultBlockState());
            }
        }
        return true;
    }

    /**
     * BTW weed growth (FarmlandBlock.updateWeedGrowth): weeds start at night (1 in 20 per random tick) on open farmland or
     * under a crop, then grow one level per half day (odd levels in daylight, even levels at night). Level 7 in daylight
     * kills the plant above when the difficulty says so. Weeds cannot share the space of other blocks.
     */
    private void updateWeeds(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int w = state.getValue(WEEDS);
        BlockPos above = pos.above();
        boolean night = CropRules.isFlagResetTime(level.getDayTime());
        if (level.isEmptyBlock(above)) {
            if (night && random.nextInt(20) == 0 && openSky(level, above)) setWeeds(level, pos, 1);
        } else if (canShareSpace(level.getBlockState(above))) {
            if (!night) {
                if (openSky(level, above)) {
                    if (w == 7 && FarmRules.flag(level, "ShouldWeedsKillPlants")) {
                        setWeeds(level, pos, 0);
                        level.setBlockAndUpdate(above, Blocks.GRASS.defaultBlockState());
                    } else if (w % 2 == 1) {
                        setWeeds(level, pos, w + 1);
                    }
                }
            } else if (w == 0) {
                if (random.nextInt(20) == 0) setWeeds(level, pos, 1);
            } else if (w % 2 == 0) {
                setWeeds(level, pos, w + 1);
            }
        } else if (w > 0) {
            setWeeds(level, pos, 0);
        }
    }

    /** Whether a position sees the sky (BTW "natural light"). Tests replace it, their arenas sit under other structures. */
    public static java.util.function.BiPredicate<net.minecraft.world.level.LevelReader, BlockPos> skyTest =
            (level, pos) -> level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos) >= 11; // BTW: natural light 11

    private static boolean openSky(net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return skyTest.test(level, pos);
    }

    /** Crops and weeds can have weeds under or in them, saplings and everything else cannot. */
    public static boolean canShareSpace(BlockState above) {
        return above.getBlock() instanceof BtcfCropBlock c && c.kind() != BtcfCropBlock.Kind.WHEAT_TOP || above.getBlock() instanceof BtcfWeedsBlock;
    }

    /** Set the weed level of the farmland at pos and bring the block above in line (weeds block, crop picture). */
    public static void setWeeds(net.minecraft.world.level.Level level, BlockPos pos, int w) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof BtcfFarmlandBlock)) return;
        level.setBlock(pos, st.setValue(WEEDS, w), 2);
        BlockPos above = pos.above();
        BlockState a = level.getBlockState(above);
        if (a.getBlock() instanceof BtcfCropBlock && a.hasProperty(BtcfCropBlock.WEEDS)) {
            level.setBlock(above, a.setValue(BtcfCropBlock.WEEDS, w), 2);
        } else if (a.getBlock() instanceof BtcfWeedsBlock) {
            if (w == 0) level.removeBlock(above, false);
            else level.setBlock(above, a.setValue(BtcfWeedsBlock.WEEDS, w), 2);
        } else if (w > 0 && a.isAir()) {
            level.setBlock(above, BtcfBlocks.get("weeds").defaultBlockState().setValue(BtcfWeedsBlock.WEEDS, w), 3);
        }
    }

    public static int weedLevel(BlockState soil) {
        return soil.getBlock() instanceof BtcfFarmlandBlock ? soil.getValue(WEEDS) : 0;
    }

    private static boolean crop(BlockState above) {
        return above.getBlock() instanceof BtcfCropBlock || above.getBlock() instanceof HempTopBlock || above.getBlock() instanceof BtcfWeedsBlock;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        BlockState above = level.getBlockState(pos.above());
        // BTW: a solid block on top, or nothing underneath to hold it up, turns farmland back into loose dirt
        if (above.isSolidRender(level, pos.above()) || above.isFaceSturdy(level, pos.above(), net.minecraft.core.Direction.DOWN)
                || net.minecraft.world.level.block.FallingBlock.isFree(level.getBlockState(pos.below()))) {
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

    // an item at rest moves every few ticks, which is when this is called for it
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        Fertilizer.tossed(level, pos, entity);
        super.stepOn(level, pos, state, entity);
    }
}
