package io.github.neworangecatfish.oat.mixin.drawing.options;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.oat.drawing.DrawingConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ParticleOptions;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The off switches for rain and snow, sky and clouds. Fog is set up before and after the sky either way. */
@Mixin(LevelRenderer.class)
public class LevelRendererOptionsMixin {
    @Inject(method = "renderSnowAndRain", at = @At("HEAD"), cancellable = true)
    private void oat$noRain(LightTexture light, float partialTick, double x, double y, double z, CallbackInfo ci) {
        if (!DrawingConfig.weather()) {
            ci.cancel();
        }
    }

    /** Splashes on the ground; the sound of the rain stays. Another mod may own this call: then the splashes stay. */
    @Redirect(method = "tickRain", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void oat$noSplash(ClientLevel level, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        if (DrawingConfig.weather()) {
            level.addParticle(particle, x, y, z, dx, dy, dz);
        }
    }

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void oat$noSky(PoseStack pose, Matrix4f projection, float partialTick, Camera camera, boolean foggy, Runnable fogSetup, CallbackInfo ci) {
        if (!DrawingConfig.sky()) {
            fogSetup.run();
            ci.cancel();
        }
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void oat$noClouds(PoseStack pose, Matrix4f projection, float partialTick, double x, double y, double z, CallbackInfo ci) {
        if (!DrawingConfig.clouds()) {
            ci.cancel();
        }
    }
}
