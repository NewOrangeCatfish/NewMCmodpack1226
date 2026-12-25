package io.github.neworangecatfish.btcf.endgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.neworangecatfish.btcf.endgame.client.VesselXpRenderer;
import org.junit.jupiter.api.Test;

/** BTW ArcaneVesselXPTexture pulse and ArcaneVesselBlock fill height, as numbers. */
class VesselXpRendererTest {
    @Test
    void pulseStaysBetweenAQuarterAndFullAndRepeatsEvery360Ticks() {
        float min = 9, max = -9;
        for (int t = 0; t < 360; t++) {
            float v = VesselXpRenderer.pulse(t);
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        assertTrue(min >= 0.25F - 1e-4F && min < 0.26F, "min " + min);
        assertTrue(max <= 1.0F + 1e-4F && max > 0.99F, "max " + max);
        assertEquals(VesselXpRenderer.pulse(17), VesselXpRenderer.pulse(377), 1e-4F);
        assertEquals(0.625F, VesselXpRenderer.pulse(0), 1e-4F);
    }

    @Test
    void fillRisesFromJustAboveTheFloorToJustUnderTheRim() {
        assertEquals(0.25F + (0.875F - 0.25F) * 0.1F, VesselXpRenderer.fillTop(1), 1e-5F);
        assertEquals(0.875F, VesselXpRenderer.fillTop(10), 1e-5F);
        for (int l = 1; l < 10; l++) assertTrue(VesselXpRenderer.fillTop(l) < VesselXpRenderer.fillTop(l + 1));
    }
}
