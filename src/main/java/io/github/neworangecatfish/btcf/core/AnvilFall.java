package io.github.neworangecatfish.btcf.core;

/** How much a fall wears an anvil (picked for the owner, who asked for more than vanilla without naming a number). */
public final class AnvilFall {
    /** Chance of losing one damage stage, per block fallen. Vanilla's is 0.05, and nothing for a one block drop. */
    public static final float CHANCE_PER_BLOCK = 0.25F;

    private AnvilFall() {
    }

    /** @return the chance that a landing anvil loses one stage: 25 % per block, certain from four blocks up */
    public static float chance(float fallDistance) {
        // a drop of n blocks adds up to n only roughly, so round
        return Math.min(1F, Math.round(fallDistance) * CHANCE_PER_BLOCK);
    }
}
