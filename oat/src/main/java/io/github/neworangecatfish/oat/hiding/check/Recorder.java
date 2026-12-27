package io.github.neworangecatfish.oat.hiding.check;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;

/** A place to draw into that keeps only how far the drawing reaches. */
final class Recorder implements MultiBufferSource, VertexConsumer {
    private double minX = Double.POSITIVE_INFINITY;
    private double minY = Double.POSITIVE_INFINITY;
    private double minZ = Double.POSITIVE_INFINITY;
    private double maxX = Double.NEGATIVE_INFINITY;
    private double maxY = Double.NEGATIVE_INFINITY;
    private double maxZ = Double.NEGATIVE_INFINITY;
    private double side;
    int points;

    /** Farthest sideways from the middle, whichever way the thing faces. */
    double side() {
        return side;
    }

    double below() {
        return -minY;
    }

    double above() {
        return maxY;
    }

    /** How far the drawing sticks out of the box; 0 or less means it is inside. */
    double outside(AABB box) {
        double worst = Math.max(box.minX - minX, maxX - box.maxX);
        worst = Math.max(worst, Math.max(box.minY - minY, maxY - box.maxY));
        return Math.max(worst, Math.max(box.minZ - minZ, maxZ - box.maxZ));
    }

    String reach() {
        return String.format(java.util.Locale.ROOT, "x %.2f..%.2f y %.2f..%.2f z %.2f..%.2f", minX, maxX, minY, maxY, minZ, maxZ);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return this;
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
            points++;
            side = Math.max(side, Math.sqrt(x * x + z * z));
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {}

    @Override
    public void defaultColor(int r, int g, int b, int a) {}

    @Override
    public void unsetDefaultColor() {}
}
