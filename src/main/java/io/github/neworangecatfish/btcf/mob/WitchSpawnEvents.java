package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Wires {@link WitchSpawnRule} into spawning: a witch that spawns on its own (natural spawning or chunk generation) is refused at a
 * spot BTW would not allow. Spawn eggs, spawners, commands and structures (swamp huts) are not touched.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WitchSpawnEvents {
    private WitchSpawnEvents() {}

    public static boolean governed(MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }

    @SubscribeEvent
    public static void position(MobSpawnEvent.PositionCheck event) {
        if (event.getEntity().getType() != EntityType.WITCH || !governed(event.getSpawnType())) {
            return;
        }
        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (!WitchSpawnRule.canSpawnAt(event.getLevel(), pos)) {
            event.setResult(Event.Result.DENY);
        }
    }
}
