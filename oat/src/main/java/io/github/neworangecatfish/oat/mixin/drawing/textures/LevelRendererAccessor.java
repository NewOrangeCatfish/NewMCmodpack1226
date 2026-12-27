package io.github.neworangecatfish.oat.mixin.drawing.textures;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    /** The chunk sections Minecraft is about to draw: inside the view and not hidden behind others. */
    @Accessor("renderChunksInFrustum")
    ObjectArrayList<?> oat$sectionsInView();
}
