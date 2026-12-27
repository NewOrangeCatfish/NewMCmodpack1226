package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.animal.Squid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** M.E.A. (MinecraftMixin, Pot_Tx, MIT): with a squid on your head you cannot look at yourself from outside. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HeadSquidView {
    private HeadSquidView() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (e.phase != TickEvent.Phase.END || player == null || !StatusHud.meaOn()) {
            return;
        }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON
                && player.getPassengers().stream().anyMatch(p -> p instanceof Squid)) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }
}
