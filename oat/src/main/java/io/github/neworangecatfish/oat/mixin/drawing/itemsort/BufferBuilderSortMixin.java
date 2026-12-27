package io.github.neworangecatfish.oat.mixin.drawing.itemsort;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import io.github.neworangecatfish.oat.drawing.QuadOrder;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Only the game's "farthest from the eye first" order, which is the one the flat items in the world are sorted by. */
@Mixin(BufferBuilder.class)
public class BufferBuilderSortMixin {
    @Redirect(method = "putSortedQuadIndices", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexSorting;sort([Lorg/joml/Vector3f;)[I"), require = 0)
    private int[] oat$order(VertexSorting sorting, Vector3f[] centres) {
        if (!QuadOrder.paused && sorting == VertexSorting.DISTANCE_TO_ORIGIN && centres.length >= QuadOrder.SMALLEST) {
            return QuadOrder.farthestFirst(centres);
        }
        return sorting.sort(centres);
    }
}
