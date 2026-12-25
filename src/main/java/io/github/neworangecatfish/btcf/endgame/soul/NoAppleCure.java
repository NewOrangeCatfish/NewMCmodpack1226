package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW turns the golden apple cure off: only a soul urn brings a zombie villager back ({@link SoulCure}). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NoAppleCure {
    private NoAppleCure() {}

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof ZombieVillager && e.getItemStack().is(Items.GOLDEN_APPLE)) {
            // consumed: nothing happens, and the player does not start eating the apple either
            e.setCancellationResult(InteractionResult.CONSUME);
            e.setCanceled(true);
        }
    }
}
