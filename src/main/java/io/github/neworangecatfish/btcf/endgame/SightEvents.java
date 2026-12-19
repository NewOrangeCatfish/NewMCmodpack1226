package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraftforge.event.entity.living.EnderManAngerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server side of the ender spectacles: an enderman is not angered by the stare of a player who wears them (BTW isPlayerStaringAtMe). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SightEvents {
    private SightEvents() {}

    @SubscribeEvent
    public static void stare(EnderManAngerEvent e) {
        if (SoulforgedArmor.wearingEnderSpectacles(e.getPlayer())) e.setCanceled(true);
    }

    /** True when the player sees spawn particles: true sight potion or ender spectacles. */
    public static boolean seesSpawns(net.minecraft.world.entity.LivingEntity p) {
        return SoulforgedArmor.wearingEnderSpectacles(p) || p.hasEffect(EndgameRegistry.TRUE_SIGHT.get());
    }
}
