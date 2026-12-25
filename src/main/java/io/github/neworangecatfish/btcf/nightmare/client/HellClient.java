package io.github.neworangecatfish.btcf.nightmare.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.HellRules;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of the Hell event (colours and fog distance read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): the fog turns red
 * and closes in to 120 blocks, and {@code ClientLevelSkyMixin} paints the sky red. The server tells the client when Hell is on (the HUD
 * packet, only while Nightmare Mode runs). Never launched here (no client), needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HellClient {
    private HellClient() {}

    private static volatile boolean on;

    public static boolean on() {
        return on;
    }

    public static void setOn(boolean value) {
        on = value;
    }

    /** The sky colour in Hell: the source tint scaled by how bright the sky would be (never fully black, so Hell reads red at night). */
    public static Vec3 tintSky(Vec3 original) {
        double brightness = Math.max(0.45, Math.max(original.x, Math.max(original.y, original.z)));
        float[] t = HellRules.SKY_TINT;
        return new Vec3(t[0] * brightness, t[1] * brightness, t[2] * brightness);
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        if (!on || e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        e.setRed(HellRules.FOG_RED);
        e.setGreen(HellRules.FOG_GREEN);
        e.setBlue(HellRules.FOG_BLUE);
    }

    @SubscribeEvent
    public static void fogDistance(ViewportEvent.RenderFog e) {
        if (!on || e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        if (e.getFarPlaneDistance() > HellRules.FOG_FAR) {
            e.setFarPlaneDistance(HellRules.FOG_FAR);
            e.setNearPlaneDistance(Math.min(e.getNearPlaneDistance(), HellRules.FOG_FAR * 0.25F));
            e.setCanceled(true);
        }
    }
}
