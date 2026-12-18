package io.github.neworangecatfish.btcf.machine.entity;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 16 slot store of the block dispenser. It dispenses one item per trigger from the next occupied slot, cycling. */
public class BlockDispenserBlockEntity extends MachineBlockEntity {
    private int nextSlot;

    public BlockDispenserBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.BLOCK_DISPENSER_BE.get(), pos, state, MachineMenuKind.BLOCK_DISPENSER);
    }

    /** Slot of the next stack to dispense, or -1 if empty. */
    public int pickSlot() {
        int size = getContainerSize();
        for (int n = 0; n < size; n++) {
            int slot = (nextSlot + n) % size;
            if (!getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    public void advancePast(int slot) {
        nextSlot = (slot + 1) % getContainerSize();
        setChanged();
    }

    public ItemStack addItem(ItemStack stack) {
        return insertRange(stack, 0, getContainerSize() - 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("NextSlot", nextSlot);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        nextSlot = tag.getInt("NextSlot");
    }
}
