package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** A sword jabbed at a companion cube makes it whine, and unlocks the secret `poke_companion` advancement. */
public final class CompanionEvents {
    private CompanionEvents() {}

    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof ServerPlayer player)) return;
        if (!(player.getMainHandItem().getItem() instanceof SwordItem)) return;
        if (!(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof CompanionCubeBlock)) return;
        CompanionCubeBlock.whine(e.getLevel(), e.getPos());
        BtcfAdvancementApi.fire(player, "poke_companion");
    }
}
