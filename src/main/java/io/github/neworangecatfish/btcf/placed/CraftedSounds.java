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

    private static final java.util.Map<java.util.UUID, Long> FIZZ_TICK = new java.util.concurrent.ConcurrentHashMap<>();

    /** True the first time a player crafts cured meat in a game tick (BTW plays the fizz when timesCraftedThisTick is 0). */
    static boolean fizzDue(java.util.UUID player, long gameTime) {
        Long last = FIZZ_TICK.put(player, gameTime);
        return last == null || last != gameTime;
    }

    private static final java.util.Map<java.util.UUID, Long> OYSTER_TICK = new java.util.concurrent.ConcurrentHashMap<>();

    /** True the first time a player uses creeper oysters in a craft in a game tick (BTW onUsedInCrafting: timesCraftedThisTick is 0). */
    public static boolean oysterSoundDue(java.util.UUID player, long gameTime) {
        Long last = OYSTER_TICK.put(player, gameTime);
        return last == null || last != gameTime;
    }

    /** True when the crafting grid holds creeper oysters. */
    public static boolean usesOysters(net.minecraft.world.Container grid) {
        Item oysters = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "creeper_oysters"));
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (grid.getItem(i).getItem() == oysters) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        Player p = e.getEntity();
        if (p.level().isClientSide) {
            return;
        }
        if (usesOysters(e.getInventory()) && oysterSoundDue(p.getUUID(), p.level().getGameTime())) {
            // BTW CreeperOysterItem.onUsedInCrafting: slime attack, 0.5 volume, pitch 0.7 plus or minus 0.1
            var rr = p.getRandom();
            p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.5F, (rr.nextFloat() - rr.nextFloat()) * 0.1F + 0.7F);
        }
        Item out = e.getCrafting().getItem();
        var r = p.getRandom();
        if (out == Items.ANVIL) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, r.nextFloat() * 0.25F + 0.75F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "millstone"))) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_BREAK, SoundSource.PLAYERS, 0.5F, r.nextFloat() * 0.25F + 1.25F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "carved_pumpkin")) || out == Items.CARVED_PUMPKIN) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.5F, (r.nextFloat() - r.nextFloat()) * 0.1F + 0.7F);
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "cured_meat"))) {
            // BTW CuredFoodItem.onCraft: the fizz of curing, once per craft tick (shift-clicking a stack plays it once), volume 0.25, pitch 2.5 plus or minus 0.2
            if (fizzDue(p.getUUID(), p.level().getGameTime())) {
                p.level().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 2.5F + (r.nextFloat() - r.nextFloat()) * 0.2F);
            }
        } else if (out == ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "unfired_nether_brick"))) {
            // BTW UnfiredNetherBrickItem.onCraft: slime attack, 0.25 volume, pitch 0.7 plus or minus 0.1
            p.level().playSound(null, p.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.25F, (r.nextFloat() - r.nextFloat()) * 0.1F + 0.7F);
        }
    }
}
