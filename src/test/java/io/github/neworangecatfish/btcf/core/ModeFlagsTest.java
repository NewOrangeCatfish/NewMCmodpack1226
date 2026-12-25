package io.github.neworangecatfish.btcf.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.neworangecatfish.btcf.core.nightmare.DamageHunger;
import io.github.neworangecatfish.btcf.core.nightmare.ModeFlags;
import org.junit.jupiter.api.Test;

class ModeFlagsTest {
    @Test
    void lettersFollowTheSourceOrder() {
        assertEquals("", ModeFlags.text(0));
        assertEquals("BM", ModeFlags.text(ModeFlags.BLOODMARE));
        assertEquals("BM TE NITE RT", ModeFlags.text(ModeFlags.REAL_TIME | ModeFlags.NITE | ModeFlags.TOTAL_ECLIPSE | ModeFlags.BLOODMARE));
        assertEquals("NoHit", ModeFlags.text(ModeFlags.NO_HIT));
        assertEquals("NoHit CM DSN", ModeFlags.text(ModeFlags.NO_HIT | ModeFlags.CANCER_MODE | ModeFlags.DARK_STORMY_NIGHT));
        assertEquals("HM", ModeFlags.text(ModeFlags.HORDE_MODE));
    }

    @Test
    void hungerDrainNumbersAreTheSources() {
        assertEquals(0.1F, DamageHunger.drain("minecraft:fall"));
        assertEquals(0.2F, DamageHunger.drain("minecraft:generic"));
        assertEquals(0.02F, DamageHunger.drain("minecraft:on_fire"));
        assertEquals(0.3F, DamageHunger.drain("btcf:gloom"));
        assertEquals(0.5F, DamageHunger.drain("btcf:saw"));
        assertEquals(0.0F, DamageHunger.drain("minecraft:cactus"));
        assertEquals(0.4F, DamageHunger.extra("btcf:saw", 0.1F), 1e-6);
        assertEquals(0.0F, DamageHunger.extra("minecraft:fall", 0.5F));
    }

    @Test
    void theMeaBitIsNotALetter() {
        assertEquals("", ModeFlags.text(ModeFlags.MEA));
        assertEquals(0, ModeFlags.challengeBits(ModeFlags.MEA));
        assertEquals(ModeFlags.NITE, ModeFlags.challengeBits(ModeFlags.MEA | ModeFlags.NITE));
        assertEquals(ModeFlags.NITE, ModeFlags.challengeBits(ModeFlags.SLIME_RAIN | ModeFlags.NITE));
        // the packet carries the mask as a short, read back unsigned
        assertEquals(0xFFFF, ModeFlags.SLIME_RAIN | (ModeFlags.SLIME_RAIN - 1));
    }
}
