package io.github.neworangecatfish.btcf.core.hud;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import java.util.ArrayList;
import java.util.List;

/**
 * Text of the date and time block above the hotbar (idea from the Nightmare Mode and Master of Time HUDs the owner showed:
 * "Blood Moon in 8 Days", "Day 1 / 07:25", "Night 3 / 04:25"). Pure Java, new code. Tick 0 of a day is 06:00 on the clock.
 */
public final class HudText {
    private HudText() {}

    /** Game clock hh:mm for a day time: tick 0 is 06:00, 1000 ticks are an hour. */
    public static String clock(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        int hours = (int) ((t / 1000 + 6) % 24);
        int minutes = (int) ((t % 1000) * 60 / 1000);
        return String.format("%02d:%02d", hours, minutes);
    }

    /** "Day 1" in the daytime, "Night 3" at night; the number is the Nightmare Mode day count (the dawn belongs to the next day). */
    public static String dayLabel(long dayTime) {
        return (NightmareRules.isNight(dayTime) ? "Night " : "Day ") + NightmareRules.dayCount(dayTime);
    }

    /** Whole days from now until the day count that is 9 modulo 16 (0 when that day is today). */
    public static int daysUntilBloodMoon(long dayTime) {
        int day = NightmareRules.dayCount(dayTime);
        return Math.floorMod(9 - day % 16, 16);
    }

    /**
     * The red Blood Moon line, or null when there is none: "Blood Moon" while one is on, "Blood Moon Tonight" on the day of one,
     * else "Blood Moon in N Days". {@code active} is whether the server says a Blood Moon is on.
     */
    public static String bloodMoonLine(long dayTime, boolean active) {
        if (active) {
            return "Blood Moon";
        }
        int days = daysUntilBloodMoon(dayTime);
        if (days == 0) {
            return NightmareRules.isNight(dayTime) ? null : "Blood Moon Tonight";
        }
        return "Blood Moon in " + days + (days == 1 ? " Day" : " Days");
    }

    /** Real time played as dd:hh:mm:ss from ticks. */
    public static String playTime(long ticks) {
        long s = ticks / 20;
        return String.format("%02d:%02d:%02d:%02d", s / 86400, s / 3600 % 24, s / 60 % 60, s % 60);
    }

    /** Whether the stage is one where Blood Moons really happen (Nether reached). */
    public static boolean bloodMoonsPossible(NightmareStage stage) {
        return stage != NightmareStage.PRE_HARDMODE;
    }

    /** Whether the red Blood Moon line shows: Nightmare Mode on and the world past the first stage (the portal was lit). */
    public static boolean showBloodMoon(boolean nightmare, int stage) {
        return nightmare && stage > NightmareStage.PRE_HARDMODE.progress();
    }

    /** Lines of the date block, top to bottom. {@code nightmare} here means "show the Blood Moon line" (see {@link #showBloodMoon}). */
    public static List<String> dateLines(long dayTime, boolean nightmare, boolean bloodMoonActive, boolean realTimer, long playTicks) {
        List<String> out = new ArrayList<>();
        if (nightmare) {
            String bm = bloodMoonLine(dayTime, bloodMoonActive);
            if (bm != null) {
                out.add(bm);
            }
        }
        out.add(dayLabel(dayTime));
        out.add(clock(dayTime));
        if (realTimer) {
            out.add(playTime(playTicks));
        }
        return out;
    }
}
