package io.github.neworangecatfish.btcf.flora;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW blood wood sapling: stands on soul sand (or a soul sand planter), and in the Nether grows into a blood wood tree on
 * a random tick (1 in 14), which needs three blocks of free space above. The tree is a trunk of three logs with a growing
 * top log; the rest grows through {@link BloodWoodLogBlock}.
 */
public class BloodWoodSaplingBlock extends BushBlock {
    private static final VoxelShape SHAPE = Block.box(1.6, 0, 1.6, 14.4, 12.8, 14.4);
    public static final int TRUNK_HEIGHT = 4;

    public BloodWoodSaplingBlock(Properties properties) {
        super(properties.randomTicks());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
        return below.is(Blocks.SOUL_SAND) || below.is(BtcfBlocks.get("planter_soul_sand"));
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        // BushBlock asks Forge's plant types when the state is this block; the rule here is the BTW one
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }
        if (level.dimension() == Level.NETHER && random.nextInt(4) == 0) growTree(level, pos, random);
    }

    /** BTW attemptToAffectBlockWithSoul: a soul (urn hit) grows the sapling at once, in any dimension; fires fertilize_nether_plant. */
    public static boolean fertilizeWithSoul(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BloodWoodSaplingBlock sapling)) return false;
        io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fireNear(level, pos, 16.0, "fertilize_nether_plant",
                io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts("block", "btcf:blood_wood_sapling"));
        sapling.growTree(level, pos, level.random);
        return true;
    }

    /** BTW attemptToGrowBloodwoodSapling. */
    public boolean growTree(ServerLevel level, BlockPos pos, RandomSource random) {
        for (int i = 1; i < TRUNK_HEIGHT; i++) {
            BlockPos p = pos.above(i);
            if (p.getY() >= level.getMaxBuildHeight() || !(level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced())) return false;
        }
        BloodWoodLogBlock log = (BloodWoodLogBlock) BtcfBlocks.get("blood_wood_log");
        for (int i = 0; i < TRUNK_HEIGHT - 1; i++) level.setBlock(pos.above(i), log.defaultBlockState(), 3);
        BlockPos top = pos.above(TRUNK_HEIGHT - 1);
        level.setBlock(top, log.defaultBlockState().setValue(BloodWoodLogBlock.GROW, 1).setValue(BloodWoodLogBlock.CAN_GROW, true), 3);
        BloodWoodLogBlock.growLeaves(level, top);
        log.grow(level, top, random);
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-1, 0, -1), top.offset(1, 1, 1))) {
            BlockState s = level.getBlockState(p);
            if (s.is(log) && s.getValue(BloodWoodLogBlock.GROW) != 0 && !p.equals(top)) log.grow(level, p, random);
        }
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.GHAST_MOAN, pos, 0); // BTW effect 2228
        return true;
    }
}
