package io.github.neworangecatfish.btcf.fishing;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW baits a rod on use: using a fishing rod with bait on the hotbar (and no line out) takes one bait and turns the rod
 * into a baited rod, instead of casting. Behaviour of BTW CE 3.1.1's patched FishingRodItem (CC BY 4.0, specification).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class InstantBaiting {
    private InstantBaiting() {}

    public static final TagKey<Item> BAIT = TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, "fishing_bait"));

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        Player player = e.getEntity();
        ItemStack rod = e.getItemStack();
        if (!rod.is(Items.FISHING_ROD) || player.fishing != null) return;
        int slot = baitSlot(player);
        if (slot < 0) return;
        // Both sides cancel the cast; only the server changes the inventory.
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        if (!(player instanceof ServerPlayer sp)) return;
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.5F,
                0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        ItemStack baited = new ItemStack(BtcfItems.get("baited_fishing_rod"));
        if (rod.hasTag()) baited.setTag(rod.getTag().copy());
        player.getInventory().removeItem(slot, 1);
        player.setItemInHand(e.getHand(), baited);
        BtcfAdvancementApi.fire(sp, "bait_fishing_rod");
    }

    /** The first hotbar slot holding bait, or -1. */
    private static int baitSlot(Player player) {
        for (int i = 0; i < 9; i++) {
            if (player.getInventory().getItem(i).is(BAIT)) return i;
        }
        return -1;
    }
}
