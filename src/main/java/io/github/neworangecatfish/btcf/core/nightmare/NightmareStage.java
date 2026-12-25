package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode world stages. The idea and the stage rule come from Nightmare Mode (elmi2305, MIT): the stage is the
 * furthest milestone the world has reached. {@link #progress()} is the number the mob formulas multiply (0 to 3).
 */
public enum NightmareStage {
    PRE_HARDMODE(0),
    HARDMODE(1),
    POST_WITHER(2),
    POST_DRAGON(3);

    private final int progress;

    NightmareStage(int progress) {
        this.progress = progress;
    }

    public int progress() {
        return progress;
    }

    /**
     * Nightmare Mode's rule: dragon killed is post-dragon, Wither summoned or End reached is post-wither, Nether reached
     * is hardmode, else pre-hardmode.
     */
    public static NightmareStage of(boolean netherReached, boolean witherSummonedOrEndReached, boolean dragonKilled) {
        if (dragonKilled) {
            return POST_DRAGON;
        }
        if (witherSummonedOrEndReached) {
            return POST_WITHER;
        }
        if (netherReached) {
            return HARDMODE;
        }
        return PRE_HARDMODE;
    }
}
