package io.github.neworangecatfish.btcf.log;

/**
 * Pure rules of BTW's chewed logs (read from {@code ChewedLogBlock.convertBlock}, {@code setConnectionFlagsForBlock} and
 * {@code checkForReplaceWithSpike}). Hitting a log with a tool that cannot harvest it chews it; a chewed log (damage 0 to 3)
 * loses one step per break, never harvests (harvest level 1000), and at damage 3 turns into a spike when only one of its two
 * ends is joined to another log.
 */
public final class ChewedLogRules {
    private ChewedLogRules() {}

    public enum Drop { NONE, STICK, SAW_DUST }

    /** What one break step of a chewed log at {@code damage} ejects: stumps give 2 saw dust, other logs alternate stick/saw dust. */
    public static Drop[] stepDrops(int damage, boolean stump) {
        if (damage >= 3) return stump ? new Drop[] {Drop.SAW_DUST, Drop.SAW_DUST} : new Drop[] {Drop.SAW_DUST};
        int newDamage = damage + 1;
        if (stump) return new Drop[] {Drop.SAW_DUST, Drop.SAW_DUST};
        return new Drop[] {newDamage == 1 || newDamage == 3 ? Drop.STICK : Drop.SAW_DUST};
    }

    /** True when the log is used up by this step (it was already at damage 3). */
    public static boolean isFinished(int damage) {
        return damage >= 3;
    }

    /** A chewed log that reached damage 3 becomes a spike when exactly one end is open and it is not a stump. */
    public static boolean becomesSpike(int damage, boolean stump, boolean positiveEndJoined, boolean negativeEndJoined) {
        if (damage != 3 || stump) return false;
        return positiveEndJoined != negativeEndJoined;
    }

    /** Hardness multiplier: stumps are three times as hard. */
    public static float hardnessFactor(boolean stump) {
        return stump ? 3.0F : 1.0F;
    }
}
