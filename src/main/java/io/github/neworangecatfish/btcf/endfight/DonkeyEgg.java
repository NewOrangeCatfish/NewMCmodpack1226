package io.github.neworangecatfish.btcf.endfight;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The donkey egg (owner's idea, not from BTW): once a donkey has been in the End, the next Ender Dragon kill leaves one
 * dragon egg more, once per world. Usually that is the first kill, so the pillar carries two eggs. A donkey that arrives
 * after the first kill earns its egg from the next respawned dragon, for which vanilla lays none. The donkey does not
 * have to live until the kill.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class DonkeyEgg {
    private DonkeyEgg() {
    }

    /** Portal, command or spawn: every way into the End adds the donkey to that level. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getEntity().getType() != EntityType.DONKEY || !(e.getLevel() instanceof ServerLevel level)
                || level.dimension() != Level.END) {
            return;
        }
        WorldProgressData progress = WorldProgressData.get(level.getServer());
        if (!progress.donkeyReachedEnd) {
            progress.donkeyReachedEnd = true;
            progress.setDirty();
        }
    }

    /** Called by {@code EndDragonFightMixin}; vanilla's own egg, when there is one, lands on top of this one. */
    public static void onDragonKilled(ServerLevel end, BlockPos origin) {
        WorldProgressData progress = WorldProgressData.get(end.getServer());
        if (!progress.donkeyReachedEnd || progress.donkeyEggLaid) {
            return;
        }
        BlockPos top = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, EndPodiumFeature.getLocation(origin));
        end.setBlockAndUpdate(top, Blocks.DRAGON_EGG.defaultBlockState());
        progress.donkeyEggLaid = true;
        progress.setDirty();
    }
}
