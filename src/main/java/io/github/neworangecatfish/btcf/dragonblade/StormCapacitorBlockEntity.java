package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.core.dragonblade.DragonBladeRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** The stored Spark Charges of a Storm Capacitor. Items can only be taken out, never put in. */
public class StormCapacitorBlockEntity extends BlockEntity {
    private int stored;

    private final IItemHandler output = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return charges(stored);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int n = Math.min(amount, stored);
            if (n <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                set(stored - n);
            }
            return charges(n);
        }

        @Override
        public int getSlotLimit(int slot) {
            return DragonBladeRules.CAPACITOR_MAX;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };
    private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> output);

    public StormCapacitorBlockEntity(BlockPos pos, BlockState state) {
        super(DragonBladeRegistry.CAPACITOR_BE.get(), pos, state);
    }

    private static ItemStack charges(int n) {
        return n <= 0 ? ItemStack.EMPTY : new ItemStack(DragonBladeRegistry.SPARK_CHARGE.get(), n);
    }

    public int stored() {
        return stored;
    }

    public void strike() {
        set(DragonBladeRules.afterStrike(stored));
    }

    public ItemStack takeAll() {
        ItemStack out = charges(stored);
        if (stored > 0) {
            set(0);
        }
        return out;
    }

    public int signal() {
        return stored == 0 ? 0 : 1 + stored * 14 / DragonBladeRules.CAPACITOR_MAX;
    }

    private void set(int n) {
        stored = n;
        setChanged();
        if (level != null) {
            BlockState state = level.getBlockState(worldPosition);
            boolean charged = n > 0;
            if (state.getBlock() instanceof StormCapacitorBlock && state.getValue(StormCapacitorBlock.CHARGED) != charged) {
                level.setBlock(worldPosition, state.setValue(StormCapacitorBlock.CHARGED, charged), Block.UPDATE_ALL);
            }
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Charges", stored);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        stored = Math.max(0, Math.min(DragonBladeRules.CAPACITOR_MAX, tag.getInt("Charges")));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        handler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        handler = LazyOptional.of(() -> output);
    }
}
