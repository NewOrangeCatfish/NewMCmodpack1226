package io.github.neworangecatfish.btcf.groth;

/**
 * Pure numbers of the Nether Groth (BTW NetherGrothBlock, read from the decompiled BTW CE source). Height level 0 to 7 in the
 * block state; the box is (level + 1) / 16 high, so a full grown Groth is half a block.
 */
public final class GrothRules {
    private GrothRules() {}

    public static final int MAX_HEIGHT = 7;
    public static final float SPEED_FACTOR = 0.8F;
    /** Damage of a fully grown Groth to a creature standing in it, and of the spore burst. */
    public static final float TOUCH_DAMAGE = 2.0F;
    public static final float SPORE_DAMAGE = 4.0F;
    public static final int SPORE_RADIUS = 3;
    public static final double SPORE_DAMAGE_RANGE = 5.0;
    public static final int SPORE_NAUSEA_TICKS = 300;
    public static final double TOUCH_LIFT = 0.84;
    public static final double PIGMAN_ANGER_RANGE = 32.0;

    /** Box height in sixteenths of a block. */
    public static int boxPixels(int height) {
        return height + 1;
    }

    /** A Groth below full height grows on netherrack, or when a neighbour is more than one level ahead of it. */
    public static boolean grows(int height, boolean onNetherrack, int maxNeighbourHeight) {
        if (height >= MAX_HEIGHT) return false;
        return onNetherrack || maxNeighbourHeight > height + 1;
    }
}
