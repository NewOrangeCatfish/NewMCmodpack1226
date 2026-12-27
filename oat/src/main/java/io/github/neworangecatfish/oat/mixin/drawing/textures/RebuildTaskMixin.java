package io.github.neworangecatfish.oat.mixin.drawing.textures;

import io.github.neworangecatfish.oat.drawing.SectionSprites;
import io.github.neworangecatfish.oat.drawing.SpriteUse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Notes which animated textures went into a chunk section's mesh while it is built (on a builder thread). */
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public class RebuildTaskMixin {
    @Inject(method = "compile", at = @At("HEAD"))
    private void oat$begin(CallbackInfoReturnable<Object> cir) {
        SpriteUse.beginSection();
    }

    @Inject(method = "compile", at = @At("RETURN"))
    private void oat$end(CallbackInfoReturnable<Object> cir) {
        SpriteUse[] sprites = SpriteUse.endSection();
        ((SectionSprites) (Object) ((CompileResultsAccessor) cir.getReturnValue()).oat$visibility()).oat$sprites(sprites);
    }
}
