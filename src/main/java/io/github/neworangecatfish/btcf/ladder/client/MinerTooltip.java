package io.github.neworangecatfish.btcf.ladder.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.ladder.MinerNote;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** The Digital Miner's tooltip says it leaves ladder ores (see {@link MinerNote}). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MinerTooltip {
    private MinerTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (id != null && MinerNote.MINER.equals(id.toString()) && LadderRules.active()) {
            event.getToolTip().add(Component.translatable(MinerNote.MESSAGE).withStyle(ChatFormatting.GOLD));
        }
    }
}
