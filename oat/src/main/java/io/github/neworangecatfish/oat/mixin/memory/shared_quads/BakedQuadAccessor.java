package io.github.neworangecatfish.oat.mixin.memory.shared_quads;

import net.minecraft.client.renderer.block.model.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BakedQuad.class)
public interface BakedQuadAccessor {
    @Accessor("vertices")
    int[] oat$vertices();

    @Mutable
    @Accessor("vertices")
    void oat$setVertices(int[] vertices);
}
