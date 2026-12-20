package io.github.neworangecatfish.btcf.core.nightmare;

import java.util.ArrayList;
import java.util.List;

/** Which Nightmare Mode advancement events fire when the flags change. Pure logic (no Minecraft classes) so JUnit can test it. */
public final class AdvancementEvents {
    private AdvancementEvents() {}

    /** Which events fire for these flag changes (pure, tested). */
    public static List<String> eventsFor(boolean wasNight, boolean isNight, boolean wasBlood, boolean isBlood,
            boolean wasEclipse, boolean isEclipse, boolean wasHell, boolean isHell, int stage) {
        List<String> out = new ArrayList<>();
        if (stage >= 1) {
            out.add("nm_hardmode");
        }
        if (wasNight && !isNight) {
            out.add("nm_morning_second_day");
        }
        if (wasBlood && !isBlood) {
            out.add("nm_first_bloodmoon");
            if (stage >= 2) {
                out.add("nm_wither_bloodmoon");
            }
        }
        if (wasEclipse && !isEclipse) {
            out.add("nm_first_eclipse");
        }
        // nm_survive_hell (Day of Reckoning) is not a flag flip: it fires when a player holds a Hell Gem (HellEvents, HellRules.reckoningDue).
        return out;
    }

}
