package io.github.neworangecatfish.btcf.guide;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Rules of the guide slot: which items fit (tag {@code btcf:guide_books}: our books plus Tinkers' Construct's, listed as optional
 * entries), the starter book handed out once at the first login, and the key press that asks the server which book to open.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class GuideRules {
    private GuideRules() {}

    public static final TagKey<Item> GUIDE_BOOKS = TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "guide_books"));

    public static boolean isGuideBook(ItemStack stack) {
        return !stack.isEmpty() && stack.is(GUIDE_BOOKS);
    }

    /** The book in the guide slot of this player, or EMPTY. */
    public static ItemStack slotBook(Player player) {
        BtcfPlayerData d = BtcfPlayerData.get(player);
        return d == null ? ItemStack.EMPTY : d.guideBook;
    }

    /**
     * Hands out the starter guide once: into the guide slot when it is empty, else into the inventory. Returns whether a book was
     * given. Not given when the config switch is off or the player already got one.
     */
    public static boolean giveStarterOnce(ServerPlayer player, boolean enabled) {
        BtcfPlayerData d = BtcfPlayerData.get(player);
        if (d == null || d.guideGiven || !enabled) {
            return false;
        }
        d.guideGiven = true;
        ItemStack book = new ItemStack(GuideItems.STARTER_GUIDE.get());
        if (d.guideBook.isEmpty()) {
            d.guideBook = book;
        } else if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        return true;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            giveStarterOnce(sp, BtcfConfig.giveStarterGuide());
        }
    }

    /** Server side of the key: finds the book and tells the client to open it. */
    public static void handleOpenRequest(ServerPlayer player) {
        ItemStack book = slotBook(player);
        if (book.isEmpty()) {
            player.displayClientMessage(Component.translatable("btcf.guide.empty_slot"), true);
            return;
        }
        GuideNetwork.sendOpen(player, book.copy());
    }
}
