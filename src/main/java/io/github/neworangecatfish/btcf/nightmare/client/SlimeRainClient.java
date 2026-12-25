package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.client.StatusHud;
import net.minecraft.client.particle.Particle;
import net.minecraft.resources.ResourceLocation;

/** Client side of the Slime Rain look. The picture is Nightmare Mode's own (MIT). */
public final class SlimeRainClient {
    private SlimeRainClient() {}

    private static final ResourceLocation SLIME_RAIN = new ResourceLocation(BtcfInfo.MOD_ID, "textures/environment/nm_slime_rain.png");

    public static ResourceLocation rainTexture(ResourceLocation vanilla) {
        return StatusHud.slimeRainOn() && vanilla.getPath().equals("textures/environment/rain.png") ? SLIME_RAIN : vanilla;
    }

    public static void tint(Particle drop) {
        if (StatusHud.slimeRainOn()) {
            drop.setColor(0.05F, 0.95F, 0.05F);
        }
    }
}
