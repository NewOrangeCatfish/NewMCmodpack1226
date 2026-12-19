package io.github.neworangecatfish.btcf.heat;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW furnace change: fuel burns twice as long in every furnace type. (Cook time 400 << shift cannot be set by an
 * event in 1.20.1; the brick oven has it built in, vanilla furnaces still need a mixin: see docs/threads/port-cooking.md.)
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HeatEvents {
    private HeatEvents() {}

    // setBurnTime cancels the event, so the doubling must also take cancelled events (vanilla and btcf values come from earlier listeners)
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW, receiveCanceled = true)
    public static void onFurnaceFuel(FurnaceFuelBurnTimeEvent event) {
        // A null recipe type is our own query for the raw vanilla value (campfire, oven): leave it alone.
        if (event.getRecipeType() == null || event.getBurnTime() <= 0) return;
        event.setBurnTime(HeatMath.furnaceBurnTime(event.getBurnTime()));
    }
}
