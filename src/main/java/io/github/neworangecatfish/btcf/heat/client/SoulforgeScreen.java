package io.github.neworangecatfish.btcf.heat.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Soulforge screen. Texture: BTW CE `gui/soulforge.png` (CC BY 4.0, see CREDITS.md). Layout as in BTW. */
public class SoulforgeScreen extends AbstractContainerScreen<SoulforgeMenu> {
    private static final ResourceLocation BG = new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/soulforge.png");

    public SoulforgeScreen(SoulforgeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 184;
        titleLabelY = 4;
        inventoryLabelY = 92;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        g.blit(BG, (width - imageWidth) / 2, (height - imageHeight) / 2, 0, 0, imageWidth, imageHeight);
    }
}
