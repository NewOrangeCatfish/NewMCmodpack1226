package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Soulforge screen, drawn with plain rectangles (no texture file): panel, slot boxes for the 4x4 grid and the result. */
public class SoulforgeScreen extends AbstractContainerScreen<SoulforgeMenu> {
    public SoulforgeScreen(SoulforgeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageHeight = 180;
        inventoryLabelY = 86;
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
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF8B8B8B);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF373737);
        }
    }
}
