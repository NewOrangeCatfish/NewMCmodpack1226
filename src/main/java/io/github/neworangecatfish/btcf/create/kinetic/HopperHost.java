package io.github.neworangecatfish.btcf.create.kinetic;

import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.MenuProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/**
 * The BTW hopper on Create power. It is also a {@link Container} and a {@link MenuProvider} that forward to the hosted
 * hopper, so vanilla hoppers, other BTW hoppers and the menu code see the same inventory as without Create.
 */
public class HopperHost extends KineticHostBlockEntity<MechanicalHopperBlockEntity> implements Container, MenuProvider {
    public HopperHost(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected MechanicalHopperBlockEntity createInner(BlockPos pos, BlockState state) {
        return new MechanicalHopperBlockEntity(pos, state);
    }

    @Override
    protected void tickInner(Level level, BlockPos pos, BlockState state) {
        MechanicalHopperBlockEntity.serverTick(level, pos, state, inner);
    }

    @Override
    public int getContainerSize() {
        return inner.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return inner.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return inner.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return inner.removeItem(slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return inner.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        inner.setItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return inner.stillValid(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return inner.canPlaceItem(slot, stack);
    }

    @Override
    public void clearContent() {
        inner.clearContent();
    }

    @Override
    public Component getDisplayName() {
        return inner.getDisplayName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return inner.createMenu(id, inventory, player);
    }
}
