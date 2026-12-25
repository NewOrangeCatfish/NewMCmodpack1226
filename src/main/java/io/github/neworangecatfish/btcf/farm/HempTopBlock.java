package io.github.neworangecatfish.btcf.farm;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The upper half of a hemp plant (BTW HempCropBlock with the top flag). It stands on fully grown hemp roots, drops hemp
 * and half the time seeds (loot table), and has no growth stages of its own.
 */
public class HempTopBlock extends BushBlock {
    private static final VoxelShape SHAPE = Block.box(4.8, 0.0, 4.8, 11.2, 16.0, 11.2);

    public HempTopBlock(Properties properties) {
        super(properties.noCollission());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** ShouldHempRequireShears: cutting hemp without shears pulls up the roots too (they drop, the plant is gone). */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !(player.getMainHandItem().getItem() instanceof ShearsItem)
                && FarmRules.flag(level, "ShouldHempRequireShears")
                && level.getBlockState(pos.below()).is(BtcfBlocks.get("hemp_roots"))) {
            level.destroyBlock(pos.below(), !player.isCreative());
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    protected boolean mayPlaceOn(BlockState below, BlockGetter level, BlockPos pos) {
        return below.is(BtcfBlocks.get("hemp_roots")) && CropRules.hempRootsFullyGrown(below.getValue(BtcfCropBlock.AGE));
    }
}
