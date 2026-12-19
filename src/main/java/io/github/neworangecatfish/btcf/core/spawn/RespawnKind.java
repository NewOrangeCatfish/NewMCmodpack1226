package io.github.neworangecatfish.btcf.core.spawn;

/**
 * Which label the death screen's respawn button gets (BTW lang: Respawn, Respawn Randomly, Respawn Nearby). Pure Java.
 * The rule is BTW's own (read from the patched DeathScreen.init): without hardcore spawn it says "Respawn"; with it, "Respawn
 * Nearby" when the player's last spawn assignment is younger than the reassignment window (10800 ticks, and not 0),
 * which is the soft respawn back to the old place, else "Respawn Randomly". The server decides when a player dies and
 * syncs the ordinal to that client.
 */
public enum RespawnKind {
    NORMAL, RANDOM, NEARBY;

    /**
     * @param hardcoreSpawnMode the difficulty mode casts players out to a random place
     * @param softRespawn the player's last assignment is recent (see {@code HardcoreSpawnMath.isSoftRespawn})
     */
    public static RespawnKind decide(boolean hardcoreSpawnMode, boolean softRespawn) {
        if (!hardcoreSpawnMode) {
            return NORMAL;
        }
        return softRespawn ? NEARBY : RANDOM;
    }

    public static RespawnKind fromOrdinal(int i) {
        RespawnKind[] all = values();
        return i >= 0 && i < all.length ? all[i] : NORMAL;
    }
}
