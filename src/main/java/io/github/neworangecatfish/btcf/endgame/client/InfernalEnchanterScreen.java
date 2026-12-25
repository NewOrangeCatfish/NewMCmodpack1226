package io.github.neworangecatfish.btcf.endgame.client;

import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Infernal enchanter screen, drawn with plain rectangles: two slots on the left, five power buttons on the right. */
public class InfernalEnchanterScreen extends AbstractContainerScreen<InfernalEnchanterMenu> {
    private static final int BTN_X = 60, BTN_Y = 25, BTN_W = 108, BTN_H = 16, BTN_STEP = 18;

    public InfernalEnchanterScreen(InfernalEnchanterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 211;
        inventoryLabelY = 117;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B1A33);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF6B4A7A);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF1A0F20);
        }
        for (int i = 0; i < 5; i++) {
            int cost = menu.costOf(i);
            int bx = x + BTN_X, by = y + BTN_Y + i * BTN_STEP;
            boolean ok = cost > 0 && cost <= menu.bookshelves() && (minecraft.player.experienceLevel >= cost || minecraft.player.getAbilities().instabuild);
            boolean hover = mx >= bx && mx < bx + BTN_W && my >= by && my < by + BTN_H;
            g.fill(bx, by, bx + BTN_W, by + BTN_H, cost <= 0 ? 0xFF3A2A44 : ok ? (hover ? 0xFF9A5ACF : 0xFF7A3AAF) : 0xFF5A2A2A);
            if (cost > 0) g.drawString(font, Component.translatable("container.btcf.infernal_enchanter.button", i + 1, cost), bx + 4, by + 4, ok ? 0xFFE0FF : 0xFF8080, false);
        }
        g.drawString(font, Component.translatable("container.btcf.infernal_enchanter.bookshelves", menu.bookshelves()), x + BTN_X, y + 15, 0xC0A0D0, false);
    }

    /** The panel is dark, so the vanilla grey labels would be unreadable on it. */
    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, titleLabelX, titleLabelY, 0xE0C8F0, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xE0C8F0, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < 5; i++) {
            int bx = leftPos + BTN_X, by = topPos + BTN_Y + i * BTN_STEP;
            if (menu.costOf(i) > 0 && mx >= bx && mx < bx + BTN_W && my >= by && my < by + BTN_H) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
