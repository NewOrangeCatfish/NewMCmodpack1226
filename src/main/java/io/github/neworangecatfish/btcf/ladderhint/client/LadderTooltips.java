package io.github.neworangecatfish.btcf.ladderhint.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladderhint.LadderHints;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** "Needs a bronze pickaxe" in the tooltip of a ladder ore (the inventory and JEI). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LadderTooltips {
    private LadderTooltips() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof BlockItem item)) {
            return;
        }
        // tooltips are also built while the game starts, before any world has sent its tags: then the block is in none
        int rung = LadderHints.rungFor(item.getBlock().defaultBlockState(), LadderHints.LADDER_GATED);
        if (rung > 0) {
            event.getToolTip().add(LadderHints.message(rung).copy().withStyle(ChatFormatting.GOLD));
        }
    }
}
