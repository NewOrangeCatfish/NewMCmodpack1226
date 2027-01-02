package io.github.neworangecatfish.btcf.storage;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Bark box (oak, spruce, birch, jungle): holds one stack of anything. Breaks into bark if walked on. Open: an empty slot takes the whole stack in the
 * player's hand, a filled one gives the stack back. Source: BTW CE BarkBoxBlock (read).
 */
public class BarkBoxBlock extends LidBlock {
    public BarkBoxBlock(Properties props) {
        super(props.noOcclusion());
    }

    @Override
    protected void dropParts(Level level, BlockPos pos) {
        String wood = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(this).getPath().replace("_box", "");
        PowerBreaks.drop(level, pos, PowerBreaks.modItem(wood), 2);
    }

    /** BTW: a bark box gives way under anyone who walks on it without sneaking. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity && !entity.isSteppingCarefully()) {
            breakToParts(level, pos);
        }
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
