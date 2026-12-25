package io.github.neworangecatfish.btcf.core.nightmare;

/** Nightmare Mode 1.1.6 skeleton tricks (numbers from the source, MIT): jump shot, bow slap and the Blood Moon volley. */
public final class SkeletonTacticRules {
    /** Ticks between two jumps made to shoot over cover. */
    public static final int JUMP_COOLDOWN = 60;
    /** Upward speed of that jump. */
    public static final double JUMP_SPEED = 0.45;
    /** Squared distance at which a bow skeleton hits with the bow, checked every {@link #SLAP_PERIOD} ticks. */
    public static final double SLAP_DISTANCE_SQ = 2.0;
    public static final int SLAP_PERIOD = 20;

    private SkeletonTacticRules() {}

    /** Ticks from one shot to the next: 60, 50, 45 to 49, 40 to 44 by world stage. */
    public static int shotCycle(int p, int roll5) {
        return p <= 0 ? 60 : p == 1 ? 50 : p == 2 ? 45 + roll5 : 40 + roll5;
    }

    /** Bow range in blocks: 18, 21, 24, 27 by world stage. */
    public static float shotRange(int p) {
        return 18.0F + p * 3;
    }

    /** A lightning skeleton shoots every 200 ticks, from 12 blocks. */
    public static final int LIGHTNING_CYCLE = 200;
    public static final float LIGHTNING_RANGE = 12.0F;
    /** Ticks a 1.20.1 bow goal spends drawing; its pause between shots comes on top (inferred mapping of the source's cycle). */
    public static final int DRAW_TICKS = 20;

    /** Extra arrows after a shot on a Blood Moon, from two coin flips. */
    public static int extraArrows(boolean first, boolean second) {
        return first ? (second ? 2 : 1) : 0;
    }
}
