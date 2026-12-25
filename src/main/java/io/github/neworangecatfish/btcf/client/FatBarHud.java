package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.hud.FatBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws the body fat on the vanilla hunger bar as BTW does: a white outline round the drumsticks (see {@link FatBar}). The outline is
 * the game's own spare sprite on its icon sheet (the one BTW draws), taken from the player's resources, so no picture is shipped. It
 * is drawn right after the vanilla bar: the outlined background, then the drumstick's meat again on top of it.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FatBarHud {
    private FatBarHud() {}

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    /** Places on the vanilla icon sheet: the food row, its white outlined background, a full and a half drumstick. */
    private static final int V = 27;
    private static final int OUTLINE_U = 25;
    private static final int FULL_U = 52;
    private static final int HALF_U = 61;

    /** How high the right-hand HUD column was before the food bar; the bar adds 10 to it only when it is drawn. */
    private static int heightBeforeFood = -1;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeFood(RenderGuiOverlayEvent.Pre e) {
        if (e.getOverlay().id().equals(VanillaGuiOverlay.FOOD_LEVEL.id()) && Minecraft.getInstance().gui instanceof ForgeGui gui) {
            heightBeforeFood = gui.rightHeight;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterFood(RenderGuiOverlayEvent.Post e) {
        if (!e.getOverlay().id().equals(VanillaGuiOverlay.FOOD_LEVEL.id()) || !(Minecraft.getInstance().gui instanceof ForgeGui gui)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        // Not drawn while riding, in creative or with the HUD hidden: then there is no bar to outline.
        if (player == null || gui.rightHeight != heightBeforeFood + 10 || player.hasEffect(MobEffects.HUNGER)) {
            return;
        }
        draw(e.getGuiGraphics(), e.getWindow().getGuiScaledWidth() / 2 + 91,
                e.getWindow().getGuiScaledHeight() - heightBeforeFood, ClientFat.ownSteps(), player.getFoodData().getFoodLevel());
    }

    /** {@code right} and {@code top} are the vanilla bar's right edge and top; {@code food} is what that bar shows (0 to 20). */
    private static void draw(GuiGraphics g, int right, int top, int steps, int food) {
        RenderSystem.enableBlend();
        for (int i = 0; i < FatBar.DRUMSTICKS; i++) {
            int columns = FatBar.columns(steps, i);
            if (columns == 0) {
                break;
            }
            int x = right - i * 8 - FatBar.ICON_SIZE;
            int skip = FatBar.ICON_SIZE - columns;
            g.blit(ICONS, x + skip, top, OUTLINE_U + skip, V, columns, FatBar.ICON_SIZE);
            int half = i * 2 + 1;
            if (half < food) {
                g.blit(ICONS, x, top, FULL_U, V, FatBar.ICON_SIZE, FatBar.ICON_SIZE);
            } else if (half == food) {
                g.blit(ICONS, x, top, HALF_U, V, FatBar.ICON_SIZE, FatBar.ICON_SIZE);
            }
        }
        RenderSystem.disableBlend();
    }
}
