package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The burn counter of a crude torch (BTW FiniteTorchTileEntity.burnTimeCountdown). It is kept as the overworld game time
 * at which the torch goes out, so that the same number can travel on the torch item ("outTime", as in BTW) and a torch
 * in a pocket keeps burning down.
 */
public class FiniteTorchBlockEntity extends BlockEntity {
    public static final long UNSET = -1L;

    /** Overworld game time at which the torch is out, or {@link #UNSET} until its first tick. */
    public long expiry = UNSET;

    public FiniteTorchBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.FINITE_TORCH_BE.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("ExpiryTime", expiry);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        expiry = tag.contains("ExpiryTime") ? tag.getLong("ExpiryTime") : UNSET;
    }
}
