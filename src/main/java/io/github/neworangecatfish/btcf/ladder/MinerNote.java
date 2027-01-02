package io.github.neworangecatfish.btcf.ladder;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Mekanism's Digital Miner leaves ladder ores in the ground (the block tag mekanism:miner_blacklist in the ladder's data
 * pack). The first time a player opens a miner this says so in chat, so a missing ore does not look like a fault.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MinerNote {
    public static final String MINER = "mekanism:digital_miner";
    public static final String MESSAGE = "tooltip.btcf.miner_ladder_ores";
    private static final String TOLD = "btcf.miner_ladder_ores_told";

    private MinerNote() {}

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open e) {
        MenuType<?> type;
        try {
            type = e.getContainer().getType();
        } catch (UnsupportedOperationException noType) {
            return; // a menu without a type is not the miner's
        }
        ResourceLocation id = ForgeRegistries.MENU_TYPES.getKey(type);
        if (id != null && MINER.equals(id.toString()) && LadderRules.active() && e.getEntity() instanceof ServerPlayer player) {
            tellOnce(player);
        }
    }

    /** Says it in chat unless this player has heard it before. Returns true when it did. */
    public static boolean tellOnce(Player player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(TOLD)) {
            return false;
        }
        kept.putBoolean(TOLD, true);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        player.sendSystemMessage(Component.translatable(MESSAGE).withStyle(ChatFormatting.GOLD));
        return true;
    }
}
