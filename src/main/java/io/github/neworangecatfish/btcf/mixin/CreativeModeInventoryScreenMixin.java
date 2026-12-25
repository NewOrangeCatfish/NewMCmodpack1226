package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.guide.GuideContainer;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative screen copies every slot of the player's inventory menu into its own list and works out which hotbar slot a click
 * means from the size of that list (vanilla has 46 inventory slots plus its trash slot). The guide slot would be the 47th and
 * break that arithmetic, so it is dropped again from the copy: the creative inventory tab has no guide slot.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends EffectRenderingInventoryScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    private CreativeModeInventoryScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "selectTab", at = @At("TAIL"))
    private void btcf$noGuideSlot(CreativeModeTab tab, CallbackInfo ci) {
        this.menu.slots.removeIf(slot -> slot.container instanceof GuideContainer);
    }
}
