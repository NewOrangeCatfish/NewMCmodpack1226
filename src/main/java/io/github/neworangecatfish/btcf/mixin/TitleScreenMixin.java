package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.ClassicTitle;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Classic title screen (client config {@code classic-title-screen}): the old tiled dirt background replaces the rotating
 * panorama. The logo, splash text and buttons stay vanilla. See {@link ClassicTitle}.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void btcf$dirtBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (BtcfConfig.classicTitleScreen()) {
            ClassicTitle.drawBackground(graphics);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PanoramaRenderer;render(FF)V"))
    private void btcf$noPanorama(PanoramaRenderer panorama, float deltaT, float alpha) {
        if (!BtcfConfig.classicTitleScreen()) {
            panorama.render(deltaT, alpha);
        }
    }
}
