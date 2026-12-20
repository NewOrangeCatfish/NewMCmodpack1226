package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.guide.GuideContainer;
import io.github.neworangecatfish.btcf.guide.GuideSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Appends the guide slot (index 46, after the offhand) to the player's own inventory menu, on the server and the client. Its
 * stack lives in the player data, not in the inventory. See {@code guide/GuideContainer}.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends RecipeBookMenu<net.minecraft.world.inventory.CraftingContainer> {
    private InventoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void btcf$addGuideSlot(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        this.addSlot(new GuideSlot(new GuideContainer(owner)));
    }
}
