package io.github.neworangecatfish.btcf.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bark box (oak, spruce, birch, jungle): holds one stack of anything. Open: an empty slot takes the whole stack in the
 * player's hand, a filled one gives the stack back. Source: BTW CE BarkBoxBlock (read).
 */
public class BarkBoxBlock extends LidBlock {
    public BarkBoxBlock(Properties props) {
        super(props.noOcclusion());
    }

    @Override
    protected int slots() {
        return 1;
    }

    @Override
    protected BlockEntityType<StorageBlockEntity> beType() {
        return StorageRegistry.BARK_BOX_BE.get();
    }

    @Override
    protected boolean wood() {
        return true;
    }

    @Override
    protected boolean hasContentsVisual(StorageBlockEntity be) {
        return !be.isEmpty();
    }

    @Override
    protected InteractionResult useOpen(BlockState state, Level level, BlockPos pos, Player player, ItemStack held,
            BlockHitResult hit, StorageBlockEntity be) {
        if (!be.isEmpty()) {
            giveOrEject(level, pos, state.getValue(FACING), player, be.take(0));
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty()) {
            be.set(0, held.copy());
            held.setCount(0);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
