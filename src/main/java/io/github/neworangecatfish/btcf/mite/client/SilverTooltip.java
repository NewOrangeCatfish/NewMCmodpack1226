package io.github.neworangecatfish.btcf.mite.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mite.Unliving;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Silver ingots and silver tools say what silver is good against, in a game that has silver. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SilverTooltip {
    private SilverTooltip() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if ((stack.is(Unliving.SILVER_INGOTS) || Unliving.isSilver(stack)) && Unliving.silverExists()) {
            event.getToolTip().add(Component.translatable("btcf.silver.hint").withStyle(ChatFormatting.AQUA));
        }
    }
}
