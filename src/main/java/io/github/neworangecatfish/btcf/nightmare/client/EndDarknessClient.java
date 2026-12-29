package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode: the End is dark. Without night vision the screen is nearly black in the End. Reads the Nightmare flag the server
 * syncs with the HUD packet, so it works on remote servers too. Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EndDarknessClient {
    private EndDarknessClient() {}

    /** Alpha of the black cover (0xE0 of 0xFF). */
    public static final int COVER = 0xE0000000;

    public static boolean dark(boolean enabled, boolean inEnd, boolean nightVision) {
        return enabled && inEnd && !nightVision;
    }

    /** Alpha and red of the Blood Moon tint. */
    public static final int BLOOD_TINT = 0x38A00000;

    public static boolean tint(boolean bloodMoon, boolean overworld) {
        return bloodMoon && overworld;
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "nightmare_blood_moon_tint", (gui, g, partial, w, h) -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p != null && io.github.neworangecatfish.btcf.config.BtcfConfig.bloodmoonColors() && tint(io.github.neworangecatfish.btcf.client.StatusHud.bloodMoonOn(), p.level().dimension() == Level.OVERWORLD)) {
                cover(g, w, h, BLOOD_TINT);
            }
        });
        e.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "nightmare_end_dark", (gui, g, partial, w, h) -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null || p.isSpectator()) {
                return;
            }
            if (dark(io.github.neworangecatfish.btcf.client.StatusHud.nightmareOn(), p.level().dimension() == Level.END, p.hasEffect(MobEffects.NIGHT_VISION))) {
                cover(g, w, h, COVER);
            }
        });
    }

    /**
     * A tint over the world, under the rest of the HUD. It must not write depth: a plain fill did, and then every boss bar
     * name and every bar after the first was drawn behind it and lost (seen in the End with the trial's three bars).
     */
    private static void cover(GuiGraphics g, int w, int h, int color) {
        g.fill(RenderType.guiOverlay(), 0, 0, w, h, color);
    }
}
