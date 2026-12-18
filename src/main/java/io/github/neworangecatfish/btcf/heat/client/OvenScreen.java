package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.menu.OvenMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Brick oven screen: furnace layout on the vanilla furnace texture, plus a bar for the stored fuel reserve. */
public class OvenScreen extends AbstractContainerScreen<OvenMenu> {
    private static final ResourceLocation BG = new ResourceLocation("textures/gui/container/furnace.png");

    public OvenScreen(OvenMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        g.blit(BG, x, y, 0, 0, imageWidth, imageHeight);
        int total = menu.total();
        if (total > 0 && menu.progress() > 0) {
            g.blit(BG, x + 79, y + 34, 176, 14, menu.progress() * 24 / total + 1, 16);
        }
        if (menu.lit()) g.blit(BG, x + 56, y + 36, 176, 0, 14, 14);
        // fuel reserve bar (own drawing): left of the flame
        int h = 40 * menu.fuel() / HeatMath.OVEN_MAX_FUEL;
        g.fill(x + 40, y + 20 + (40 - h), x + 46, y + 60, 0xFFE0701E);
    }
}
