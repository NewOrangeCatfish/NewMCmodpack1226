package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.client.StatusHud;
import io.github.neworangecatfish.btcf.core.gloom.GloomModel;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import net.minecraft.world.level.Level;

/**
 * Client side of the gloom night: when the server rule says the sky gives no light (BTW's clear new moon night, or a
 * Nightmare Mode gloom night), the client lightmap must not show moonlight either. The Nightmare inputs (mode on, stage,
 * Blood Moon) come from the HUD packet. Called only from {@code mixin/ClientLevelSkyMixin} (client only).
 */
public final class GloomSky {
    private GloomSky() {}

    public static boolean active(Level level) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        if (GloomModel.skyDarkening(level.getTimeOfDay(1.0F), level.getDayTime(), level.getRainLevel(1.0F),
                level.getThunderLevel(1.0F), NightmareSky.eclipseSaid()) >= 15) {
            return true;
        }
        if (!StatusHud.nightmareOn()) {
            return false;
        }
        NightmareStage[] stages = NightmareStage.values();
        NightmareStage stage = stages[Math.max(0, Math.min(stages.length - 1, StatusHud.stage()))];
        return NightmareRules.isGloomNight(stage, level.getDayTime(), level.getMoonPhase(), StatusHud.bloodMoonOn());
    }
}
