package io.github.neworangecatfish.btcf.core.mining;

/**
 * BTW's mining divisor (read from BTW CE 3.1.1 {@code Block}, CC BY 4.0). Progress per tick is speed / hardness / d.
 * With a tool made for the block d is 30. With anything else, the bare hand included, d is 200 times the mode's
 * {@code NoToolBlockHardnessMultiplier}. Vanilla 1.20.1 uses 30 when the block may drop and 100 when not, so this
 * gives the factor to put on the vanilla speed. Pure Java.
 */
public final class MiningSpeed {
    public static final float TOOL_DIVISOR = 30f;
    public static final float HAND_DIVISOR = 200f;
    private static final float VANILLA_WRONG_TOOL_DIVISOR = 100f;

    public static float factor(boolean rightTool, boolean vanillaMayHarvest, float noToolMultiplier) {
        float vanilla = vanillaMayHarvest ? TOOL_DIVISOR : VANILLA_WRONG_TOOL_DIVISOR;
        float btw = rightTool ? TOOL_DIVISOR : HAND_DIVISOR * noToolMultiplier;
        return vanilla / btw;
    }

    private MiningSpeed() {}
}
