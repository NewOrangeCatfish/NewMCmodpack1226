package io.github.neworangecatfish.btcf.machine.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenu;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Screen for the millstone, hopper and block dispenser: BTW CE backgrounds (CC BY 4.0, see CREDITS.md) with their own slot layouts. */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private final ResourceLocation background;

    public MachineScreen(MachineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.background = new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/" + menu.kind().texture() + ".png");
        this.imageHeight = menu.kind().imageHeight();
        this.inventoryLabelY = menu.kind().inventoryY() - 10;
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
        graphics.blit(background, x, y, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
        if (menu.kind() == MachineMenuKind.BLOCK_DISPENSER) {
            // BTW BlockDispenserGui: a 20 by 20 frame around the next slot to go out (BTW's picture of it is not used here)
            int next = menu.nextSlot();
            int fx = x + menu.kind().slotX(next) - 2;
            int fy = y + menu.kind().slotY(next) - 2;
            graphics.renderOutline(fx, fy, 20, 20, 0xFF3F5A3A);
            graphics.renderOutline(fx + 1, fy + 1, 18, 18, 0xFF8FCB7A);
        }
    }
}
