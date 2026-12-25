package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.automation.LightningRodBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * A lightning bolt that lands on a rod standing on a Storm Capacitor charges it. LOWEST priority: BTW's own rod first
 * moves the bolt onto itself (LightningRods), the vanilla rod is aimed at when the bolt is made.
 */
public final class StormStrikes {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBolt(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof LightningBolt bolt)) {
            return;
        }
        BlockPos rod = bolt.blockPosition().below();
        if (!level.isLoaded(rod) || !isRod(level.getBlockState(rod))) {
            return;
        }
        if (level.getBlockEntity(rod.below()) instanceof StormCapacitorBlockEntity capacitor) {
            capacitor.strike();
        }
    }

    static boolean isRod(BlockState state) {
        return state.getBlock() instanceof LightningRodBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.LightningRodBlock;
    }
}
