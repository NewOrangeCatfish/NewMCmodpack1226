package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.StatusLimits;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW: a player too weak or fat to jump cannot swim up either, so the jump key does nothing in water or lava. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StatusInput {
    private StatusInput() {}

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent e) {
        Player p = e.getEntity();
        if ((p.isInWater() || p.isInLava()) && !p.getAbilities().flying && !p.isPassenger() && StatusLimits.of(p).noJump()) {
            e.getInput().jumping = false;
        }
    }
}
