package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.HungerBarHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws BTW's hunger bar instead of the vanilla one. Only the drawing is replaced: Forge still decides when the food bar shows and still
 * fires its overlay events around it, so other mods' additions keep working. Client only.
 */
@Mixin(value = ForgeGui.class, remap = false)
public abstract class ForgeGuiFoodMixin {
    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void btcf$hungerBar(int width, int height, GuiGraphics graphics, CallbackInfo ci) {
        HungerBarHud.render((ForgeGui) (Object) this, width, height, graphics);
        ci.cancel();
    }
}
