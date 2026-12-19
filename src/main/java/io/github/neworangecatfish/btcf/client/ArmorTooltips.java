package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.hunger.ArmorWeight;
import io.github.neworangecatfish.btcf.player.ArmorWeightRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** BTW armor attribute lines: "+Medium Hunger Cost" and "+10 Armor Weight" on the heavy plate armor. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ArmorTooltips {
    private ArmorTooltips() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        int weight = ArmorWeightRules.weightOf(event.getItemStack());
        if (weight <= 0) {
            return;
        }
        String word = ArmorWeight.sizeWord(ArmorWeight.hungerCostModifier(weight));
        event.getToolTip().add(Component.literal("+").append(Component.translatable("attribute.name.generic.hungerCost." + word))
                .append(" ").append(Component.translatable("attribute.name.generic.hungerCost")).withStyle(ChatFormatting.BLUE));
        event.getToolTip().add(Component.literal("+" + weight + " ").append(Component.translatable("attribute.name.generic.armorWeight"))
                .withStyle(ChatFormatting.BLUE));
    }
}
