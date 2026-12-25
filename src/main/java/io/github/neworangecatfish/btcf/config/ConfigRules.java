package io.github.neworangecatfish.btcf.config;

/** Pure rules behind the client side config options, kept free of Minecraft classes so JUnit can test them. */
public final class ConfigRules {
    private ConfigRules() {}

    /** The nausea strength that equals vanilla's wobble (BTW default 3; the scale is inferred: strength / 3). */
    public static final int NAUSEA_VANILLA = 3;

    /** Factor on vanilla's screen spin intensity: 0 switches the wobble off, 3 (default) is vanilla, 10 is about 3.3 times. */
    public static float nauseaFactor(int strength) {
        return Math.max(0, strength) / (float) NAUSEA_VANILLA;
    }

    /** Heart type: hardcore hearts in a hardcore world, or in survival-like play when {@code client.use-hardcore-hearts-in-survival}. */
    public static boolean hardcoreHearts(boolean levelHardcore, boolean optionOn, boolean survivalLike) {
        return levelHardcore || (optionOn && survivalLike);
    }

    /** {@code server.enable-hardcore-player-names}: 0 vanilla name tags, 1 and 2 hide the name tag over other players (inferred; BTW's 1 versus 2 not determined). */
    public static boolean hideOtherPlayerNameTags(int mode) {
        return mode >= 1;
    }

    /** {@code general.disable-end-text}: the End poem and credits screen is skipped when on. */
    public static boolean skipEndText(boolean optionOn, boolean isCreditsScreen) {
        return optionOn && isCreditsScreen;
    }
}
