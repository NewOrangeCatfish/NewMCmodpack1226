package io.github.neworangecatfish.btcf.sail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SailBoatsTest {
    @Test
    void pushIsAlongTheHeading() {
        Vec3 v = SailBoats.push(Vec3.ZERO, 0.0F);
        assertEquals(0.0, v.x, 1.0E-12);
        assertEquals(SailBoats.PUSH, v.z, 1.0E-12);
        Vec3 w = SailBoats.push(Vec3.ZERO, 90.0F);
        assertEquals(-SailBoats.PUSH, w.x, 1.0E-12);
        assertEquals(0.0, w.z, 1.0E-9);
    }

    @Test
    void speedIsClamped() {
        Vec3 v = new Vec3(0.0, 0.0, 0.4);
        Vec3 w = SailBoats.push(v, 0.0F);
        assertTrue(w.horizontalDistance() <= SailBoats.MAX_SPEED + 1.0E-9);
    }

    @Test
    void verticalSpeedIsKept() {
        assertEquals(0.3, SailBoats.push(new Vec3(0, 0.3, 0), 45.0F).y, 1.0E-12);
    }
}
