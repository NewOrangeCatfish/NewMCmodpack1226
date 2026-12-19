package io.github.neworangecatfish.btcf.placed;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The sounds BTW's block items make when they are crafted (AnvilBlockItem, MillstoneBlockItem and FreshPumpkinBlockItem,
 * read): an anvil clangs, a millstone cracks, carving a pumpkin squelches. BTW plays them once per craft click; here once
 * per crafted result on the server. Differences: BTW also plays the anvil sound for the anvil used as an ingredient, and an
 * anvil sound when it is placed (not done). (inferred, no way to hear it headless)
 */
public final class CraftedSounds {
    private CraftedSounds() {}

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide) {
            return;
        }
        Item out = e.getCrafting().getItem();
        var r = p.getRandom();
        if (out == Items.ANVIL) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, r.nextFloat() * 0.25F + 0.75F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "millstone"))) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 0.5F, r.nextFloat() * 0.25F + 1.25F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "carved_pumpkin")) || out == Items.CARVED_PUMPKIN) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.5F, (r.nextFloat() - r.nextFloat()) * 0.1F + 0.7F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "unfired_nether_brick"))) {
            // BTW UnfiredNetherBrickItem.onCraft: slime attack, 0.25 volume, pitch 0.7 plus or minus 0.1
            p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.25F, (r.nextFloat() - r.nextFloat()) * 0.1F + 0.7F);
        }
    }
}
