package io.github.neworangecatfish.btcf.nightmare.client;

import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.nightmare.CancerSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Cancer Mode's title screen and world list (Nightmare Mode 1.1.6, MIT, GuiMainMenuMixin and GuiSelectWorldMixin; new code). The
 * source's title pictures are collages of other people's images, so the words are drawn here as plain coloured text instead.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CancerMenuClient {
    private CancerMenuClient() {}

    private static final int[] WORD_COLOURS = {0xFF2020, 0x20FF20, 0xFFFF20, 0x20FF20};
    private static final String[] WORDS = {"better", "wolf", "then", "es"};

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (!BtcfConfig.cancerMenu()) {
            return;
        }
        if (event.getScreen() instanceof TitleScreen) {
            for (var child : event.getListenersList()) {
                if (child instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents t) {
                    if (t.getKey().equals("menu.singleplayer")) {
                        w.setMessage(Component.translatable("gui.btcf.cancer.singleplayer"));
                    } else if (t.getKey().equals("menu.multiplayer")) {
                        w.setMessage(Component.translatable("gui.btcf.cancer.multiplayer"));
                    }
                }
            }
        } else if (event.getScreen() instanceof SelectWorldScreen screen) {
            // left of the search box, above the list
            int width = Mth.clamp(screen.width / 2 - 108, 60, 106);
            Button worldgen = Button.builder(worldgenLabel(), b -> {
                CancerSession.intenseCorruption = !CancerSession.intenseCorruption;
                b.setMessage(worldgenLabel());
            }).bounds(4, 4, width, 20).tooltip(Tooltip.create(Component.translatable("gui.btcf.cancer.worldgen.tooltip"))).build();
            Button squids = Button.builder(squidLabel(), b -> {
                CancerSession.buffSquids();
                b.setMessage(squidLabel());
                b.setTooltip(squidTooltip());
            }).bounds(4, 26, width, 20).tooltip(squidTooltip()).build();
            event.addListener(worldgen);
            event.addListener(squids);
        }
    }

    private static Component worldgenLabel() {
        return Component.translatable("gui.btcf.cancer.worldgen", String.valueOf(CancerSession.intenseCorruption));
    }

    private static Component squidLabel() {
        return Component.translatable("gui.btcf.cancer.squids");
    }

    private static Tooltip squidTooltip() {
        int times = CancerSession.squidBuffs();
        return Tooltip.create(Component.translatable(times == 1 ? "gui.btcf.cancer.squids.once" : "gui.btcf.cancer.squids.times", times)
                .append("\n").append(Component.translatable("gui.btcf.cancer.squids.strength", String.valueOf(CancerSession.squidStrength()))));
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen) || !BtcfConfig.cancerMenu()) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        // "cancer mode" in big rainbow letters under the logo
        String title = "cancer mode";
        g.pose().pushPose();
        g.pose().translate(screen.width / 2.0F, 88.0F, 200.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-3.0F));
        g.pose().scale(3.0F, 3.0F, 1.0F);
        int x = -font.width(title) / 2;
        for (int i = 0; i < title.length(); i++) {
            String letter = title.substring(i, i + 1);
            g.drawString(font, letter, x, -4, Mth.hsvToRgb(i / (float) title.length(), 0.9F, 1.0F));
            x += font.width(letter);
        }
        g.pose().popPose();
        // "better wolf then es", tumbling down the left
        for (int i = 0; i < WORDS.length; i++) {
            g.pose().pushPose();
            g.pose().translate(screen.width / 2.0F - 175.0F - i * 8.0F, 22.0F + i * 17.0F, 200.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees(i % 2 == 0 ? -8.0F : 7.0F));
            g.pose().scale(1.8F, 1.8F, 1.0F);
            g.drawString(font, WORDS[i], 0, 0, WORD_COLOURS[i]);
            g.pose().popPose();
        }
    }
}
