package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.heat.menu.VesselMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Cauldron and crucible screen: three chest rows. The background is the vanilla chest texture, loaded at run time. */
public class VesselScreen extends AbstractContainerScreen<VesselMenu> {
    private static final ResourceLocation BG = new ResourceLocation("textures/gui/container/generic_54.png");

    public VesselScreen(VesselMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageHeight = 114 + VesselMenu.ROWS * 18;
        inventoryLabelY = imageHeight - 94;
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
        g.blit(BG, x, y, 0, 0, imageWidth, VesselMenu.ROWS * 18 + 17);
        g.blit(BG, x, y + VesselMenu.ROWS * 18 + 17, 0, 126, imageWidth, 96);
    }
}
