package io.github.neworangecatfish.btcf.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import org.junit.jupiter.api.Test;

class WoolColorsTest {
    @Test
    void namesAndIndexAgree() {
        assertEquals(16, WoolColors.NAMES.length);
        assertEquals(16, WoolColors.RGB.length);
        for (int i = 0; i < 16; i++) {
            assertEquals(i, WoolColors.indexOf(WoolColors.NAMES[i]));
        }
        assertEquals(-1, WoolColors.indexOf("teal"));
        assertEquals(0, WoolColors.indexOf("black"));
        assertEquals(15, WoolColors.indexOf("white"));
    }

    @Test
    void itemPathsGiveTheColour() {
        assertEquals(7, WoolColors.indexOfWoolItemPath("light_gray_wool_piece"));
        assertEquals(1, WoolColors.indexOfWoolItemPath("red_knit_wool"));
        assertEquals(4, WoolColors.indexOfWoolItemPath("blue_wool"));
        assertEquals(-1, WoolColors.indexOfWoolItemPath("red_wool_slab"));
        assertEquals(-1, WoolColors.indexOfWoolItemPath("stick"));
        assertEquals(-1, WoolColors.indexOfWoolItemPath("teal_wool_piece"));
    }

    @Test
    void averageUsesIntegerDivisionPerChannel() {
        assertEquals(WoolColors.RGB[1], WoolColors.average(new int[]{1}));
        assertEquals(0, WoolColors.average(new int[0]));
        // white and black: (255+16)/2 = 135 in each channel
        assertEquals(135 << 16 | 135 << 8 | 135, WoolColors.average(new int[]{0, 15}));
    }

    @Test
    void everyColourIsItsOwnClosest() {
        // greys go through the brightness fallback, so only the coloured ones are guaranteed
        for (int i = 0; i < 16; i++) {
            int c = WoolColors.closestIndex(WoolColors.RGB[i]);
            if (i != 0 && i != 7 && i != 8 && i != 15) {
                assertEquals(i, c, WoolColors.NAMES[i]);
            }
        }
        assertEquals(15, WoolColors.closestIndex(WoolColors.RGB[15]));
        assertEquals(0, WoolColors.closestIndex(WoolColors.RGB[0]));
    }

    @Test
    void blendsLandOnTheirHardPoints() {
        // red + blue is exactly the purple blend point, blue + white the light blue one, red + yellow the orange one
        assertEquals(5, WoolColors.closestIndex(WoolColors.average(new int[]{1, 4})));
        assertEquals(12, WoolColors.closestIndex(WoolColors.average(new int[]{4, 15})));
        assertEquals(14, WoolColors.closestIndex(WoolColors.average(new int[]{1, 11})));
        assertEquals(9, WoolColors.closestIndex(WoolColors.average(new int[]{1, 15})));
    }

    @Test
    void greysFallBackOnBrightness() {
        assertEquals(0, WoolColors.closestIndex(0x202020));
        assertEquals(8, WoolColors.closestIndex(0x606060));
        assertEquals(7, WoolColors.closestIndex(WoolColors.average(new int[]{0, 15})));
        assertEquals(15, WoolColors.closestIndex(0xF0F0F0));
    }
}
