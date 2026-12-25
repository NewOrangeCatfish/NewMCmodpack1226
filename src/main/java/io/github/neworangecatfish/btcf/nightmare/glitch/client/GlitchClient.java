package io.github.neworangecatfish.btcf.nightmare.glitch.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchEffect;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/**
 * Client side of the Glitch Creeper scare (idea from Nightmare Mode 1.1.6 by elmi2305, MIT; new code). Draws a garbled screen and
 * then a fake "Connection Lost" panel that fades out by itself, with a buzzing sound. It is only a picture drawn over the game:
 * nothing is disconnected and the player keeps control. Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, value = Dist.CLIENT)
public final class GlitchClient {
    private GlitchClient() {}

    private static int age = -1;
    private static int seed;

    /** Called by the packet. */
    public static void start(int newSeed) {
        seed = newSeed;
        age = 0;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ENDERMAN_SCREAM, 0.5F, 0.6F));
    }

    public static boolean active() {
        return GlitchEffect.phase(age) != GlitchEffect.Phase.DONE;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || age < 0) {
            return;
        }
        age++;
        if (GlitchEffect.phase(age) == GlitchEffect.Phase.DONE) {
            age = -1;
            return;
        }
        Random r = new Random(seed * 31L + age);
        if (GlitchEffect.phase(age) == GlitchEffect.Phase.GARBLE && r.nextInt(3) == 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), 0.5F + r.nextFloat() * 1.5F, 0.5F));
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Overlay {
        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("glitch_creeper_scare", (gui, g, partial, w, h) -> {
                if (active()) {
                    draw(g, gui.getFont(), w, h, age, seed);
                }
            });
        }
    }

    static void draw(GuiGraphics g, Font font, int w, int h, int age, int seed) {
        Random r = new Random(seed * 31L + age);
        switch (GlitchEffect.phase(age)) {
            case GARBLE -> garble(g, font, w, h, r);
            case FAKE_DISCONNECT, FADE -> panel(g, font, w, h, GlitchEffect.panelAlpha(age), seed);
            default -> {
            }
        }
    }

    private static void garble(GuiGraphics g, Font font, int w, int h, Random r) {
        for (int i = 0; i < 18; i++) {
            int y = r.nextInt(Math.max(1, h));
            int bandHeight = 1 + r.nextInt(Math.max(2, h / 12));
            int x = r.nextInt(Math.max(1, w / 2));
            int color = (0x50 + r.nextInt(0x60)) << 24 | r.nextInt(0x1000000);
            g.fill(x, y, x + w / 4 + r.nextInt(Math.max(1, w / 2)), y + bandHeight, color);
        }
        for (int i = 0; i < 10; i++) {
            g.drawString(font, GlitchText.garbage(r, 8 + r.nextInt(24)), r.nextInt(Math.max(1, w - 40)), r.nextInt(Math.max(1, h - 10)), 0xFF000000 | r.nextInt(0x1000000), false);
        }
        if (r.nextInt(4) == 0) {
            g.fill(0, 0, w, h, 0x40000000 | r.nextInt(0x1000000));
        }
    }

    private static void panel(GuiGraphics g, Font font, int w, int h, float alpha, int seed) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 240)));
        if (a == 0) {
            return;
        }
        g.fill(0, 0, w, h, a << 24 | 0x101010);
        int textAlpha = Math.max(0x04, a) << 24;
        Random r = new Random(seed);
        g.drawCenteredString(font, Component.translatable("btcf.glitch.title"), w / 2, h / 2 - 50, textAlpha | 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("btcf.glitch.reason"), w / 2, h / 2 - 35, textAlpha | 0xFF5555);
        g.drawWordWrap(font, FormattedText.of(GlitchText.garbage(r, 240)), w / 2 - 150, h / 2 - 20, 300, textAlpha | 0xAAAAAA);
        int bx = w / 2 - 100;
        int by = h / 2 + 40;
        g.fill(bx, by, bx + 200, by + 20, a << 24 | 0x404040);
        g.drawCenteredString(font, Component.translatable("btcf.glitch.button"), w / 2, by + 6, textAlpha | 0xFFFFFF);
    }
}
