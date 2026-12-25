package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

/** Holds the rope a pulley stores in 4 slots (BTW has 4 slots, rope only) and the id of its moving platform. */
public class PulleyBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    public static final int MAX_ROPE = SLOTS * 64;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return isRope(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            // BTW's pulley looks every second; ours moves on events, so new or removed rope has to wake it
            if (level != null && !level.isClientSide) level.scheduleTick(worldPosition, level.getBlockState(worldPosition).getBlock(), 2);
        }
    };
    private final LazyOptional<IItemHandler> handlerOpt = LazyOptional.of(() -> items);
    private int movingEntityId = -1;

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(PowerRegistry.PULLEY_ENTITY_TYPE.get(), pos, state);
    }

    public static boolean isRope(ItemStack stack) {
        return !stack.isEmpty() && stack.is(PowerRegistry.ROPE_ITEM.get());
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public int getRope() {
        int n = 0;
        for (int i = 0; i < SLOTS; i++) n += items.getStackInSlot(i).getCount();
        return n;
    }

    /** Adds up to {@code n} rope, returns how many were taken. */
    public int addRope(int n) {
        int left = n;
        for (int i = 0; i < SLOTS && left > 0; i++) {
            ItemStack rest = items.insertItem(i, new ItemStack(PowerRegistry.ROPE_ITEM.get(), Math.min(left, 64)), false);
            left -= Math.min(left, 64) - rest.getCount();
        }
        return n - left;
    }

    /** Takes {@code n} rope if the pulley has that many. */
    public boolean takeRope(int n) {
        if (getRope() < n) return false;
        int left = n;
        for (int i = SLOTS - 1; i >= 0 && left > 0; i--) {
            left -= items.extractItem(i, left, false).getCount();
        }
        return true;
    }

    public int takeAllRope() {
        int r = getRope();
        for (int i = 0; i < SLOTS; i++) items.setStackInSlot(i, ItemStack.EMPTY);
        return r;
    }

    /** Entity id of the platform this pulley moves right now, or -1. Not saved: a reload finds the entity by its pulley position. */
    public int getMovingEntityId() {
        return movingEntityId;
    }

    public void setMovingEntityId(int id) {
        movingEntityId = id;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return handlerOpt.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        handlerOpt.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
    }
}
