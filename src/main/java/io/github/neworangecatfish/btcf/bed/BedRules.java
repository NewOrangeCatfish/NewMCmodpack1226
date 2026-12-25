package io.github.neworangecatfish.btcf.bed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW BedBlockBase: in a dimension where beds do not work (the Nether and the End) a bed just says "You are too troubled
 * to rest here" instead of exploding as vanilla's does. (read: BedBlockBase.onBlockActivated)
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BedRules {
    private BedRules() {}

    /** True when a bed must refuse here: the dimension does not let beds work. */
    public static boolean refuses(Level level) {
        // Nightmare Mode: beds work in the Nether (NetherBedMixin, NetherSleepMixin)
        if (level.dimension() == Level.NETHER && NightmareState.enabled()) {
            return false;
        }
        return !level.dimensionType().bedWorks();
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof BedBlock) || !refuses(level)) {
            return;
        }
        if (!level.isClientSide) {
            event.getEntity().displayClientMessage(Component.translatable("block.btcf.bed.sleepImpossible"), false);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }
}
