package io.github.neworangecatfish.btcf.endgame.blight;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * The blight (BTW AestheticOpaqueEarthBlock subtypes 0 to 5): a spreading, dirt-like block planted by spawn anchors.
 * Stage 0, 1, 2 and 4 are the surface blights (BTW levels 0 to 3), stage 3 and 5 are the roots the blight grows when
 * covered. Spreads by random ticks to grass, dirt, loose dirt and more (mycelium from level 2, farmland from level 1),
 * grows older beside water, lava and nether portals, kills leaves (and vines from level 2), is turned back into loose
 * dirt by a hoe, drops 8 piles of dirt and lets saplings grow. Not done: client texture variants beyond the 6 stages.
 */
public class BlightBlock extends Block {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 5);
    /** BTW subtypeToBlightLevel / blightLevelToSubtype. */
    public static final int[] STAGE_TO_LEVEL = {0, 1, 2, 2, 3, 3};
    public static final int[] LEVEL_TO_STAGE = {0, 1, 2, 4};
    public static final int DIRT_PILES = 8;

    public BlightBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public static BlockBehaviour.Properties defaultProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.5F).sound(SoundType.GRAVEL).randomTicks();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }

    public static boolean isSurface(int stage) {
        return stage != 3 && stage != 5;
    }

    public BlockState withStage(int stage) {
        return defaultBlockState().setValue(STAGE, stage);
    }

    // ------------------------------------------------------------------ rules

    /** BTW getCanBlightSpreadToBlock for the blocks that exist. */
    public static boolean canSpreadTo(BlockState target, int blightLevel) {
        if (target.is(Blocks.GRASS_BLOCK) || target.is(Blocks.DIRT)) return true;
        if (target.is(Blocks.MYCELIUM)) return blightLevel >= 2;
        if (target.is(Blocks.FARMLAND)) return blightLevel >= 1;
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(target.getBlock());
        return key != null && key.getNamespace().equals(BtcfInfo.MOD_ID)
                && (key.getPath().equals("loose_dirt") || key.getPath().equals("loose_sparse_grass")
                || (key.getPath().equals("farmland") || key.getPath().equals("fertilized_farmland")) && blightLevel >= 1);
    }

    private static boolean covered(ServerLevel level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBlockState(above).getLightBlock(level, above) > 2;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (convertSurface(state, level, pos)) return;
        int stage = state.getValue(STAGE);
        if (stage == 1) killLeaves(level, pos, rnd, false);
        else if (stage >= 2) killLeaves(level, pos, rnd, true);
        if (level.dimension() != Level.END) {
            spread(state, level, pos, rnd);
            evolve(level.getBlockState(pos), level, pos, rnd);
        }
    }

    /** Covered surface blight turns into dirt (stage 0) or roots (2, 4); uncovered roots grow back. Returns true when it changed. */
    public boolean convertSurface(BlockState state, ServerLevel level, BlockPos pos) {
        int stage = state.getValue(STAGE);
        if (covered(level, pos)) {
            if (stage == 0) { level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState()); return true; }
            if (stage == 2) { level.setBlockAndUpdate(pos, withStage(3)); return true; }
            if (stage == 4) { level.setBlockAndUpdate(pos, withStage(5)); return true; }
        } else {
            if (stage == 3) { level.setBlockAndUpdate(pos, withStage(2)); return true; }
            if (stage == 5) { level.setBlockAndUpdate(pos, withStage(4)); return true; }
        }
        return false;
    }

    private void killLeaves(ServerLevel level, BlockPos pos, RandomSource rnd, boolean vines) {
        for (int i = 0; i < 4; i++) {
            BlockPos t = pos.offset(rnd.nextInt(3) - 1, rnd.nextInt(9), rnd.nextInt(3) - 1);
            BlockState s = level.getBlockState(t);
            if (s.is(net.minecraft.tags.BlockTags.LEAVES) || vines && s.is(Blocks.VINE)) level.setBlockAndUpdate(t, Blocks.AIR.defaultBlockState());
        }
    }

    private void spread(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        int stage = state.getValue(STAGE);
        if (stage == 0) {
            spreadTo(level, pos.offset(rnd.nextInt(3) - 1, rnd.nextInt(3) - 1, rnd.nextInt(3) - 1), stage);
        } else if (stage == 1) {
            for (int i = 0; i < 2; i++) spreadTo(level, pos.offset(rnd.nextInt(3) - 1, rnd.nextInt(4) - 1, rnd.nextInt(3) - 1), stage);
        } else {
            for (int i = 0; i < 4; i++) spreadTo(level, pos.offset(rnd.nextInt(3) - 1, rnd.nextInt(5) - 2, rnd.nextInt(3) - 1), stage);
            int roots = STAGE_TO_LEVEL[stage] >= 3 ? 5 : 3;
            if (level.getBlockState(pos.below()).is(Blocks.DIRT)) level.setBlockAndUpdate(pos.below(), withStage(roots));
            if (level.getBlockState(pos.above()).is(Blocks.DIRT)) level.setBlockAndUpdate(pos.above(), withStage(roots));
        }
    }

    /** BTW checkForSpreadToLocation. */
    public void spreadTo(ServerLevel level, BlockPos target, int sourceStage) {
        BlockState t = level.getBlockState(target);
        if (t.isAir()) return;
        int sourceLevel = STAGE_TO_LEVEL[sourceStage];
        if (t.is(this)) {
            int tStage = t.getValue(STAGE);
            int tLevel = STAGE_TO_LEVEL[tStage];
            if (tLevel < sourceLevel) {
                if (isSurface(tStage)) level.setBlockAndUpdate(target, withStage(LEVEL_TO_STAGE[sourceLevel == 3 ? 3 : tLevel + 1]));
                else level.setBlockAndUpdate(target, withStage(5));
            }
        } else if (canSpreadTo(t, sourceLevel)) {
            boolean open = level.getBlockState(target.above()).getLightBlock(level, target.above()) <= 2;
            if (sourceLevel < 3) {
                if (open) level.setBlockAndUpdate(target, withStage(0));
            } else {
                level.setBlockAndUpdate(target, withStage(open ? 4 : 5));
            }
        }
    }

    /** Water makes level 0 into 1, lava level 1 into 2, a nether portal within 3 blocks level 2 into 3 (roots stay roots). */
    private void evolve(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (!state.is(this)) return;
        int stage = state.getValue(STAGE);
        if (stage == 0) {
            if (level.getFluidState(pos.relative(Direction.from3DDataValue(rnd.nextInt(6)))).is(net.minecraft.tags.FluidTags.WATER)) level.setBlockAndUpdate(pos, withStage(1));
        } else if (stage == 1) {
            if (level.getFluidState(pos.relative(Direction.from3DDataValue(rnd.nextInt(6)))).is(net.minecraft.tags.FluidTags.LAVA)) level.setBlockAndUpdate(pos, withStage(2));
        } else if (stage == 2 || stage == 3) {
            BlockPos t = pos.offset(rnd.nextInt(7) - 3, rnd.nextInt(7) - 3, rnd.nextInt(7) - 3);
            if (level.getBlockState(t).is(Blocks.NETHER_PORTAL)) level.setBlockAndUpdate(pos, withStage(stage == 2 ? 4 : 5));
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var pile = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "dirt_pile"));
        List<ItemStack> out = new ArrayList<>();
        if (pile != null && pile != net.minecraft.world.item.Items.AIR) out.add(new ItemStack(pile, DIRT_PILES));
        return out;
    }

    @Nullable
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext ctx, ToolAction action, boolean simulate) {
        if (action == ToolActions.HOE_TILL) {
            Block loose = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "loose_dirt"));
            BlockState to = loose == null || loose == Blocks.AIR ? Blocks.DIRT.defaultBlockState() : loose.defaultBlockState();
            return to;
        }
        return super.getToolModifiedState(state, ctx, action, simulate);
    }

    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        return plantable.getPlantType(level, pos.relative(facing)) == PlantType.PLAINS || super.canSustainPlant(state, level, pos, facing, plantable);
    }
}
