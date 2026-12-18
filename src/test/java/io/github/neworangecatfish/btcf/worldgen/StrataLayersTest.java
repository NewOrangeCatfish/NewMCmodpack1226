package io.github.neworangecatfish.btcf.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.worldgen.StrataLayers.Layer;
import org.junit.jupiter.api.Test;

class StrataLayersTest {
    @Test
    void deepLineKeepsBtwDistanceFromBottom() {
        assertEquals(-40, StrataLayers.DEEP_TOP_Y);
        assertEquals(24, StrataLayers.DEEP_TOP_Y - StrataLayers.WORLD_BOTTOM);
    }

    @Test
    void columnRollMovesLineByOne() {
        assertEquals(-40, StrataLayers.deepTopY(0));
        assertEquals(-39, StrataLayers.deepTopY(1));
        assertThrows(IllegalArgumentException.class, () -> StrataLayers.deepTopY(2));
        assertThrows(IllegalArgumentException.class, () -> StrataLayers.deepTopY(-1));
    }

    @Test
    void layersFromBottomToTop() {
        assertEquals(Layer.DEEP_STRATA, StrataLayers.layerAt(-60, 0));
        assertEquals(Layer.DEEP_STRATA, StrataLayers.layerAt(-40, 0));
        assertEquals(Layer.DEEPSLATE, StrataLayers.layerAt(-39, 0));
        assertEquals(Layer.DEEP_STRATA, StrataLayers.layerAt(-39, 1));
        assertEquals(Layer.DEEPSLATE, StrataLayers.layerAt(-1, 0));
        assertEquals(Layer.STONE, StrataLayers.layerAt(0, 0));
        assertEquals(Layer.STONE, StrataLayers.layerAt(200, 1));
    }
}
