package io.github.neworangecatfish.btcf.core.mite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MiteRulesTest {
    @Test
    void acidNeverDestroysGear() {
        assertEquals(4, MiteRules.worn(0, 100, 4));
        assertEquals(99, MiteRules.worn(97, 100, 4));
        assertEquals(99, MiteRules.worn(99, 100, 4));
        assertEquals(100, MiteRules.worn(100, 100, 4), "an item already past that point is left as it is");
        assertEquals(0, MiteRules.worn(0, 0, 4), "no durability, no wear");
    }

    @Test
    void wardsLetTheRightHitsThrough() {
        for (MiteRules.Ward ward : MiteRules.Ward.values()) {
            assertTrue(ward.takes(MiteRules.Hit.SPECIAL_WEAPON), ward.name());
            assertTrue(ward.takes(MiteRules.Hit.VOID), ward.name());
            assertFalse(ward.takes(MiteRules.Hit.MUNDANE_WEAPON), ward.name());
        }
        assertTrue(MiteRules.Ward.UNDEAD_SPIRIT.takes(MiteRules.Hit.OTHER));
        assertTrue(MiteRules.Ward.FIRE_ELEMENTAL.takes(MiteRules.Hit.WATER));
        assertFalse(MiteRules.Ward.FIRE_ELEMENTAL.takes(MiteRules.Hit.LAVA));
        assertTrue(MiteRules.Ward.OOZE.takes(MiteRules.Hit.LAVA));
        assertFalse(MiteRules.Ward.OOZE.takes(MiteRules.Hit.FIRE));
        assertTrue(MiteRules.Ward.PUDDING.takes(MiteRules.Hit.FIRE));
        assertFalse(MiteRules.Ward.PUDDING.takes(MiteRules.Hit.OTHER));
    }

    @Test
    void recolourKeepsHolesAndFollowsBrightness() {
        assertEquals(0x00123456, MiteRecolor.ramp(0x00123456, 0xFF0000, 0xFFFFFF, 255), "transparent stays");
        assertEquals(0xFF000000, MiteRecolor.ramp(0xFF000000, 0x804020, 0xFFFFFF, 255), "black stays black");
        assertEquals(0xFF804020, MiteRecolor.ramp(0xFF808080, 0x804020, 0xFFFFFF, 255), "middle grey takes the middle colour");
        assertEquals(0x80FFFFFF, MiteRecolor.ramp(0x80FFFFFF, 0x804020, 0xFFFFFF, -1), "white takes the high colour, opacity kept");
    }

    @Test
    void earthKindsComeFromTheGround() {
        assertEquals(EarthKind.DEEPSLATE, EarthKind.of("deepslate"));
        assertEquals(EarthKind.STONE, EarthKind.of("grass_block"));
        assertEquals(EarthKind.STONE, EarthKind.byId(99));
    }
}
