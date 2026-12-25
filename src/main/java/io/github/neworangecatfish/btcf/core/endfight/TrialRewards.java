package io.github.neworangecatfish.btcf.core.endfight;

/**
 * What killing the three trial dragons pays. All three together give a quarter of the 12000 XP of vanilla's first Ender
 * Dragon kill. The number is a first pick (inferred), not from BTW or Nightmare Mode, which have no such dragons.
 */
public final class TrialRewards {
    public static final int XP_PER_DRAGON = 1000;

    private TrialRewards() {
    }

    /** One player's part when {@code players} share a dragon's XP. */
    public static int share(int players) {
        return players <= 0 ? 0 : XP_PER_DRAGON / players;
    }
}
