package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.client.StatusHud;
import net.minecraft.client.particle.Particle;
import net.minecraft.resources.ResourceLocation;

/** The coloured rain of Nightmare Mode: green in a Slime Rain, red on a Blood Moon. Both pictures are drawn by us. */
public final class SlimeRainClient {
    private SlimeRainClient() {}

    private static final ResourceLocation SLIME_RAIN = new ResourceLocation(BtcfInfo.MOD_ID, "textures/environment/nm_slime_rain.png");

    private static final ResourceLocation BLOOD_RAIN = new ResourceLocation(BtcfInfo.MOD_ID, "textures/environment/nm_blood_rain.png");

    public static ResourceLocation rainTexture(ResourceLocation vanilla) {
        if (!vanilla.getPath().equals("textures/environment/rain.png")) {
            return vanilla;
        }
        if (StatusHud.bloodMoonOn()) {
            return BLOOD_RAIN;
        }
        return StatusHud.slimeRainOn() ? SLIME_RAIN : vanilla;
    }

    public static void tint(Particle drop) {
        if (StatusHud.bloodMoonOn()) {
            drop.setColor(0.6F, 0.03F, 0.03F);
        } else if (StatusHud.slimeRainOn()) {
            drop.setColor(0.05F, 0.95F, 0.05F);
        }
    }
}
