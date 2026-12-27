package io.github.neworangecatfish.oat.drawing;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;

/**
 * A shorter way to write the faces of an item model into a vertex buffer. Items lying on Create's belts, depots and
 * basins are written again every frame, and in a base full of them that is the largest part of drawing it. The bytes are
 * the same as the game's own; only the steps in between are fewer. Used for items only: terrain and blocks are untouched.
 */
public final class ItemQuads {
    /** Set by the client check to compare against the game's own writing. */
    public static boolean paused;
    /** Faces written the short way since the start. */
    public static long written;

    private ItemQuads() {}

    /** Put on the game's buffer by the mixin. */
    public interface Writer {
        /** Writes one face, or returns false without writing anything when this buffer is not in the plain item layout. */
        boolean oat$writeQuad(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, float alpha, int light,
                int overlay, boolean readColor);
    }
}
