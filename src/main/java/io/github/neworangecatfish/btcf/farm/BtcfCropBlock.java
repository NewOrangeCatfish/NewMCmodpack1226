package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW "daily growth" crops: wheat (and its top block), carrots, potatoes, hemp roots. A crop grows at most once per day (the flag
 * {@code grown_today} is reset at night), needs light 9 and wet farmland, and grows with chance 0.4 per random tick (0.8 on
 * fertilized farmland). Wheat at stage 6 needs air above and grows its top block with it. Hemp roots at stage 7 can grow
 * the hemp top block above them. Rules are in {@link CropRules}. Drops are in the loot tables (only fully grown crops drop).
 * Weeds and grazing are not ported yet.
 */
public class BtcfCropBlock extends BushBlock {
    public enum Kind { WHEAT, WHEAT_TOP, CARROT, POTATO, HEMP_ROOTS }

    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 7);
    public static final BooleanProperty GROWN_TODAY = BooleanProperty.create("grown_today");
    /** The weed level of the farmland below, copied here so the model can show the weeds. */
    public static final IntegerProperty WEEDS = IntegerProperty.create("weeds", 0, 7);

    private final Kind kind;
    private final int fullAge;

    public BtcfCropBlock(Properties properties, Kind kind) {
        super(properties.randomTicks().noCollission());
        this.kind = kind;
        this.fullAge = kind == Kind.WHEAT_TOP ? 3 : 7;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(GROWN_TODAY, false).setValue(WEEDS, 0));
    }

    public Kind kind() {
        return kind;
    }

    public int fullAge() {
        return fullAge;
    }

    public boolean isFullyGrown(BlockState state) {
        return state.getValue(AGE) >= fullAge;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, GROWN_TODAY, WEEDS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double h = isFullyGrown(state) && kind != Kind.WHEAT_TOP ? 16.0 : (1 + Math.min(state.getValue(AGE), 7)) * 2.0;
        double w = kind == Kind.HEMP_ROOTS ? 4.8 : 2.0;
        return Block.box(w, 0.0, w, 16.0 - w, h, 16.0 - w);
    }

    @Override
    protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
        if (kind == Kind.WHEAT_TOP) {
            return below.is(BtcfBlocks.get("wheat_crop")) && below.getValue(AGE) >= 7;
        }
        return CropSoil.canHoldCrops(below);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        // BushBlock asks Forge's plant types when the state is this block; the rules here are the BTW ones
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        BlockState st = super.getStateForPlacement(ctx);
        if (st == null) return null;
        return st.setValue(WEEDS, BtcfFarmlandBlock.weedLevel(ctx.getLevel().getBlockState(ctx.getClickedPos().below())));
    }

    /** Using a plant with weeds around it pulls the weeds (BTW PlantsBlock.onBlockActivated). */
    @Override
    public net.minecraft.world.InteractionResult use(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.phys.BlockHitResult hit) {
        if (state.getValue(WEEDS) > 0) {
            if (!level.isClientSide) BtcfFarmlandBlock.setWeeds(level, pos.below(), 0);
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        return net.minecraft.world.InteractionResult.PASS;
    }

    private BlockPos soilPos(BlockPos pos) {
        return kind == Kind.WHEAT_TOP ? pos.below(2) : pos.below();
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        BlockState soil = level.getBlockState(soilPos(pos));
        boolean harvest = io.github.neworangecatfish.btcf.nightmare.RandomEvents.is(
                io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event.GREAT_HARVEST);
        // Nightmare Mode: under Dark Stormy Night crops grow as in a Great Harvest, without light, but weeds stay
        if ((harvest || stormGrowth() && BtcfFarmlandBlock.weedLevel(soil) == 0) && greatHarvest(state, level, pos, random, soil)) {
            return;
        }
        if (BtcfFarmlandBlock.weedLevel(soil) > 0) return; // weeds stop the growth of crops
        boolean fertilized = CropSoil.isFertilized(soil);
        if (kind == Kind.HEMP_ROOTS && isFullyGrown(state)) {
            growHempTop(state, level, pos, random, soil);
            return;
        }
        if (isFullyGrown(state)) return;
        // Nightmare Mode's Real Time: the day is 36 times longer, so crops keep their own clock and need no light (MIT)
        boolean realTime = io.github.neworangecatfish.btcf.nightmare.NightmareToggles.realTime();
        if (CropRules.isFlagResetTime(realTime ? level.getGameTime() : level.getDayTime())) {
            if (state.getValue(GROWN_TODAY)) level.setBlock(pos, state.setValue(GROWN_TODAY, false), 2);
            return;
        }
        if (state.getValue(GROWN_TODAY)) return;
        if (!realTime && level.getRawBrightness(pos, 0) < CropRules.LIGHT_FOR_GROWTH || !CropSoil.isHydrated(soil)) return;
        if (random.nextFloat() <= CropRules.growthChance(fertilized)) grow(state, level, pos, soil, fertilized, random);
    }

    /**
     * Nightmare Mode's Great Harvest: the weeds go, and a watered crop grows on every random tick whether or not it already grew
     * today, one time in two by a second stage. Returns false for a crop the normal rules should still handle.
     */
    public boolean greatHarvest(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, BlockState soil) {
        if (BtcfFarmlandBlock.weedLevel(soil) > 0) {
            BtcfFarmlandBlock.setWeeds(level, soilPos(pos), 0);
            return true;
        }
        if (isFullyGrown(state) || !CropSoil.isHydrated(soil)) return false;
        boolean fertilized = CropSoil.isFertilized(soil);
        grow(state, level, pos, soil, fertilized, random);
        BlockState next = level.getBlockState(pos);
        if (random.nextBoolean() && next.is(this) && !isFullyGrown(next)) {
            grow(next, level, pos, soil, fertilized, random);
        }
        return true;
    }

    private void grow(BlockState state, ServerLevel level, BlockPos pos, BlockState soil, boolean fertilized, RandomSource random) {
        int age = state.getValue(AGE);
        if (kind == Kind.WHEAT && age == 6) {
            if (!level.isEmptyBlock(pos.above())) return; // wheat needs air above to reach its last stage
            BlockState top = BtcfBlocks.get("wheat_crop_top").defaultBlockState()
                    .setValue(GROWN_TODAY, !fertilized);
            level.setBlock(pos.above(), top, 3);
        }
        int next = age + 1;
        level.setBlock(pos, state.setValue(AGE, next)
                .setValue(GROWN_TODAY, kind == Kind.HEMP_ROOTS
                        ? CropRules.setsGrownFlagFast(fertilized, next, random.nextInt(CropRules.FAST_FLAG_ODDS))
                        : CropRules.setsGrownFlagFood(fertilized, next, kind == Kind.WHEAT_TOP, random.nextInt(CropRules.FOOD_FLAG_ROLLS))), 2);
        if (next >= fullAge) CropSoil.onFullyGrown(level, soilPos(pos));
    }

    private static boolean stormGrowth() {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                && io.github.neworangecatfish.btcf.nightmare.NightmareState.darkStormyNight();
    }

    private void growHempTop(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, BlockState soil) {
        int light = stormGrowth() ? 1 : io.github.neworangecatfish.btcf.nightmare.NightmareToggles.realTime() ? 0 : CropRules.LIGHT_FOR_GROWTH;
        if (!level.isEmptyBlock(pos.above()) || level.getRawBrightness(pos, 0) < light
                || !CropSoil.isHydrated(soil)) return;
        if (random.nextFloat() <= CropRules.HEMP_TOP_CHANCE) {
            level.setBlockAndUpdate(pos.above(), BtcfBlocks.get("hemp_crop").defaultBlockState());
        }
    }

    /**
     * Breaking the wheat top breaks the wheat below it too; the base only drops when the top was fully grown (BTW).
     * With the difficulty switch ShouldFarmlandRequireReTilling, farmland under a removed crop turns back into loose dirt.
     */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (kind != Kind.WHEAT_TOP && !level.isClientSide && !state.is(newState.getBlock())
                && level.getBlockState(pos.below()).getBlock() instanceof BtcfFarmlandBlock
                && FarmRules.flag(level, "ShouldFarmlandRequireReTilling")) {
            level.setBlockAndUpdate(pos.below(), BtcfBlocks.get("loose_dirt").defaultBlockState());
        }
        if (kind == Kind.WHEAT_TOP && !level.isClientSide && !state.is(newState.getBlock())) {
            BlockPos below = pos.below();
            if (level.getBlockState(below).is(BtcfBlocks.get("wheat_crop"))) {
                if (isFullyGrown(state)) {
                    level.destroyBlock(below, true);
                } else {
                    level.removeBlock(below, false);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
