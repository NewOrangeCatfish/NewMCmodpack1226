package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.menu.VesselMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Cauldron and crucible screen. Texture: BTW CE `gui/cooking_vessel.png` (CC BY 4.0, see CREDITS.md). Layout as in BTW. */
public class VesselScreen extends AbstractContainerScreen<VesselMenu> {
    private static final ResourceLocation BG = new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/cooking_vessel.png");

    public VesselScreen(VesselMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 193;
        titleLabelX = 66;
        titleLabelY = 6;
        inventoryLabelY = imageHeight - 96 + 2;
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
        int progress = menu.cookProgress();
        if (progress > 0) {
            int h = progress * 12 / 1000;
            g.blit(BG, x + 81, y + 19 + 12 - h, 176, 12 - h, 14, h + 2);
        }
    }
}
