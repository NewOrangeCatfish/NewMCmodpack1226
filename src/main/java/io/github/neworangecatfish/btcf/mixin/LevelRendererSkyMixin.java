package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.client.NightmareSky;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Nightmare Mode's sun and moon: the eclipse in place of the sun, a red moon on a Blood Moon. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSkyMixin {
    @ModifyArg(method = "renderSky", index = 1, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", remap = false))
    private ResourceLocation btcf$sunAndMoon(ResourceLocation texture) {
        return NightmareSky.celestial(texture);
    }
}
