package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW: using an enchanted book tells the player "The language of this text is unfamiliar to you" (read: the patched
 * EnchantedBookItem.onItemRightClick sends the chat line `item.enchantedBook.languageUnfamiliar`; the real way to enchant is
 * the infernal enchanter and arcane scrolls). The book itself is unchanged.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EnchantedBookMessage {
    private EnchantedBookMessage() {}

    public static boolean applies(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK);
    }

    /** Says the line to the player. Returns true when the stack is an enchanted book. */
    public static boolean notify(Player player, ItemStack stack) {
        if (!applies(stack)) {
            return false;
        }
        player.displayClientMessage(Component.translatable("item.btcf.enchanted_book.languageUnfamiliar"), false);
        return true;
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide) {
            notify(event.getEntity(), event.getItemStack());
        }
    }
}
