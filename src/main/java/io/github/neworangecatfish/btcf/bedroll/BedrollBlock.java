package io.github.neworangecatfish.btcf.bedroll;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW BedrollBlock (a BedBlockBase, read): a bed two blocks long and 1/8 high, white wool, that drops the bedroll
 * item from the foot half only. Sleeping, the night skip, wake up position and "occupied" come from vanilla
 * {@link BedBlock}. It has no block entity (no colour, no bed renderer), so it is drawn from a normal model.
 * BTW blocksHealing(): a player asleep in a bedroll gets no natural health regeneration ({@link #blocksHealing}, read from
 * the patched FoodStats update).
 */
public class BedrollBlock extends BedBlock {
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

    /**
     * BTW FoodStats.update: while asleep the natural regeneration only heals in a bed that does not block healing. A sleeper in
     * a block that is not a bed gets nothing either; in 1.20.1 only beds can be slept in, so that case is the bedroll.
     */
    public static boolean blocksHealing(BlockState bed) {
        return !(bed.getBlock() instanceof BedBlock) || bed.getBlock() instanceof BedrollBlock;
    }

    public BedrollBlock(Properties props) {
        super(DyeColor.WHITE, props);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /**
     * The loot table pays out for the foot half only (BTW: head drops nothing). Breaking the head by hand breaks the
     * foot as well, with its drops, so one bedroll comes out whichever half is hit.
     */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) == BedPart.HEAD) {
            BlockPos foot = pos.relative(state.getValue(FACING).getOpposite());
            if (level.getBlockState(foot).is(this)) {
                level.destroyBlock(foot, !player.isCreative(), player);
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
