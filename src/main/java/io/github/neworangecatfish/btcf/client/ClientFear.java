package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.FearRules;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode's fear on the player's own screen: the number (see {@link FearRules}), the darkened screen edges it draws in place of the
 * vanilla vignette, and the blink that covers the opening of the Underworld rift. The server only pushes (see BtcfNetwork.ClientCue).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFear {
    private ClientFear() {}

    private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");
    private static final float CLOSE = 0.85f;
    private static final float HOLD = 1.0f;
    private static final float OPEN = 0.9f;

    private static float fear;
    private static float darkness = 0.4f;
    private static long lastFrame;
    private static long blinkStart = -1;
    private static LocalPlayer owner;

    public static void floor(float level) {
        fear = Math.max(fear, level);
    }

    public static void add(float step, float cap) {
        fear = FearRules.add(fear, step, cap);
    }

    public static void blink() {
        blinkStart = System.nanoTime();
    }

    public static float fear() {
        return fear;
    }

    public static void reset() {
        fear = 0;
        darkness = 0.4f;
        blinkStart = -1;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (e.phase != TickEvent.Phase.END || player == null || mc.isPaused()) {
            return;
        }
        if (player != owner) { // a new body: after death, another world
            owner = player;
            fear = 0;
        }
        if (!StatusHud.nightmareOn()) {
            fear = 0;
            return;
        }
        if (player.tickCount % 2 != 0) {
            return;
        }
        Level level = player.level();
        BtcfPlayerData data = BtcfPlayerData.get(player);
        boolean gloom = data != null && data.levels[StatusCategory.GLOOM.ordinal()] > 0;
        long time = level.getDayTime() % 24000L;
        // as in the source: a dimension without days is night, except the End
        boolean night = level.dimensionType().hasFixedTime() ? level.dimension() != Level.END : time >= 12542 && time <= 23459;
        fear = FearRules.update(fear, StatusHud.bloodMoonOn(), level.dimension() == Level.OVERWORLD,
                player.getLightLevelDependentMagicValue(), player.getY(), gloom, night, player.getHealth(), player.getMaxHealth());
    }

    @SubscribeEvent
    public static void vignette(RenderGuiOverlayEvent.Pre e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.VIGNETTE.id())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !StatusHud.nightmareOn()) {
            return;
        }
        long now = System.nanoTime();
        float seconds = (now - lastFrame) * 1.0e-9f;
        lastFrame = now;
        if (!mc.isPaused()) {
            fear = FearRules.fade(fear);
        }
        // the red border warning is the vanilla vignette too: leave it alone while it shows
        if (!BtcfConfig.fearVignette() || !Minecraft.useFancyGraphics() || borderWarning(player)) {
            return;
        }
        e.setCanceled(true);
        float brightness = player.getLightLevelDependentMagicValue();
        float target = FearRules.vignetteTarget(fear, brightness, player.level().getGameTime());
        darkness = FearRules.smooth(darkness, target, fear, seconds);
        draw(e.getGuiGraphics(), darkness, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static boolean borderWarning(LocalPlayer player) {
        WorldBorder border = player.level().getWorldBorder();
        double moving = Math.min(border.getLerpSpeed() * border.getWarningTime() * 1000.0, Math.abs(border.getLerpTarget() - border.getSize()));
        return border.getDistanceToBorder(player) < Math.max(border.getWarningBlocks(), moving);
    }

    private static void draw(GuiGraphics g, float v, int width, int height) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        g.setColor(v, v, v, 1.0f);
        g.blit(VIGNETTE, 0, 0, -90, 0.0f, 0.0f, width, height, width, height);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
    }

    @SubscribeEvent
    public static void drawBlink(RenderGuiEvent.Post e) {
        if (blinkStart < 0) {
            return;
        }
        float t = (System.nanoTime() - blinkStart) * 1.0e-9f;
        float alpha;
        if (t < CLOSE) {
            alpha = smoother(t / CLOSE);
        } else if (t < CLOSE + HOLD) {
            alpha = 1;
        } else if (t < CLOSE + HOLD + OPEN) {
            alpha = 1 - smoother((t - CLOSE - HOLD) / OPEN);
        } else {
            blinkStart = -1;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int a = (int) (alpha * 255.0f);
        if (a > 3) {
            e.getGuiGraphics().fill(0, 0, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), a << 24);
        }
    }

    private static float smoother(float x) {
        float c = Math.max(0, Math.min(1, x));
        return c * c * c * (c * (c * 6 - 15) + 10);
    }
}
