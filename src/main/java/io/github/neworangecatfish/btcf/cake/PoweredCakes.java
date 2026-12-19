package io.github.neworangecatfish.btcf.cake;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Event {@code power_cake}. BTW CakeBlock.onNeighborUpdate keeps a "redstone on" bit in the cake's metadata: when a
 * neighbor update finds the cake powered while the bit is off, it sets the bit, plays world event 2225 (a sound,
 * not identified, not ported) and fires PowerCakeEvent for the players nearby (default radius of
 * {@code triggerEventForNearbyPlayers}, taken as 16). Vanilla cakes have no such bit, so the powered cakes of the
 * running server are remembered here; after a restart a powered cake counts as new on its next block update.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoweredCakes {
    private PoweredCakes() {}

    public static final double RADIUS = 16.0;
    private static final Set<Long> POWERED = new HashSet<>();

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        LevelAccessor la = event.getLevel();
        if (!(la instanceof ServerLevel level)) return;
        for (Direction d : event.getNotifiedSides()) {
            BlockPos cake = event.getPos().relative(d);
            if (level.getBlockState(cake).is(Blocks.CAKE)) update(level, cake);
        }
    }

    /** Compare the cake's power with what we remembered; public for the tests. */
    public static boolean update(ServerLevel level, BlockPos cake) {
        long key = cake.asLong() ^ ((long) level.dimension().location().hashCode() << 48);
        boolean powered = level.hasNeighborSignal(cake);
        if (!powered) {
            POWERED.remove(key);
            return false;
        }
        if (!POWERED.add(key)) return false;
        BtcfAdvancementApi.fireNear(level, cake, RADIUS, "power_cake", Map.of());
        return true;
    }

    /** Forget everything (tests). */
    public static void clear() {
        POWERED.clear();
    }
}
