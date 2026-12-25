package io.github.neworangecatfish.btcf.tool;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sets the BTW base fuel value of vanilla items first; the heat package doubles it for furnaces afterwards (priority). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VanillaFuelEvents {
    private VanillaFuelEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFuel(FurnaceFuelBurnTimeEvent e) {
        var key = BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem());
        if (!"minecraft".equals(key.getNamespace())) return;
        int t = VanillaFuel.burnTime(key.getPath());
        if (t >= 0) e.setBurnTime(t); // 0 switches the vanilla fuel off
    }
}
