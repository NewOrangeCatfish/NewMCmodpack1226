package io.github.neworangecatfish.oat.mixin.drawing.itemquads;

import java.nio.ByteBuffer;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultedVertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.neworangecatfish.oat.drawing.ItemQuads;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Vec3i;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * One face of an item written straight into the buffer: the same sums as the game's and Forge's putBulkData, without the
 * copy of each corner and without a method call for every number.
 */
@Mixin(BufferBuilder.class)
public abstract class BufferBuilderMixin extends DefaultedVertexConsumer implements ItemQuads.Writer {
    /** Bytes of one corner in the item layout: place, colour, texture, overlay, light, direction and a spare byte. */
    @Unique
    private static final int OAT$CORNER = 36;

    @Shadow
    private ByteBuffer buffer;
    @Shadow
    private int nextElementByte;
    @Shadow
    private int vertices;
    @Shadow
    private boolean fastFormat;
    @Shadow
    private boolean fullFormat;
    @Shadow
    private boolean building;
    @Shadow
    private VertexFormat.Mode mode;

    @Shadow
    private void ensureCapacity(int bytes) {
        throw new AssertionError();
    }

    @Unique
    private final Vector4f oat$place = new Vector4f();
    @Unique
    private final Vector3f oat$direction = new Vector3f();

    @Override
    public boolean oat$writeQuad(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, float alpha, int light,
            int overlay, boolean readColor) {
        if (!building || !fastFormat || !fullFormat || defaultColorSet || mode != VertexFormat.Mode.QUADS) {
            return false;
        }
        int[] data = quad.getVertices();
        int corners = data.length / 8;
        // room for these corners and, as the game keeps it, for one more
        ensureCapacity((corners + 1) * OAT$CORNER);
        Vec3i face = quad.getDirection().getNormal();
        Matrix4f place = pose.pose();
        Matrix3f turn = pose.normal();
        Vector3f direction = turn.transform(oat$direction.set(face.getX(), face.getY(), face.getZ()));
        long to = MemoryUtil.memAddress(buffer, nextElementByte);
        for (int corner = 0; corner < corners; corner++, to += OAT$CORNER) {
            int from = corner * 8;
            Vector4f p = place.transform(oat$place.set(Float.intBitsToFloat(data[from]), Float.intBitsToFloat(data[from + 1]),
                    Float.intBitsToFloat(data[from + 2]), 1.0F));
            MemoryUtil.memPutFloat(to, p.x());
            MemoryUtil.memPutFloat(to + 4, p.y());
            MemoryUtil.memPutFloat(to + 8, p.z());
            float r = red;
            float g = green;
            float b = blue;
            float a = alpha;
            if (readColor) {
                int colour = data[from + 3];
                r = (colour & 255) / 255.0F * red;
                g = (colour >>> 8 & 255) / 255.0F * green;
                b = (colour >>> 16 & 255) / 255.0F * blue;
                a = alpha * (colour >>> 24) / 255.0F;
            }
            MemoryUtil.memPutByte(to + 12, (byte) (int) (r * 255.0F));
            MemoryUtil.memPutByte(to + 13, (byte) (int) (g * 255.0F));
            MemoryUtil.memPutByte(to + 14, (byte) (int) (b * 255.0F));
            MemoryUtil.memPutByte(to + 15, (byte) (int) (a * 255.0F));
            MemoryUtil.memPutFloat(to + 16, Float.intBitsToFloat(data[from + 4]));
            MemoryUtil.memPutFloat(to + 20, Float.intBitsToFloat(data[from + 5]));
            MemoryUtil.memPutShort(to + 24, (short) (overlay & 0xFFFF));
            MemoryUtil.memPutShort(to + 26, (short) (overlay >> 16 & 0xFFFF));
            // Forge: a corner that glows by itself keeps at least its own light
            int baked = data[from + 6];
            MemoryUtil.memPutShort(to + 28, (short) Math.max(light & 0xFFFF, baked & 0xFFFF));
            MemoryUtil.memPutShort(to + 30, (short) Math.max(light >> 16 & 0xFFFF, baked >>> 16));
            // Forge: a corner with its own direction replaces the face's, and the ones after it keep that
            int own = data[from + 7];
            if ((own & 0xFFFFFF) != 0) {
                direction.set((byte) own / 127.0F, (byte) (own >> 8) / 127.0F, (byte) (own >> 16) / 127.0F);
                direction.mul(turn);
            }
            MemoryUtil.memPutByte(to + 32, oat$signed(direction.x()));
            MemoryUtil.memPutByte(to + 33, oat$signed(direction.y()));
            MemoryUtil.memPutByte(to + 34, oat$signed(direction.z()));
        }
        nextElementByte += corners * OAT$CORNER;
        vertices += corners;
        ItemQuads.written++;
        return true;
    }

    @Unique
    private static byte oat$signed(float value) {
        return (byte) ((int) (Math.max(-1.0F, Math.min(1.0F, value)) * 127.0F) & 255);
    }
}
