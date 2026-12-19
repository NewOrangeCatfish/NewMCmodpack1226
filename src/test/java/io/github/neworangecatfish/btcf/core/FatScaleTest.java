package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.core.status.FatScale;
import org.junit.jupiter.api.Test;

class FatScaleTest {
    @Test
    void levelZeroIsTheNormalBody() {
        assertEquals(new FatScale.Scale(1.0F, 1.0F), FatScale.body(0));
        assertEquals(new FatScale.Scale(1.0F, 1.0F), FatScale.armor(0));
        assertEquals(new FatScale.Scale(1.0F, 1.0F), FatScale.body(-1));
    }

    @Test
    void bodyFactorsMatchTheBtwTable() {
        assertEquals(new FatScale.Scale(1.125F, 1.625F), FatScale.body(1));
        assertEquals(new FatScale.Scale(1.25F, 2.25F), FatScale.body(2));
        assertEquals(new FatScale.Scale(1.375F, 2.875F), FatScale.body(3));
        assertEquals(new FatScale.Scale(1.5F, 3.5F), FatScale.body(4));
    }

    @Test
    void armorFactorsMatchTheBtwTable() {
        assertEquals(new FatScale.Scale(1.0625F, 1.4F), FatScale.armor(1));
        assertEquals(new FatScale.Scale(1.125F, 1.8F), FatScale.armor(2));
        assertEquals(new FatScale.Scale(1.1875F, 2.2F), FatScale.armor(3));
        assertEquals(new FatScale.Scale(1.25F, 2.6F), FatScale.armor(4));
    }

    @Test
    void levelsAboveFourUseTheLastRowAndArmorStaysSmallerThanBody() {
        assertEquals(FatScale.body(4), FatScale.body(9));
        assertEquals(FatScale.armor(4), FatScale.armor(9));
        for (int l = 1; l <= 4; l++) {
            assertTrue(FatScale.armor(l).x() < FatScale.body(l).x() && FatScale.armor(l).z() < FatScale.body(l).z(), "level " + l);
        }
    }
}
