package io.github.neworangecatfish.oat.create;

import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;

/**
 * Storage whose slots can be looked at without a copy: taking from a slot, as a trial, gives a copy of exactly what is
 * lying in it. True for Create's vaults and vanilla chests and barrels. Anything else is left alone, because another mod's
 * storage may hand out something other than what it shows.
 */
public final class PeekableStorage {
    /** Only the item vault makes these (Create 6.0.8). */
    private static final String VAULT = "com.simibubi.create.foundation.blockEntity.behaviour.inventory.VersionedInventoryWrapper";

    private PeekableStorage() {}

    public static boolean is(IItemHandler handler) {
        Class<?> type = handler.getClass();
        if (type == InvWrapper.class) {
            Container held = ((InvWrapper) handler).getInv();
            Class<?> kind = held.getClass();
            return kind == ChestBlockEntity.class || kind == TrappedChestBlockEntity.class || kind == BarrelBlockEntity.class
                    || kind == CompoundContainer.class;
        }
        return type.getName().equals(VAULT);
    }
}
