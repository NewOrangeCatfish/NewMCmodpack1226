package io.github.neworangecatfish.oat.mixin.drawing.textures;

import net.minecraft.client.renderer.chunk.VisibilitySet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask$CompileResults")
public interface CompileResultsAccessor {
    @Accessor("visibilitySet")
    VisibilitySet oat$visibility();
}
