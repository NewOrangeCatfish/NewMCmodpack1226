package io.github.neworangecatfish.btcf.power.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.power.PulleyMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The pulley GUI, laid out as BTW CE's PulleyGui: four rope slots in a square and a gear that shows mechanical power. */
public class PulleyScreen extends AbstractContainerScreen<PulleyMenu> {
    private static final ResourceLocation BG = new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/pulley.png");

    public PulleyScreen(PulleyMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageHeight = 174;
        this.titleLabelX = 75;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        super.render(g, mx, my, partial);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        g.blit(BG, x, y, 0, 0, imageWidth, imageHeight);
        if (menu.powered()) g.blit(BG, x + 80, y + 18, 176, 0, 14, 14);
    }
}
