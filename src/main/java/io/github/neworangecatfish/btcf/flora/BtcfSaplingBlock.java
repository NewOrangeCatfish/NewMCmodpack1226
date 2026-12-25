package io.github.neworangecatfish.btcf.flora;

import io.github.neworangecatfish.btcf.farm.CropRules;
import io.github.neworangecatfish.btcf.farm.CropSoil;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW sapling (SaplingBlock): eight growth stages, "daily growth" like crops (one stage a day, chance 0.4, light 9, no
 * water needed; fertilized soil doubles the chance). Once fully grown, every successful growth roll tries to grow the
 * tree (vanilla tree growers, including the 2x2 spruce and jungle trees). Saplings drop themselves at any stage.
 * (read) SaplingBlock. Not ported: vases and planters as soil, the BTW tree shapes, sapling drops of leaves.
 */
public class BtcfSaplingBlock extends BushBlock {
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 7);
    public static final BooleanProperty GROWN_TODAY = BooleanProperty.create("grown_today");
    private static final VoxelShape SHAPE = Block.box(1.6, 0.0, 1.6, 14.4, 12.8, 14.4);

    private final AbstractTreeGrower grower;

    public BtcfSaplingBlock(Properties properties, AbstractTreeGrower grower) {
        super(properties.randomTicks().noCollission());
        this.grower = grower;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(GROWN_TODAY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, GROWN_TODAY);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** Dirt family blocks and loose dirt. */
    public static boolean canGrowOn(BlockState soil) {
        return soil.is(BlockTags.DIRT) || soil.is(BtcfBlocks.get("loose_dirt")) || soil.is(BtcfBlocks.get("loose_sparse_grass"));
    }

    @Override
    protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
        return canGrowOn(below) || CropSoil.canHoldCrops(below);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        // Nightmare Mode's Real Time: saplings count days by the world's age, not by its slow clock (MIT)
        if (CropRules.isFlagResetTime(io.github.neworangecatfish.btcf.nightmare.NightmareToggles.realTime()
                ? level.getGameTime() : level.getDayTime())) {
            if (state.getValue(GROWN_TODAY)) level.setBlock(pos, state.setValue(GROWN_TODAY, false), 2);
            return;
        }
        if (state.getValue(GROWN_TODAY) || level.getRawBrightness(pos, 0) < CropRules.LIGHT_FOR_GROWTH) return;
        boolean fertilized = CropSoil.isFertilized(level.getBlockState(pos.below()));
        if (random.nextFloat() > CropRules.growthChance(fertilized)) return;
        int age = state.getValue(AGE);
        if (age >= 7) {
            grower.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
        } else {
            int next = age + 1;
            boolean flag = next < 7 && CropRules.setsGrownFlagFast(fertilized, next, random.nextInt(CropRules.FAST_FLAG_ODDS));
            level.setBlock(pos, state.setValue(AGE, next).setValue(GROWN_TODAY, flag), 2);
        }
    }
}
