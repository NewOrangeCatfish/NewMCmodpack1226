package io.github.neworangecatfish.btcf.guide.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.guide.GuideBookItem;
import io.github.neworangecatfish.btcf.guide.GuideNetwork;
import io.github.neworangecatfish.btcf.guide.GuideSlot;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import io.github.neworangecatfish.btcf.mixin.RecipeBookComponentAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client side of the guide: the key (G, rebindable) that asks the server to open the book in the guide slot, opening a book on
 * the client, and the look of the guide slot left of the inventory (a small tab with a slot frame, drawn behind the slot).
 */
public final class GuideClient {
    private GuideClient() {}

    public static final KeyMapping OPEN_KEY = new KeyMapping("key.btcf.open_guide", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.btcf");

    /** Opens a book on this client. Our own books get our screen; another mod's book is opened by that item's own use. */
    public static void open(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof GuideBookItem g) {
            mc.setScreen(new GuideScreen(g.bookId()));
            return;
        }
        LocalPlayer p = mc.player;
        if (p == null) {
            return;
        }
        // Another mod's book (Tinkers' Construct, Mantle): its use() opens the screen from the held stack, so hold it for the call.
        int slot = p.getInventory().selected;
        ItemStack held = p.getInventory().getItem(slot);
        try {
            p.getInventory().setItem(slot, stack.copy());
            stack.getItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        } finally {
            p.getInventory().setItem(slot, held);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(OPEN_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeEvents {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            while (OPEN_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) {
                    GuideNetwork.sendRequest();
                }
            }
        }

        /** The key also works while the inventory screen is open (no game tick handles keys then). */
        @SubscribeEvent
        public static void inventoryKey(ScreenEvent.KeyPressed.Pre e) {
            if (e.getScreen() instanceof InventoryScreen screen && OPEN_KEY.matches(e.getKeyCode(), e.getScanCode()) && !typing(screen)) {
                GuideNetwork.sendRequest();
                e.setCanceled(true);
            }
        }

        /** True while a text box has the keyboard (the recipe book search): then G is a letter, not the guide key. */
        private static boolean typing(InventoryScreen screen) {
            if (screen.getFocused() instanceof EditBox box && box.isFocused()) {
                return true;
            }
            return screen.getRecipeBookComponent() instanceof RecipeBookComponentAccessor book && book.btcf$searchBox() != null && book.btcf$searchBox().isFocused();
        }

        /** The tab and frame behind the guide slot, drawn after the inventory background and before the slots. */
        @SubscribeEvent
        public static void slotBackground(ContainerScreenEvent.Render.Background e) {
            if (!(e.getContainerScreen() instanceof InventoryScreen screen)) {
                return;
            }
            GuiGraphics g = e.getGuiGraphics();
            int x = screen.getGuiLeft() + GuideSlot.X;
            int y = screen.getGuiTop() + GuideSlot.Y;
            // tab: black outline, grey body running 3 pixels into the panel so its left border disappears behind it
            g.fill(x - 6, y - 5, x + 25, y + 23, 0xFF000000); // same box as GuideSlot.overTab
            g.fill(x - 5, y - 4, x + 25, y + 22, 0xFFC6C6C6);
            // slot frame like a vanilla slot: dark top and left, white bottom and right, grey inside
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
            g.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
            g.fill(x, y, x + 17, y + 17, 0xFF8B8B8B);
        }

        /** A hint while the slot is empty and the mouse is over it. */
        @SubscribeEvent
        public static void slotHint(ScreenEvent.Render.Post e) {
            if (!(e.getScreen() instanceof InventoryScreen screen)) {
                return;
            }
            var hovered = screen.getSlotUnderMouse();
            if (hovered instanceof GuideSlot && !hovered.hasItem() && screen.getMenu().getCarried().isEmpty()) {
                e.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, Component.translatable("btcf.guide.slot_hint"), e.getMouseX(), e.getMouseY());
            }
        }
    }
}
