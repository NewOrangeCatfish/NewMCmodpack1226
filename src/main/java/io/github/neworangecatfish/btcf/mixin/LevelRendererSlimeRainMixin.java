package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.SlimeRainClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nightmare Mode's green Slime Rain and red Blood Moon rain: the rain picture is swapped, snow is left alone. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSlimeRainMixin {
    @ModifyArg(method = "renderSnowAndRain", index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", remap = false))
    private ResourceLocation btcf$slimeRain(ResourceLocation texture) {
        return SlimeRainClient.rainTexture(texture);
    }
}
