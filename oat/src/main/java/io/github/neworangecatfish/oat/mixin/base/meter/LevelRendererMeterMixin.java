package io.github.neworangecatfish.oat.mixin.base.meter;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.oat.meter.FrameParts;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stopwatches around four jobs of the world renderer. {@code require = 0}: when another mod has rewritten one of them, that
 * number stays at zero instead of stopping the game.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMeterMixin {
    @Inject(method = "setupRender", at = @At("HEAD"), require = 0)
    private void oat$visibilityBegin(Camera camera, Frustum frustum, boolean capturedFrustum, boolean spectator, CallbackInfo ci) {
        FrameParts.begin(FrameParts.VISIBILITY);
    }

    @Inject(method = "setupRender", at = @At("RETURN"), require = 0)
    private void oat$visibilityEnd(Camera camera, Frustum frustum, boolean capturedFrustum, boolean spectator, CallbackInfo ci) {
        FrameParts.end(FrameParts.VISIBILITY);
    }

    @Inject(method = "compileChunks", at = @At("HEAD"), require = 0)
    private void oat$rebuildBegin(Camera camera, CallbackInfo ci) {
        FrameParts.begin(FrameParts.REBUILD);
    }

    @Inject(method = "compileChunks", at = @At("RETURN"), require = 0)
    private void oat$rebuildEnd(Camera camera, CallbackInfo ci) {
        FrameParts.end(FrameParts.REBUILD);
    }

    @Inject(method = "renderChunkLayer", at = @At("HEAD"), require = 0)
    private void oat$terrainBegin(RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, CallbackInfo ci) {
        FrameParts.begin(FrameParts.TERRAIN);
    }

    @Inject(method = "renderChunkLayer", at = @At("RETURN"), require = 0)
    private void oat$terrainEnd(RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, CallbackInfo ci) {
        FrameParts.end(FrameParts.TERRAIN);
    }

    @Inject(method = "renderEntity", at = @At("HEAD"), require = 0)
    private void oat$entityBegin(Entity entity, double x, double y, double z, float partialTick, PoseStack pose, MultiBufferSource buffers,
            CallbackInfo ci) {
        FrameParts.begin(FrameParts.ENTITIES);
    }

    @Inject(method = "renderEntity", at = @At("RETURN"), require = 0)
    private void oat$entityEnd(Entity entity, double x, double y, double z, float partialTick, PoseStack pose, MultiBufferSource buffers,
            CallbackInfo ci) {
        FrameParts.end(FrameParts.ENTITIES);
    }
}
