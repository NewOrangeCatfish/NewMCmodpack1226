package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.hud.HudText;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.core.status.StatusEffectDef;
import io.github.neworangecatfish.btcf.core.status.StatusLadders;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The text block at the right end of the hotbar, as in BTW and Nightmare Mode: the Blood Moon countdown (red), the day or
 * night number, the game clock, then the status words of the four ladders (Hurt, Peckish, Dread, Plump...). Server data comes
 * from the status packet (levels) and the HUD packet (Nightmare Mode on, stage, Blood Moon). Needs a playtest for looks.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StatusHud {
    private StatusHud() {}

    private static volatile boolean nightmare;
    private static volatile int stage;
    private static volatile boolean bloodMoon;
    private static volatile int hardmodeDays;
    private static volatile int modes;

    private static volatile int playTicks;
    private static volatile long playTicksAt;

    /** The ticks this player has played, as the HUD packet last said (every 5 seconds). */
    public static void setPlayTicks(int ticks) {
        playTicks = ticks;
        var level = net.minecraft.client.Minecraft.getInstance().level;
        playTicksAt = level == null ? 0L : level.getGameTime();
    }

    /** Ticks played by now: the last count plus the game ticks since, at most 6 seconds' worth. */
    private static int playTicksNow(long gameTime) {
        return playTicks + (int) Math.max(0L, Math.min(120L, gameTime - playTicksAt));
    }

    /** Whether the server this client is on runs Nightmare Mode (synced by the HUD packet, so it works on remote servers). */
    public static boolean nightmareOn() {
        return nightmare;
    }

    /** Whether a Blood Moon is on (synced by the HUD packet). */
    public static boolean bloodMoonOn() {
        return nightmare && bloodMoon;
    }

    /** World stage 0 to 3 as synced by the HUD packet. */
    public static int stage() {
        return stage;
    }

    /** Days left before the hardmode begins (0 when none), synced by the HUD packet. */
    public static void setHardmodeDays(int days) {
        hardmodeDays = days;
    }

    /** The challenge modes the server runs (bits of ModeFlags), synced by the HUD packet; 0 when Nightmare Mode is off. */
    public static boolean meaOn() {
        return (modes & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MEA) != 0;
    }

    /** Whether the server runs Dark Stormy Night, synced by the HUD packet. */
    public static boolean darkStormy() {
        return (modes & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.DARK_STORMY_NIGHT) != 0;
    }

    /** Whether the server's Slime Rain event is on, synced by the HUD packet. */
    public static boolean slimeRainOn() {
        return (modes & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.SLIME_RAIN) != 0;
    }

    public static void setModes(int mask) {
        modes = mask;
    }

    public static void setNightmare(boolean on, int st, boolean blood) {
        nightmare = on;
        stage = st;
        io.github.neworangecatfish.btcf.core.nightmare.ClientStage.stage = st;
        bloodMoon = blood;
    }

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent e) {
        e.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "btcf_status_hud", StatusHud::render);
    }

    /** Status words for the levels, in the order health, hunger, gloom, fat; level 0 shows nothing. */
    public static List<String> statusWords(int[] levels) {
        List<String> out = new ArrayList<>();
        StatusCategory[] order = {StatusCategory.GLOOM, StatusCategory.HEALTH, StatusCategory.HUNGER, StatusCategory.FAT};
        for (StatusCategory cat : order) {
            StatusEffectDef def = StatusLadders.def(cat, levels[cat.ordinal()]);
            if (def != null) {
                out.add(Component.translatable(def.langKey()).getString());
            }
        }
        return out;
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        List<String> lines = new ArrayList<>();
        int redLines = 0;
        String hardmodeLine = io.github.neworangecatfish.btcf.core.hardmode.HardmodeRules.hudLine(hardmodeDays);
        if (BtcfConfig.showDateTimer() && hardmodeLine != null) {
            lines.add(hardmodeLine);
            redLines = 1;
        }
        if (BtcfConfig.showDateTimer() && mc.level != null) {
            long t = mc.level.getDayTime();
            boolean showBlood = HudText.showBloodMoon(nightmare, stage) && BtcfConfig.bloodMoonHelper();
            List<String> date = HudText.dateLines(t, showBlood, bloodMoon && showBlood, BtcfConfig.showRealTimer(),
                    playTicksNow(mc.level.getGameTime()));
            if (showBlood && date.size() > 0 && date.get(0).startsWith("Blood Moon")) {
                redLines++;
            }
            lines.addAll(date);
        }
        if (BtcfConfig.showConfigOnHud() && io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.challengeBits(modes) != 0) {
            lines.add(io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.text(modes));
        }
        if (BtcfConfig.showStatusWords()) {
            BtcfPlayerData d = BtcfPlayerData.get(player);
            if (d != null) {
                lines.addAll(statusWords(d.levels));
            }
        }
        if (lines.isEmpty()) {
            return;
        }
        var font = mc.font;
        int right = width / 2 + 91;
        int lineHeight = 10;
        // The food overlay already ran and added its 10 pixel row to rightHeight, so the hunger row starts 10 pixels below it.
        // Playtest 2: the old "height - rightHeight" left one empty row between the text and the hunger bar.
        int bottom = height - gui.rightHeight + (gui.rightHeight > 39 ? 10 : 0);
        int y = bottom - lines.size() * lineHeight + 1;
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            int color = i < redLines ? 0xFF5555 : 0xFFFFFF;
            g.drawString(font, s, right - font.width(s), y + i * lineHeight, color, true);
        }
        gui.rightHeight += lines.size() * lineHeight;
    }
}
