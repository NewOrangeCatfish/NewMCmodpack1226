package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.guide.GuideSlot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The guide slot sits left of the inventory panel, so vanilla counts a click on it as "outside the window" and sends slot -999
 * (drop the carried item). Over the guide tab a click is never outside.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenGuideMixin {
    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void btcf$guideTabIsInside(double mouseX, double mouseY, int guiLeft, int guiTop, int button, CallbackInfoReturnable<Boolean> cir) {
        if (GuideSlot.overTab(mouseX - guiLeft, mouseY - guiTop)) {
            cir.setReturnValue(false);
        }
    }
}
