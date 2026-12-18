package io.github.neworangecatfish.btcf;

/**
 * Pure constants, no Minecraft classes, so plain JUnit tests can use it.
 * The mod id is a placeholder (docs/DECISIONS.md). To rename: change {@link #MOD_ID}, {@code mod_id}
 * in gradle.properties, the data folder names under src/main/resources, and the base package.
 */
public final class BtcfInfo {
    public static final String MOD_ID = "btcf";

    private BtcfInfo() {}

    /** Builds "modid:path" for a resource id string. */
    public static String id(String path) {
        if (path == null || path.isEmpty()) {
            throw new IllegalArgumentException("path must not be empty");
        }
        return MOD_ID + ":" + path;
    }
}
