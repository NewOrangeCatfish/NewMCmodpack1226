package io.github.neworangecatfish.btcf.underworld.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The bar for what is left of the mind, over the left side of the hotbar, only in the Underworld. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SanityHud {
    private static final int WIDTH = 81;
    private static final int HEIGHT = 9;
    private static float share = 1.0F;

    private SanityHud() {
    }

    public static void apply(float value) {
        share = Mth.clamp(value, 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("sanity", SanityHud::render);
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.level().dimension() != UnderworldTravel.UNDERWORLD
                || !gui.shouldDrawSurvivalElements()) {
            return;
        }
        int x = width / 2 - 91;
        int y = height - gui.leftHeight;
        gui.leftHeight += HEIGHT + 2;
        // it shakes as the end of it comes near
        if (share < 0.25F) {
            double strength = (0.25 - share) / 0.25 * 2.0;
            long time = System.currentTimeMillis();
            x += (int) (Math.sin(time * 0.05) * strength);
            y += (int) (Math.cos(time * 0.07) * strength);
        }
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFF101018);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xFF262633);
        int filled = Math.round((WIDTH - 2) * share);
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + HEIGHT - 1, 0xFF000000 | colour(share));
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + 3, 0x50FFFFFF);
        }
    }

    /** Pale blue when whole, through violet to a pulsing red near the end (the source's colours). */
    private static int colour(float s) {
        float r;
        float g;
        float b;
        if (s > 0.75F) {
            r = 0.3F;
            g = 0.7F;
            b = 1.0F;
        } else if (s > 0.5F) {
            float p = (0.75F - s) / 0.25F;
            r = 0.3F + 0.5F * p;
            g = 0.7F + 0.2F * p;
            b = 1.0F;
        } else if (s > 0.25F) {
            float p = (0.5F - s) / 0.25F;
            r = 0.8F + 0.1F * p;
            g = 0.9F - 0.5F * p;
            b = 1.0F - 0.1F * p;
        } else {
            float p = Math.min((0.25F - s) / 0.25F, 1.0F);
            float pulse = (float) (Math.sin(System.currentTimeMillis() * 0.01) * 0.15 + 0.85);
            r = (0.9F + 0.1F * p) * pulse;
            g = (0.4F - 0.3F * p) * pulse;
            b = (0.9F - 0.6F * p) * pulse;
        }
        return (int) (Math.min(1.0F, r) * 255) << 16 | (int) (Math.min(1.0F, g) * 255) << 8 | (int) (Math.min(1.0F, b) * 255);
    }
}
