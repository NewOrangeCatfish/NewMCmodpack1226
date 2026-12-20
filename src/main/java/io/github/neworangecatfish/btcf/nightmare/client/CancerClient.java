package io.github.neworangecatfish.btcf.nightmare.client;

import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.CancerRules;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/**
 * Client side of the challenge Cancer Mode (the add-on's April Fools patch, read from Nightmare Mode 1.1.6 by elmi2305, MIT; new code):
 * the fog follows a rainbow through the day, and mobs and players are drawn bent, flipped and wobbling, one effect for 100 to 300 ticks
 * at a time (client config {@code cancer-warped-rendering}). The server tells the client whether Cancer Mode is on. Never launched here
 * (no client), needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CancerClient {
    private CancerClient() {}

    private static final Random RANDOM = new Random();
    private static long lastChange;
    private static int activeEffect = -1;
    private static int threshold = 100;

    public static boolean on() {
        return io.github.neworangecatfish.btcf.nightmare.CancerMode.clientOn;
    }

    public static void setOn(boolean value) {
        io.github.neworangecatfish.btcf.nightmare.CancerMode.clientOn = value;
    }

    /** RGB (0 to 1) of the rainbow at the given time of day, full saturation and brightness. */
    public static float[] rainbow(long dayTime) {
        int rgb = Mth.hsvToRgb(CancerRules.rainbowHue(dayTime), 1.0F, 1.0F);
        return new float[] {((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F};
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor e) {
        var level = Minecraft.getInstance().level;
        if (!on() || level == null) {
            return;
        }
        float[] c = rainbow(level.getDayTime());
        e.setRed(c[0]);
        e.setGreen(c[1]);
        e.setBlue(c[2]);
    }

    @SubscribeEvent
    public static void warp(RenderLivingEvent.Pre<?, ?> e) {
        var level = Minecraft.getInstance().level;
        if (!on() || level == null || !BtcfConfig.cancerWarpedRendering()) {
            return;
        }
        long t = level.getGameTime();
        if (t - lastChange > threshold) {
            activeEffect = RANDOM.nextInt(30);
            lastChange = t;
            threshold = CancerRules.warpThreshold(RANDOM.nextInt(200));
        }
        var s = e.getPoseStack();
        float tt = (float) t + e.getPartialTick();
        switch (activeEffect) {
            case 0 -> {
                s.scale(1.2F, 1.2F, 1.0F);
                s.mulPose(Axis.XP.rotationDegrees(10));
            }
            case 1 -> s.scale(1 + (float) (Math.random() * 0.5 - 0.25), 1 + (float) (Math.random() * 0.5 - 0.25), 1.0F);
            case 2 -> s.mulPose(Axis.ZP.rotationDegrees((t % 180) / 2.0F));
            case 3 -> s.scale(1.0F, -1.0F, 1.0F);
            case 4 -> s.scale(-0.5F, -1.0F, 0.5F);
            case 5 -> s.scale(1 + 0.1F * Mth.sin(tt * 0.1F), 1 + 0.1F * Mth.cos(tt * 0.1F), 1.0F);
            case 6 -> s.mulPose(Axis.ZP.rotationDegrees(t % 360));
            case 7 -> s.scale(1 + 0.2F * Mth.sin(tt * 0.05F), 1 + 0.2F * Mth.cos(tt * 0.05F), 1.0F);
            case 8 -> s.translate(Math.random() * 0.2 - 0.1, Math.random() * 0.2 - 0.1, 0.0);
            case 9 -> {
                float pulse = 1 + 0.3F * Mth.sin(tt * 0.1F);
                s.scale(pulse, pulse, 1.0F);
            }
            case 10 -> s.scale(1.0F, 1.0F, -1.0F);
            case 11 -> s.translate(0.0, (t % 20 < 10) ? 0.05 : -0.05, 0.0);
            case 12 -> s.mulPose(Axis.ZP.rotationDegrees(5 * Mth.sin(tt * 0.1F)));
            case 13 -> {
                float tornado = 1 + 0.2F * Mth.sin(tt * 0.2F);
                s.scale(tornado, tornado, 1.0F);
                s.mulPose(Axis.ZP.rotationDegrees(t % 360));
            }
            case 14 -> s.scale(1 + 0.5F * Mth.sin(tt * 0.1F), 1 - 0.5F * Mth.sin(tt * 0.1F), 1.0F);
            case 15 -> s.translate(Mth.sin(tt * 0.1F) * 0.01, Mth.cos(tt * 0.1F) * 0.01, 0.0);
            case 16 -> s.scale(1.0F, Math.max(0.1F, 1 - (t % 200) / 200.0F), 1.0F);
            case 17 -> {
                float zoom = 1 + 0.5F * Mth.sin(tt * 0.5F);
                s.scale(zoom, zoom, 1.0F);
            }
            default -> { }
        }
    }
}
