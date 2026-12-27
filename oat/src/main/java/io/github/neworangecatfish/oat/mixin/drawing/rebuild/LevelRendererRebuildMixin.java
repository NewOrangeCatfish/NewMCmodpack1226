package io.github.neworangecatfish.oat.mixin.drawing.rebuild;

import io.github.neworangecatfish.oat.drawing.ChunkRebuilds;
import io.github.neworangecatfish.oat.drawing.UploadQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Limits the rebuild work of one frame. A section that is held back stays marked as changed, so a later frame takes it up.
 * Never held back: sections the player changed, and those around the camera.
 */
@Mixin(LevelRenderer.class)
public class LevelRendererRebuildMixin {
    /** Squared distance from the camera block to a section's middle: the same reach Minecraft calls "nearby". */
    @Unique
    private static final double OAT_NEAR = 768.0;

    @Unique
    private BlockPos oat$camera = BlockPos.ZERO;

    @Unique
    private boolean oat$held;

    @Inject(method = "compileChunks", at = @At("HEAD"))
    private void oat$frame(Camera camera, CallbackInfo ci) {
        oat$camera = camera.getBlockPosition();
    }

    @Redirect(method = "compileChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;rebuildChunkSync(Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;Lnet/minecraft/client/renderer/chunk/RenderRegionCache;)V"))
    private void oat$atOnce(ChunkRenderDispatcher dispatcher, ChunkRenderDispatcher.RenderChunk section, RenderRegionCache cache) {
        ChunkRebuilds.builtNow();
        dispatcher.rebuildChunkSync(section, cache);
    }

    @Redirect(method = "compileChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;uploadAllPendingUploads()V"))
    private void oat$upload(ChunkRenderDispatcher dispatcher) {
        ChunkRebuilds.upload((UploadQueue) dispatcher);
    }

    @Redirect(method = "compileChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;rebuildChunkAsync(Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;Lnet/minecraft/client/renderer/chunk/RenderRegionCache;)V"))
    private void oat$later(ChunkRenderDispatcher.RenderChunk section, ChunkRenderDispatcher dispatcher, RenderRegionCache cache) {
        oat$held = !section.isDirtyFromPlayer() && section.getOrigin().offset(8, 8, 8).distSqr(oat$camera) >= OAT_NEAR
                && !ChunkRebuilds.mayCopy();
        if (!oat$held) {
            section.rebuildChunkAsync(dispatcher, cache);
        }
    }

    /** The second of the two calls: the one right after rebuildChunkAsync. */
    @Redirect(method = "compileChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;setNotDirty()V", ordinal = 1))
    private void oat$keepMarked(ChunkRenderDispatcher.RenderChunk section) {
        if (!oat$held) {
            section.setNotDirty();
        }
    }
}
