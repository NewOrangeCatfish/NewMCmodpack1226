package io.github.neworangecatfish.btcf.core.spawn;

/**
 * Which label the death screen's respawn button gets (BTW lang: Respawn, Respawn Randomly, Respawn Nearby). Pure Java.
 * The server decides when a player dies and syncs the ordinal to that client.
 */
public enum RespawnKind {
    NORMAL, RANDOM, NEARBY;

    /**
     * @param hardcoreSpawnMode the difficulty mode casts players out to a random place
     * @param explicitRespawnPoint the player has a bed or other respawn point, which wins
     * @param softRespawn the last assignment is recent, so the player goes back to the same place
     * @param togetherAvailable another recent spawn location can take the player
     */
    public static RespawnKind decide(boolean hardcoreSpawnMode, boolean explicitRespawnPoint, boolean softRespawn, boolean togetherAvailable) {
        if (!hardcoreSpawnMode || explicitRespawnPoint || softRespawn) {
            return NORMAL;
        }
        return togetherAvailable ? NEARBY : RANDOM;
    }

    public static RespawnKind fromOrdinal(int i) {
        RespawnKind[] all = values();
        return i >= 0 && i < all.length ? all[i] : NORMAL;
    }
}
