package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sounds BTW items make when they are crafted or used in a craft (read): a chisel splits stone (anvil land, high
 * pitch) and an iron chisel that runs out breaks; cured food fizzes (CuredFoodItem.onCraft); a baited fishing rod
 * squelches (FishingRodItemBaited.onCraft). BTW plays them once per craft click; here once per crafted result, on the
 * server. (inferred: not heard)
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CraftingExtras {
    private CraftingExtras() {}

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide) return;
        var r = p.getRandom();
        var pos = p.blockPosition();
        if (isCured(e.getCrafting())) {
            p.level().playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 2.5F + (r.nextFloat() - r.nextFloat()) * 0.2F);
        }
        if (e.getCrafting().is(BtcfItems.get("baited_fishing_rod"))) {
            p.level().playSound(null, pos, SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.25F, (r.nextFloat() - r.nextFloat()) * 0.1F + 0.7F);
        }
        if (e.getInventory() instanceof CraftingContainer grid) {
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack s = grid.getItem(i);
                if (s.getItem() instanceof ChiselItem c && c.harvestLevel() >= 2) {
                    p.level().playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5F, r.nextFloat() * 0.25F + 1.75F);
                    if (c.harvestLevel() == 2 && s.getDamageValue() + 1 >= s.getMaxDamage()) {
                        p.level().playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F + r.nextFloat() * 0.4F);
                    }
                    break;
                }
            }
        }
    }

    private static boolean isCured(ItemStack s) {
        return s.is(BtcfItems.get("cured_meat"));
    }
}
