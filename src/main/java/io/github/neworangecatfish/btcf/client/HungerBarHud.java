package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.core.hud.HungerBar;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * BTW's hunger bar, drawn in place of the vanilla one (see {@code ForgeGuiFoodMixin}): food in 60 steps and body fat as a white outline
 * (see {@link HungerBar}). All pictures are the game's own, from the player's icon sheet, the white outline being the spare sprite BTW
 * uses, so none is shipped. As in BTW the bar jitters while there is a hunger status, and twitches just after effort.
 */
public final class HungerBarHud {
    private HungerBarHud() {}

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    /** Places on the vanilla icon sheet: the food row, the empty drumstick (black or white outline), the full one. */
    private static final int V = 27;
    private static final int EMPTY_U = 16;
    private static final int FAT_U = 25;
    private static final int FULL_U = 52;
    /** The food poisoning (Hunger effect) versions of the empty and full drumstick. */
    private static final int POISONED_EMPTY_U = 133;
    private static final int POISONED_FULL_U = 88;

    private static final RandomSource RANDOM = RandomSource.create();

    /** How many client ticks the bar twitches after effort (BTW counts 20 frames). */
    private static final int SHAKE_TICKS = 7;
    private static boolean effort;
    private static int shakeUntil;

    /** The player just exerted themself (BTW InGameHud.drawFoodOverlay): the bar twitches by a pixel for a moment. */
    public static void effort() {
        effort = true;
    }

    public static void render(ForgeGui gui, int width, int height, GuiGraphics g) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int right = width / 2 + 91;
        int top = height - gui.rightHeight;
        gui.rightHeight += 10;
        // until the server has spoken, what the vanilla packets say: half drumsticks
        int points = ClientFat.ownFood() >= 0 ? ClientFat.ownFood() : player.getFoodData().getFoodLevel() * 3;
        boolean poisoned = player.hasEffect(MobEffects.HUNGER);
        int fat = poisoned ? 0 : ClientFat.ownSteps();
        BtcfPlayerData data = BtcfPlayerData.get(player);
        boolean jitter = data != null && data.levels[StatusCategory.HUNGER.ordinal()] > 0 && gui.getGuiTicks() % (points * 5 + 1) == 0;
        if (effort) {
            effort = false;
            shakeUntil = gui.getGuiTicks() + SHAKE_TICKS;
        }
        boolean shake = shakeUntil - gui.getGuiTicks() > 0 && shakeUntil - gui.getGuiTicks() <= SHAKE_TICKS;
        RANDOM.setSeed(gui.getGuiTicks() * 312871L);
        RenderSystem.enableBlend();
        for (int i = 0; i < HungerBar.DRUMSTICKS; i++) {
            int x = right - i * 8 - HungerBar.ICON_SIZE;
            int y = jitter ? top + RANDOM.nextInt(3) - 1 : shake ? top + (RANDOM.nextInt(2) == 0 ? -1 : 1) : top;
            fromRight(g, x, y, poisoned ? POISONED_EMPTY_U : EMPTY_U, HungerBar.ICON_SIZE);
            fromRight(g, x, y, FAT_U, HungerBar.fatColumns(fat, i));
            fromRight(g, x, y, poisoned ? POISONED_FULL_U : FULL_U, HungerBar.foodColumns(points, i));
        }
        RenderSystem.disableBlend();
    }

    /** The rightmost {@code columns} pixel columns of the drumstick picture at {@code u}, at the drumstick whose left edge is {@code x}. */
    private static void fromRight(GuiGraphics g, int x, int y, int u, int columns) {
        if (columns > 0) {
            int skip = HungerBar.ICON_SIZE - columns;
            g.blit(ICONS, x + skip, y, u + skip, V, columns, HungerBar.ICON_SIZE);
        }
    }
}
