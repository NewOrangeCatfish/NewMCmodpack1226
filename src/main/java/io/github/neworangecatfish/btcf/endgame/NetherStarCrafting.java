package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW NetherStarItem.onUsedInCrafting: using a nether star as an ingredient plays a low cave sound (volume 0.5, pitch 0.5 to 0.55). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NetherStarCrafting {
    private NetherStarCrafting() {}

    public static boolean usesNetherStar(net.minecraft.world.Container grid) {
        for (int i = 0; i < grid.getContainerSize(); i++) if (grid.getItem(i).is(Items.NETHER_STAR)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        var p = e.getEntity();
        if (p.level().isClientSide || !usesNetherStar(e.getInventory())) return;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMBIENT_CAVE.get(), SoundSource.PLAYERS, 0.5F, p.level().random.nextFloat() * 0.05F + 0.5F);
    }
}
