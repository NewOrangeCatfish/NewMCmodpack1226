package io.github.neworangecatfish.btcf.storage;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Wicker basket and bark box: a lid that a right click opens and a sneaking empty hand closes, and a StorageBlockEntity. */
public abstract class LidBlock extends BasketBlock {
    protected LidBlock(Properties props) {
        super(props);
    }

    protected abstract int slots();

    protected abstract BlockEntityType<StorageBlockEntity> beType();

    /** True for the wood bark box, false for the wicker basket (picks the sound). */
    protected abstract boolean wood();

    /** The right click on an open lid: store or take items. */
    protected abstract InteractionResult useOpen(BlockState state, Level level, BlockPos pos, Player player, ItemStack held,
            BlockHitResult hit, StorageBlockEntity be);

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageBlockEntity(beType(), pos, state, slots());
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != beType()) return null;
        return (lvl, pos, st, be) -> StorageBlockEntity.serverTick(lvl, pos, st, (StorageBlockEntity) be);
    }

    protected void openSound(Level level, BlockPos pos, boolean open) {
        if (wood()) sound(level, pos, SoundEvents.WOOD_STEP, open ? 0.25F : 0.15F, open ? 0.5F : 1.1F);
        else sound(level, pos, SoundEvents.GRAVEL_STEP, open ? 0.25F : 0.15F, open ? 0.5F : 1.1F);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof StorageBlockEntity be)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!state.getValue(OPEN)) {
            level.setBlock(pos, state.setValue(OPEN, true), 3);
            openSound(level, pos, true);
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown() && held.isEmpty()) {
            level.setBlock(pos, state.setValue(OPEN, false), 3);
            openSound(level, pos, false);
            return InteractionResult.CONSUME;
        }
        InteractionResult r = useOpen(state, level, pos, player, held, hit, be);
        BlockState now = level.getBlockState(pos);
        boolean has = hasContentsVisual(be);
        if (now.is(this) && now.getValue(HAS_CONTENTS) != has) level.setBlock(pos, now.setValue(HAS_CONTENTS, has), 3);
        level.updateNeighbourForOutputSignal(pos, this);
        return r;
    }

    protected abstract boolean hasContentsVisual(StorageBlockEntity be);

    /** Which quarter of the block the click hit, 0 to 3 (x half = 1, z half = 2; BTW uses world axes). */
    protected static int quadrant(BlockPos pos, Vec3 hit) {
        int q = 0;
        if (hit.x - pos.getX() > 0.5) q |= 1;
        if (hit.z - pos.getZ() > 0.5) q |= 2;
        return q;
    }
}
