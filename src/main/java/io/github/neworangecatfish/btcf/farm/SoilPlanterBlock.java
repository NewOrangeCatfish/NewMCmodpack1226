package io.github.neworangecatfish.btcf.farm;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * BTW planter with soil (PlanterBlockSoil): a clay planter holding soil, a place for crops and saplings above water
 * or anywhere. It is wet when water touches any of its six sides or rain falls on it; fertilized soil doubles the growth
 * chance and is used up when a plant on it reaches its last stage (the block turns into the plain soil planter).
 * (read) PlanterBlockSoil, PlanterBlockBase. Not ported: fertilizer items thrown onto it, the empty and soul sand planters.
 */
public class SoilPlanterBlock extends Block {
    public static final BooleanProperty HYDRATED = BooleanProperty.create("hydrated");
    private final boolean fertilized;

    public SoilPlanterBlock(Properties properties, boolean fertilized) {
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
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean wet = touchesWater(level, pos) || level.isRainingAt(pos.above());
        if (wet != state.getValue(HYDRATED)) level.setBlock(pos, state.setValue(HYDRATED, wet), 2);
    }

    /** Water (any fluid state of water) in one of the six neighbours. */
    public static boolean touchesWater(net.minecraft.world.level.LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return true;
        }
        return false;
    }

    // an item at rest moves every few ticks, which is when this is called for it
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        Fertilizer.tossed(level, pos, entity);
        super.stepOn(level, pos, state, entity);
    }
}
