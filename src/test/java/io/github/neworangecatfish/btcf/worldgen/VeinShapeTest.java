package io.github.neworangecatfish.btcf.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class VeinShapeTest {
    private static final BlockPos ORIGIN = new BlockPos(100, -52, -37);

    @Test
    void sameSeedSameVein() {
        List<BlockPos> a = VeinShape.blob(RandomSource.create(42L), ORIGIN, 7);
        List<BlockPos> b = VeinShape.blob(RandomSource.create(42L), ORIGIN, 7);
        assertEquals(a, b);
        assertFalse(a.isEmpty());
    }

    @Test
    void noDuplicatesAndStaysNearOrigin() {
        for (long seed = 0; seed < 200; seed++) {
            List<BlockPos> blob = VeinShape.blob(RandomSource.create(seed), ORIGIN, 7);
            assertEquals(blob.size(), new HashSet<>(blob).size(), "duplicates for seed " + seed);
            for (BlockPos p : blob) {
                assertTrue(Math.abs(p.getX() - ORIGIN.getX()) <= 6, "x too far for seed " + seed + ": " + p);
                assertTrue(Math.abs(p.getZ() - ORIGIN.getZ()) <= 6, "z too far for seed " + seed + ": " + p);
                assertTrue(Math.abs(p.getY() - ORIGIN.getY()) <= 6, "y too far for seed " + seed + ": " + p);
            }
        }
    }

    @Test
    void biggerSizeMeansMoreBlocksOnAverage() {
        long small = 0;
        long big = 0;
        for (long seed = 0; seed < 200; seed++) {
            small += VeinShape.blob(RandomSource.create(seed), ORIGIN, 4).size();
            big += VeinShape.blob(RandomSource.create(seed), ORIGIN, 16).size();
        }
        assertTrue(big > small * 2, "size 16 should give far more blocks than size 4: " + big + " vs " + small);
    }

    @Test
    void sizeZeroIsEmpty() {
        assertTrue(VeinShape.blob(RandomSource.create(1L), ORIGIN, 0).isEmpty());
    }
}
