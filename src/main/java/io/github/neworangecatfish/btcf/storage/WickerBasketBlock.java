package io.github.neworangecatfish.btcf.storage;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Wicker basket: four stacks in an open-top basket. Rules (BTW CE WickerBasketBlock, read): a closed lid opens on a right
 * click. Open: a click on a side puts the held stack in the first free slot (or takes the last stack with an empty hand);
 * a click on the top puts the held stack into the quarter that was hit, or takes that quarter's stack. A full basket,
 * or an empty hand, takes instead of storing. The lid shape shows "full" only when all four slots are used.
 */
public class WickerBasketBlock extends LidBlock {
    public WickerBasketBlock(Properties props) {
        super(props.noOcclusion());
    }

    @Override
    protected void dropParts(Level level, BlockPos pos) {
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("hemp_fibers"), 1);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("wicker_pane"), 2);
    }

    @Override
    protected int slots() {
        return 4;
    }

    @Override
    protected BlockEntityType<StorageBlockEntity> beType() {
        return StorageRegistry.WICKER_BASKET_BE.get();
    }

    @Override
    protected boolean wood() {
        return false;
    }

    @Override
    protected boolean hasContentsVisual(StorageBlockEntity be) {
        return be.isFull();
    }

    @Override
    protected InteractionResult useOpen(BlockState state, Level level, BlockPos pos, Player player, ItemStack held,
            BlockHitResult hit, StorageBlockEntity be) {
        Direction side = hit.getDirection();
        int q = quadrant(pos, hit.getLocation());
        ItemStack inQuarter = be.get(q);
        if (held.isEmpty() || be.isFull() || (!inQuarter.isEmpty() && side == Direction.UP)) {
            if (!be.isEmpty() && (!inQuarter.isEmpty() || side != Direction.UP)) {
                ItemStack out = side != Direction.UP ? be.takeLast() : be.take(q);
                giveOrEject(level, pos, state.getValue(FACING), player, out);
                sound(level, pos, net.minecraft.sounds.SoundEvents.GRAVEL_STEP, 0.5F, 1.1F);
            }
        } else if (side != Direction.UP) {
            be.insert(held);
            held.setCount(0);
        } else {
            be.set(q, held.copy());
            held.setCount(0);
        }
        return InteractionResult.CONSUME;
    }
}
