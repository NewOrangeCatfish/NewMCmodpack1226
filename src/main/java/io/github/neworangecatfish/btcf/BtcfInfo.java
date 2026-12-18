package io.github.neworangecatfish.btcf;

/**
 * Pure constants, no Minecraft classes, so plain JUnit tests can use it.
 * The mod id is {@code btcf} (Better Than Catfish), owner decision recorded in docs/DECISIONS.md.
 * If it ever changes: {@link #MOD_ID}, {@code mod_id} in gradle.properties, the data folder names under
 * src/main/resources, and the base package must all change together.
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
