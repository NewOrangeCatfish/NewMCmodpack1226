package io.github.neworangecatfish.btcf.core.death;

/**
 * How long items dropped by a dying player lie (read from BTW CE 3.1.1 {@code EntityItem}, CC BY 4.0). They do not
 * age away. After a grace period they vanish once their owner has died {@code DeathCountForItemDespawn} more times;
 * a negative value (relaxed, classic) keeps them for good. Pure Java.
 */
public final class DeathItemRules {
    /** Nine minutes. A player who was respawned less than this ago only gets what is left of it. */
    public static final long MAX_GRACE_TICKS = 10800L;

    public static long graceEnds(long now, long lastSpawnAssignment) {
        long sinceRespawn = now - lastSpawnAssignment;
        return now + (sinceRespawn >= 0 && sinceRespawn < MAX_GRACE_TICKS ? MAX_GRACE_TICKS - sinceRespawn : MAX_GRACE_TICKS);
    }

    /**
     * {@code deathsAtDrop} counts the owner's deaths before the one that dropped the item, {@code deathsNow} all of
     * them up to now.
     */
    public static boolean expired(long now, long graceEnds, int deathsAtDrop, int deathsNow, int deathsAllowed) {
        return deathsAllowed >= 0 && now >= graceEnds && deathsNow > deathsAtDrop + deathsAllowed;
    }

    private DeathItemRules() {}
}
