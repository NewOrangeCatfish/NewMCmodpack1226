package io.github.neworangecatfish.btcf.pottery;

import io.github.neworangecatfish.btcf.brick.BrickSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wet clay shaped on the turntable (BTW UnfiredPotteryBlock subtypes crucible, planter, vase, urn and mould, plus the
 * block of unfired clay). BTW rule, read: the block needs a floor with a large centre hardpoint under it
 * ({@link BrickSupport}); when the floor goes it breaks and drops itself. The shape is the BTW bounding box; the model
 * is the same box (BTW draws a hollow crucible, a ribbed urn and so on: not copied, a plain box here).
 */
public class UnfiredPotteryBlock extends Block {
    private final VoxelShape shape;
    private final java.util.function.Supplier<net.minecraft.world.item.Item> pick;

    public UnfiredPotteryBlock(Properties properties, VoxelShape shape) {
        this(properties, shape, null);
    }

    /** {@code pick}: the item a middle click gives when it is not the block's own item (uncooked food). */
    public UnfiredPotteryBlock(Properties properties, VoxelShape shape, java.util.function.Supplier<net.minecraft.world.item.Item> pick) {
        super(shape == net.minecraft.world.phys.shapes.Shapes.block() ? properties : properties.noOcclusion());
        this.shape = shape;
        this.pick = pick;
    }

    @Override
    public net.minecraft.world.item.ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return pick == null ? super.getCloneItemStack(level, pos, state) : new net.minecraft.world.item.ItemStack(pick.get());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return BrickSupport.canRestOn(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }
}
