package io.github.neworangecatfish.btcf.gui.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.gui.GuiRegistry;
import io.github.neworangecatfish.btcf.gui.HamperMenu;
import io.github.neworangecatfish.btcf.gui.RenameMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.protocol.game.ServerboundLockDifficultyPacket;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side of the BTW screens: hamper, anvil crafting grid and rename. Backgrounds are BTW CE art (CC BY 4.0, CREDITS.md). */
public final class GuiClient {
    private GuiClient() {}

    /** The vanilla crafting table picture (Mojang file, used by name, never stored here): BTW CE's anvil screen is the same 3 by 3 grid. */
    private static final ResourceLocation ANVIL_BG = new ResourceLocation("minecraft", "textures/gui/container/crafting_table.png");

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/" + name + ".png");
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void clientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                MenuScreens.register(GuiRegistry.HAMPER_MENU.get(), HamperScreen::new);
                MenuScreens.register(GuiRegistry.RENAME_MENU.get(), RenameScreen::new);
            });
        }
    }

    /** The anvil crafting menu is a vanilla CraftingMenu, told apart by its title: swap the vanilla screen for BTW's picture. */
    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, value = Dist.CLIENT)
    public static final class Swap {
        @SubscribeEvent
        public static void opening(ScreenEvent.Opening event) {
            if (event.getNewScreen() instanceof CraftingScreen cs && cs.getTitle().getContents() instanceof TranslatableContents t
                    && GuiRegistry.ANVIL_TITLE_KEY.equals(t.getKey()) && Minecraft.getInstance().player != null) {
                event.setNewScreen(new AnvilCraftingScreen(cs.getMenu(), Minecraft.getInstance().player.getInventory(), cs.getTitle()));
            }
            // BTW LockGui: the lock button's yes/no screen says "Lock difficulty?" with BTW's warning. Yes sends the vanilla lock packet.
            if (event.getNewScreen() instanceof ConfirmScreen cs && cs.getTitle().getContents() instanceof TranslatableContents t
                    && "difficulty.lock.title".equals(t.getKey())) {
                Minecraft mc = Minecraft.getInstance();
                net.minecraft.client.gui.screens.Screen parent = mc.screen;
                event.setNewScreen(new ConfirmScreen(yes -> {
                    if (yes && mc.getConnection() != null) {
                        mc.getConnection().send(new ServerboundLockDifficultyPacket(true));
                    }
                    mc.setScreen(parent);
                }, Component.translatable("options.lock_difficulty"), Component.translatable("options.lock_difficulty.warning")));
            }
        }
    }

    /**
     * BTW CraftingGuiWorkbench.drawSecondaryOutputIndicator: a green "+" with a black outline 24 right and 5 below the result slot
     * when the recipe in the grid hands extra items back. Drawn on every 3 by 3 crafting screen (table, work stump, anvil).
     */
    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, value = Dist.CLIENT)
    public static final class Indicator {
        private static String lastKey = "";
        private static boolean lastShow;

        @SubscribeEvent
        public static void render(ScreenEvent.Render.Post event) {
            if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !(screen.getMenu() instanceof CraftingMenu menu)
                    || Minecraft.getInstance().level == null) {
                return;
            }
            // slot 0 (the result) is part of the key: the server sends it after the grid change, and a key of the grid alone
            // would remember "no result" and never show the "+"
            var key = new StringBuilder().append(menu.getSlot(0).getItem().getItem()).append(';');
            for (int i = 1; i <= 9; i++) {
                key.append(menu.getSlot(i).getItem().getItem()).append(menu.getSlot(i).getItem().getCount()).append(',');
            }
            if (!key.toString().equals(lastKey)) {
                lastKey = key.toString();
                var grid = new net.minecraft.world.inventory.TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, -1) {
                    @Override
                    public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                        return net.minecraft.world.item.ItemStack.EMPTY;
                    }

                    @Override
                    public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                        return true;
                    }
                }, 3, 3);
                for (int i = 0; i < 9; i++) {
                    grid.setItem(i, menu.getSlot(i + 1).getItem().copy());
                }
                lastShow = !menu.getSlot(0).getItem().isEmpty()
                        && !io.github.neworangecatfish.btcf.recipe.SecondaryOutputs.forGrid(Minecraft.getInstance().level, grid).isEmpty();
            }
            if (lastShow) {
                var g = event.getGuiGraphics();
                var font = Minecraft.getInstance().font;
                var slot = menu.getSlot(0);
                int x = screen.getGuiLeft() + slot.x + 24;
                int y = screen.getGuiTop() + slot.y + 5;
                g.pose().pushPose();
                g.pose().translate(0, 0, 300);
                g.drawString(font, "+", x + 1, y, 0, false);
                g.drawString(font, "+", x - 1, y, 0, false);
                g.drawString(font, "+", x, y + 1, 0, false);
                g.drawString(font, "+", x, y - 1, 0, false);
                g.drawString(font, "+", x, y, 8453920, false);
                g.pose().popPose();
            }
        }
    }

    /** BTW HamperGui: picture 176 by 167, title centred at y 6, inventory label 96 above the bottom plus 2. */
    static class HamperScreen extends AbstractContainerScreen<HamperMenu> {
        HamperScreen(HamperMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            this.imageHeight = 167;
            this.inventoryLabelY = 167 - 96 + 2;
            this.titleLabelY = 6;
        }

        @Override
        protected void init() {
            super.init();
            this.titleLabelX = (imageWidth - font.width(title)) / 2;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            renderBackground(g);
            super.render(g, mouseX, mouseY, partial);
            renderTooltip(g, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.blit(tex("hamper"), (width - imageWidth) / 2, (height - imageHeight) / 2, 0, 0, imageWidth, imageHeight, 256, 256);
        }
    }

    /** BTW CraftingGuiAnvil: the crafting table layout on BTW's anvil picture, title at x 28. */
    static class AnvilCraftingScreen extends AbstractContainerScreen<CraftingMenu> {
        AnvilCraftingScreen(CraftingMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            this.titleLabelX = 28;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            renderBackground(g);
            super.render(g, mouseX, mouseY, partial);
            renderTooltip(g, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            g.blit(ANVIL_BG, (width - imageWidth) / 2, (height - imageHeight) / 2, 0, 0, imageWidth, imageHeight, 256, 256);
        }
    }

    /** BTW RenameItemGui: the vanilla anvil picture with a text field at (62, 24); no cost line. */
    static class RenameScreen extends AbstractContainerScreen<RenameMenu> {
        private static final ResourceLocation ANVIL = new ResourceLocation("textures/gui/container/anvil.png");
        private EditBox field;

        RenameScreen(RenameMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            this.titleLabelX = 60;
        }

        @Override
        protected void init() {
            super.init();
            int x = (width - imageWidth) / 2;
            int y = (height - imageHeight) / 2;
            field = new EditBox(font, x + 62, y + 24, 103, 12, Component.translatable(GuiRegistry.RENAME_TITLE_KEY));
            field.setCanLoseFocus(false);
            field.setTextColor(-1);
            field.setTextColorUneditable(-1);
            field.setBordered(false);
            field.setMaxLength(RenameMenu.MAX_NAME);
            field.setResponder(text -> {
                if (menu.setName(text)) {
                    GuiRegistry.CHANNEL.sendToServer(new GuiRegistry.RenameMessage(text));
                }
            });
            addWidget(field);
            setInitialFocus(field);
        }

        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (key == 256) {
                minecraft.player.closeContainer();
            }
            return field.keyPressed(key, scan, mods) || field.canConsumeInput() || super.keyPressed(key, scan, mods);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            renderBackground(g);
            super.render(g, mouseX, mouseY, partial);
            RenderSystem.disableBlend();
            field.render(g, mouseX, mouseY, partial);
            renderTooltip(g, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
            int x = (width - imageWidth) / 2;
            int y = (height - imageHeight) / 2;
            g.blit(ANVIL, x, y, 0, 0, imageWidth, imageHeight);
            g.blit(ANVIL, x + 59, y + 20, 0, imageHeight + (menu.getSlot(0).hasItem() ? 0 : 16), 110, 16);
            if ((menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem()) && !menu.getSlot(2).hasItem()) {
                g.blit(ANVIL, x + 99, y + 45, imageWidth, 0, 28, 21);
            }
        }
    }
}
