package io.github.neworangecatfish.oat.hiding.check;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import io.github.neworangecatfish.oat.drawing.ItemQuads;
import io.github.neworangecatfish.oat.drawing.QuadOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

/** Writes the same faces with the fixes on and off and compares what comes out, byte for byte; then times both. */
final class QuadBytes {
    private static final int CORNER = 36;

    private QuadBytes() {}

    static void steps(HidingCheck.Script script) {
        script.then(() -> items(script));
        script.then(() -> madeUp(script));
        script.then(() -> order(script));
    }

    private interface Drawing {
        void into(BufferBuilder buffer);
    }

    private static byte[] written(BufferBuilder buffer, boolean off, Drawing drawing, VertexSorting sorting) {
        ItemQuads.paused = off;
        QuadOrder.paused = off;
        try {
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
            drawing.into(buffer);
            if (sorting != null) {
                buffer.setQuadSorting(sorting);
            }
            BufferBuilder.RenderedBuffer done = buffer.end();
            int corners = done.drawState().vertexCount();
            ByteBuffer vertices = done.vertexBuffer();
            byte[] out = new byte[vertices.remaining()];
            vertices.get(out);
            // the last byte of each corner is never written by anyone
            for (int i = 0; i < corners; i++) {
                out[i * CORNER + CORNER - 1] = 0;
            }
            if (sorting != null) {
                ByteBuffer order = done.indexBuffer();
                byte[] both = java.util.Arrays.copyOf(out, out.length + order.remaining());
                order.get(both, out.length, order.remaining());
                out = both;
            }
            done.release();
            return out;
        } finally {
            ItemQuads.paused = false;
            QuadOrder.paused = false;
        }
    }

    /** A turned, stretched and moved place, as an item on a slope might have. */
    private static PoseStack pose(Random random) {
        PoseStack pose = new PoseStack();
        pose.translate(random.nextDouble() * 20 - 10, random.nextDouble() * 8 - 4, random.nextDouble() * 20 - 10);
        pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat() * 360));
        pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat() * 90));
        float size = 0.25F + random.nextFloat();
        pose.scale(size, random.nextBoolean() ? size : size * 0.5F, size);
        return pose;
    }

    private static void items(HidingCheck.Script script) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer renderer = mc.getItemRenderer();
        BufferBuilder buffer = new BufferBuilder(1 << 19);
        List<ItemStack> stacks = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (item != Items.AIR) {
                stacks.add(new ItemStack(item));
            }
        }
        Random random = new Random(1226);
        int compared = 0;
        int differ = 0;
        int skipped = 0;
        long faces = ItemQuads.written;
        List<Drawing> timed = new ArrayList<>();
        for (ItemStack stack : stacks) {
            BakedModel model = renderer.getModel(stack, mc.level, null, 0);
            if (model.isCustomRenderer()) {
                skipped++;
                continue;
            }
            PoseStack pose = pose(random);
            int light = random.nextInt(16) << 4 | random.nextInt(16) << 20;
            int overlay = random.nextInt(16) | random.nextInt(16) << 16;
            Drawing drawing = to -> {
                for (BakedModel pass : model.getRenderPasses(stack, true)) {
                    renderer.renderModelLists(pass, stack, light, overlay, pose, to);
                }
            };
            byte[] with = written(buffer, false, drawing, null);
            byte[] without = written(buffer, true, drawing, null);
            compared++;
            if (!java.util.Arrays.equals(with, without)) {
                if (differ++ < 5) {
                    script.note("DIFFERENT item " + ForgeRegistries.ITEMS.getKey(stack.getItem()));
                }
            }
            if (compared % 7 == 0 && timed.size() < 200) {
                timed.add(drawing);
            }
        }
        script.note("ITEMS compared " + compared + ", different " + differ + ", custom drawn and left alone " + skipped
                + ", faces written the short way " + (ItemQuads.written - faces));
        for (int round = 0; round < 12; round++) {
            for (boolean off : new boolean[] {round % 2 == 0, round % 2 != 0}) {
                ItemQuads.paused = off;
                long spent = 0;
                for (int i = 0; i < 200; i++) {
                    buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
                    long from = System.nanoTime();
                    for (Drawing d : timed) {
                        d.into(buffer);
                    }
                    spent += System.nanoTime() - from;
                    buffer.end().release();
                }
                ItemQuads.paused = false;
                script.note("TIME writing " + timed.size() + " items, fix " + (off ? "off" : "on") + ": " + spent / 200 / 1000 + " microseconds");
            }
        }
    }

    /** Faces the pack's models may not have: own colours and see-through, own light, own directions. */
    private static void madeUp(HidingCheck.Script script) {
        Minecraft mc = Minecraft.getInstance();
        BakedQuad any = mc.getItemRenderer().getModel(new ItemStack(Items.STONE), mc.level, null, 0)
                .getQuads(null, Direction.UP, net.minecraft.util.RandomSource.create(1)).get(0);
        Random random = new Random(26);
        BufferBuilder buffer = new BufferBuilder(1 << 16);
        int differ = 0;
        int cases = 4000;
        for (int c = 0; c < cases; c++) {
            int[] data = new int[32];
            for (int corner = 0; corner < 4; corner++) {
                int from = corner * 8;
                for (int i = 0; i < 3; i++) {
                    data[from + i] = Float.floatToRawIntBits(random.nextFloat() * 3 - 1);
                }
                data[from + 3] = random.nextInt();
                data[from + 4] = Float.floatToRawIntBits(random.nextFloat());
                data[from + 5] = Float.floatToRawIntBits(random.nextFloat());
                data[from + 6] = random.nextBoolean() ? 0 : random.nextInt();
                data[from + 7] = random.nextBoolean() ? 0 : random.nextInt();
            }
            BakedQuad quad = new BakedQuad(data, 0, Direction.values()[random.nextInt(6)], any.getSprite(), true);
            PoseStack pose = pose(random);
            float red = random.nextFloat();
            float green = random.nextFloat();
            float blue = random.nextFloat();
            float alpha = random.nextBoolean() ? 1 : random.nextFloat();
            int light = random.nextInt();
            int overlay = random.nextInt();
            boolean readColor = random.nextBoolean();
            Drawing drawing = to -> {
                if (ItemQuads.paused || !((ItemQuads.Writer) to).oat$writeQuad(pose.last(), quad, red, green, blue, alpha, light,
                        overlay, readColor)) {
                    to.putBulkData(pose.last(), quad, red, green, blue, alpha, light, overlay, readColor);
                }
            };
            if (!java.util.Arrays.equals(written(buffer, false, drawing, null), written(buffer, true, drawing, null))) {
                differ++;
            }
        }
        script.note("MADEUP compared " + cases + ", different " + differ);
    }

    /** The order of see-through faces, through the game's own buffer, with many equally far ones. */
    private static void order(HidingCheck.Script script) {
        Random random = new Random(1218);
        BufferBuilder buffer = new BufferBuilder(1 << 19);
        int differ = 0;
        int cases = 300;
        long before = QuadOrder.used;
        for (int c = 0; c < cases; c++) {
            int faces = c < 100 ? 1 + random.nextInt(100) : 100 + random.nextInt(4000);
            float[] at = new float[faces * 3];
            for (int i = 0; i < at.length; i++) {
                // half of the time whole numbers, so that many faces are equally far
                at[i] = c % 2 == 0 ? random.nextInt(5) - 2 : random.nextFloat() * 64 - 32;
            }
            Drawing drawing = to -> {
                for (int f = 0; f < faces; f++) {
                    for (int corner = 0; corner < 4; corner++) {
                        to.vertex(at[f * 3], at[f * 3 + 1], at[f * 3 + 2], 1, 1, 1, 1, 0, 0, 0, 0, 0, 1, 0);
                    }
                }
            };
            byte[] with = written(buffer, false, drawing, VertexSorting.DISTANCE_TO_ORIGIN);
            byte[] without = written(buffer, true, drawing, VertexSorting.DISTANCE_TO_ORIGIN);
            if (!java.util.Arrays.equals(with, without)) {
                differ++;
            }
        }
        script.note("ORDER compared " + cases + ", different " + differ + ", sorted the short way " + (QuadOrder.used - before));
        for (int faces : new int[] {500, 5000}) {
            Vector3f[] centres = new Vector3f[faces];
            for (int i = 0; i < faces; i++) {
                centres[i] = new Vector3f(random.nextFloat() * 64, random.nextFloat() * 8, random.nextFloat() * 64);
            }
            for (int round = 0; round < 3; round++) {
                long from = System.nanoTime();
                for (int i = 0; i < 100; i++) {
                    VertexSorting.DISTANCE_TO_ORIGIN.sort(centres);
                }
                long middle = System.nanoTime();
                for (int i = 0; i < 100; i++) {
                    QuadOrder.farthestFirst(centres);
                }
                long to = System.nanoTime();
                script.note("TIME sorting " + faces + " faces: game " + (middle - from) / 100_000 + ", ours " + (to - middle) / 100_000
                        + " microseconds");
            }
        }
    }
}
