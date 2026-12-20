package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.client.StatusHud;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import net.minecraft.world.level.Level;

/**
 * Client side of the Nightmare gloom night: the server rule ({@code NightmareRules.isGloomNight}) says the sky gives no light, so
 * the client lightmap must not show moonlight either. The inputs (Nightmare Mode on, stage, Blood Moon) come from the HUD packet.
 * Called only from {@code LevelSkyDarkenMixin} on the logical client.
 */
public final class GloomSky {
    private GloomSky() {}

    public static boolean active(Level level) {
        if (!StatusHud.nightmareOn() || level.dimension() != Level.OVERWORLD) {
            return false;
        }
        NightmareStage[] stages = NightmareStage.values();
        NightmareStage stage = stages[Math.max(0, Math.min(stages.length - 1, StatusHud.stage()))];
        return NightmareRules.isGloomNight(stage, level.getDayTime(), level.getMoonPhase(), StatusHud.bloodMoonOn());
    }
}
