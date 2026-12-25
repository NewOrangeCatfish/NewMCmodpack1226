package io.github.neworangecatfish.btcf.bed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW BedBlockBase: in a dimension where beds do not work (the Nether and the End) a bed just says "You are too troubled
 * to rest here" instead of exploding as vanilla's does. (read: BedBlockBase.onBlockActivated)
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BedRules {
    private BedRules() {}

    /** Nightmare Mode: one can sleep in a bed in the Nether and the End (NetherBedMixin, NetherSleepMixin). */
    public static boolean nightmareBed(Level level) {
        return (level.dimension() == Level.NETHER || level.dimension() == Level.END) && NightmareState.enabled();
    }

    /** True when a bed must refuse here: the dimension does not let beds work. */
    public static boolean refuses(Level level) {
        return !nightmareBed(level) && !level.dimensionType().bedWorks();
    }

    /**
     * A bed in the End does not move the spawn point: the source can never respawn a player there, and in 1.20 the way out of
     * the End leads to the respawn point, so a bed there would keep the player in the End.
     */
    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (!event.isForced() && event.getSpawnLevel() == Level.END && event.getNewSpawn() != null && NightmareState.enabled()) {
            event.setCanceled(true);
        }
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
