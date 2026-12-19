package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode: the End is dark. Without night vision the screen is nearly black in the End. Reads the server config, so it works in
 * singleplayer and on a LAN host; on a remote server the client cannot see the setting and the overlay stays off. Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EndDarknessClient {
    private EndDarknessClient() {}

    /** Alpha of the black cover (0xE0 of 0xFF). */
    public static final int COVER = 0xE0000000;

    public static boolean dark(boolean enabled, boolean inEnd, boolean nightVision) {
        return enabled && inEnd && !nightVision;
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "nightmare_end_dark", (gui, g, partial, w, h) -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null || p.isSpectator()) {
                return;
            }
            if (dark(NightmareState.enabled(), p.level().dimension() == Level.END, p.hasEffect(MobEffects.NIGHT_VISION))) {
                g.fill(0, 0, w, h, COVER);
            }
        });
    }
}
