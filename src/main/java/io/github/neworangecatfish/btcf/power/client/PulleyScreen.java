package io.github.neworangecatfish.btcf.power.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.power.PulleyBlockEntity;
import io.github.neworangecatfish.btcf.power.PulleyMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The pulley GUI. It borrows the hopper background (a 5 slot strip); only the first 4 slots are used. */
public class PulleyScreen extends AbstractContainerScreen<PulleyMenu> {
    private static final ResourceLocation BG = new ResourceLocation("minecraft", "textures/gui/container/hopper.png");

    public PulleyScreen(PulleyMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageHeight = 133;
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
        // The vanilla hopper picture has five slots and the pulley has four: paint them out with its plain grey, then draw four
        for (int left = 43; left < 133; left += 18) g.blit(BG, x + left, y + 19, 7, 19, 18, 18);
        for (int i = 0; i < PulleyBlockEntity.SLOTS; i++) g.blit(BG, x + PulleyMenu.FIRST_SLOT_X - 1 + i * 18, y + 19, 7, imageHeight - 25, 18, 18);
    }
}
