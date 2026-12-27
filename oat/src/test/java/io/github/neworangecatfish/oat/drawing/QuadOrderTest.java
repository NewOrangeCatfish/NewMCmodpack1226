package io.github.neworangecatfish.oat.drawing;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.Random;

import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The counting sort must give the game's own order, down to which of two equally far faces comes first. */
class QuadOrderTest {
    private static final float[] ODD = {0.0F, -0.0F, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY,
            Float.MIN_VALUE, -Float.MIN_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, 1.0F, -1.0F};

    @Test
    void anyNumbersComeOutAsTheGameOrdersThem() {
        Random random = new Random(7);
        for (int c = 0; c < 2000; c++) {
            int n = random.nextInt(c < 1900 ? 200 : 5000);
            float[] values = new float[n];
            Vector3f[] carriers = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                values[i] = switch (c % 3) {
                    case 0 -> Float.intBitsToFloat(random.nextInt());
                    case 1 -> ODD[random.nextInt(ODD.length)];
                    default -> random.nextInt(6) - 3;
                };
                carriers[i] = new Vector3f(values[i], 0, 0);
            }
            assertArrayEquals(VertexSorting.byDistance(point -> point.x).sort(carriers), QuadOrder.descending(values), "case " + c);
        }
    }

    @Test
    void facesAroundTheEyeComeOutAsTheGameOrdersThem() {
        Random random = new Random(8);
        for (int c = 0; c < 500; c++) {
            Vector3f[] centres = new Vector3f[random.nextInt(600)];
            for (int i = 0; i < centres.length; i++) {
                centres[i] = c % 2 == 0 ? new Vector3f(random.nextInt(5) - 2, random.nextInt(3), random.nextInt(5) - 2)
                        : new Vector3f(random.nextFloat() * 64 - 32, random.nextFloat() * 16, random.nextFloat() * 64 - 32);
            }
            assertArrayEquals(VertexSorting.DISTANCE_TO_ORIGIN.sort(centres), QuadOrder.farthestFirst(centres), "case " + c);
        }
    }
}
