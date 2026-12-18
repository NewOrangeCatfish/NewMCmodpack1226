package io.github.neworangecatfish.btcf.worldgen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Shape of an ore vein: a chain of fuzzy ellipsoids along a short slanted line, the classic Minecraft vein look.
 * Pure geometry (no level access) so it can be unit tested. The count of returned positions is at most about
 * {@code size} times the volume of one blob; the size parameter behaves like the vanilla ore "size".
 */
public final class VeinShape {
    private VeinShape() {}

    /** Block positions of one vein around {@code origin}, no duplicates, in a stable order for a given random state. */
    public static List<BlockPos> blob(RandomSource random, BlockPos origin, int size) {
        if (size < 1) {
            return List.of();
        }
        float angle = random.nextFloat() * (float) Math.PI;
        double reach = size / 8.0F;
        double x1 = origin.getX() + Mth.sin(angle) * reach;
        double x2 = origin.getX() - Mth.sin(angle) * reach;
        double z1 = origin.getZ() + Mth.cos(angle) * reach;
        double z2 = origin.getZ() - Mth.cos(angle) * reach;
        double y1 = origin.getY() + random.nextInt(3) - 2;
        double y2 = origin.getY() + random.nextInt(3) - 2;
        Set<BlockPos> out = new LinkedHashSet<>();
        for (int i = 0; i < size; i++) {
            double t = (double) i / size;
            double cx = Mth.lerp(t, x1, x2);
            double cy = Mth.lerp(t, y1, y2);
            double cz = Mth.lerp(t, z1, z2);
            double r = ((Mth.sin((float) (t * Math.PI)) + 1.0) * random.nextDouble() * size / 16.0 + 1.0) / 2.0;
            int minX = Mth.floor(cx - r);
            int maxX = Mth.floor(cx + r);
            int minY = Mth.floor(cy - r);
            int maxY = Mth.floor(cy + r);
            int minZ = Mth.floor(cz - r);
            int maxZ = Mth.floor(cz + r);
            for (int x = minX; x <= maxX; x++) {
                double dx = (x + 0.5 - cx) / r;
                if (dx * dx >= 1.0) continue;
                for (int y = minY; y <= maxY; y++) {
                    double dy = (y + 0.5 - cy) / r;
                    if (dx * dx + dy * dy >= 1.0) continue;
                    for (int z = minZ; z <= maxZ; z++) {
                        double dz = (z + 0.5 - cz) / r;
                        if (dx * dx + dy * dy + dz * dz < 1.0) {
                            out.add(new BlockPos(x, y, z));
                        }
                    }
                }
            }
        }
        return new ArrayList<>(out);
    }
}
