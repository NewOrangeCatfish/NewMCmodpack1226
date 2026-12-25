package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * The "Config on HUD" line of Nightmare Mode: short letters for the challenge modes that are on (Nightmare Mode 1.1.6
 * NMConfUtils.getTextForActiveConfig, MIT). Pure logic, so it is tested without a game. The letters and their order are the
 * source's; Horde Mode has no letters in the source (it has no code there), so it gets HM at the end.
 */
public final class ModeFlags {
    private ModeFlags() {}

    public static final int BLOODMARE = 1;
    public static final int TOTAL_ECLIPSE = 1 << 1;
    public static final int EVOLVED_MOBS = 1 << 2;
    public static final int BUFFED_SQUIDS = 1 << 3;
    public static final int MAGIC_MONSTERS = 1 << 4;
    public static final int NITE = 1 << 5;
    public static final int NO_SKYBASES = 1 << 6;
    public static final int UNKILLABLE_MOBS = 1 << 7;
    public static final int MORE_VARIANTS = 1 << 8;
    public static final int CANCER_MODE = 1 << 9;
    public static final int DARK_STORMY_NIGHT = 1 << 10;
    public static final int REAL_TIME = 1 << 11;
    public static final int NO_HIT = 1 << 12;
    public static final int HORDE_MODE = 1 << 13;
    /** Not a letter on the HUD: M.E.A. is on (the client needs it for the cobweb camera lock). */
    public static final int MEA = 1 << 14;
    /** Not a letter either: the Slime Rain event is on (the client paints the rain green). The last bit of the packet's short. */
    public static final int SLIME_RAIN = 1 << 15;

    /** The challenge modes of the mask, without the M.E.A. and Slime Rain bits. */
    public static int challengeBits(int mask) {
        return mask & ~(MEA | SLIME_RAIN);
    }

    private static final int[] BITS = {BLOODMARE, TOTAL_ECLIPSE, EVOLVED_MOBS, BUFFED_SQUIDS, MAGIC_MONSTERS, NITE, NO_SKYBASES,
            UNKILLABLE_MOBS, MORE_VARIANTS, CANCER_MODE, DARK_STORMY_NIGHT, REAL_TIME, HORDE_MODE};
    private static final String[] LETTERS = {"BM", "TE", "EM", "BS", "MM", "NITE", "NS", "UM", "MV", "CM", "DSN", "RT", "HM"};

    /** "BM TE NITE", with "NoHit " in front when NoHit is on ("NoHit" alone when nothing else is). Empty when nothing is on. */
    public static String text(int mask) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < BITS.length; i++) {
            if ((mask & BITS[i]) != 0) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(LETTERS[i]);
            }
        }
        if ((mask & NO_HIT) != 0) {
            return sb.length() > 0 ? "NoHit " + sb : "NoHit";
        }
        return sb.toString();
    }
}
