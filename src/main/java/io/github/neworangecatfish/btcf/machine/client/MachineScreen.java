package io.github.neworangecatfish.btcf.machine.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Screen for the millstone, hopper and block dispenser: the vanilla chest background with as many rows as needed; the dispenser uses BTW CE's own 4 by 4 background (CC BY 4.0, see CREDITS.md). */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation BTW_DISPENSER = new ResourceLocation("btcf", "textures/gui/block_dispenser.png");
    private final int rows;

    public MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.rows = menu.kind().rows();
        this.imageHeight = menu.kind().imageHeight();
        this.inventoryLabelY = menu.kind().btwLayout() ? menu.kind().inventoryY() - 10 : this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        if (menu.kind().btwLayout()) {
            graphics.blit(BTW_DISPENSER, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
            return;
        }
        graphics.blit(BACKGROUND, x, y, 0, 0, this.imageWidth, rows * 18 + 17);
        graphics.blit(BACKGROUND, x, y + rows * 18 + 17, 0, 126, this.imageWidth, 96);
    }
}
