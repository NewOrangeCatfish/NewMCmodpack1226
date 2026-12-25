package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Client config {@code full-bright} (Nightmare QoL Full Bright): the light map reads gamma 16 instead of the slider. */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object btcf$fullBright(OptionInstance<?> option) {
        if (BtcfConfig.fullBright() && option == Minecraft.getInstance().options.gamma()) {
            return 16.0D;
        }
        return option.get();
    }
}
