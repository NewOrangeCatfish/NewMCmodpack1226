package io.github.neworangecatfish.btcf.music;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Event {@code listen_to_music} (Iron Age): a music disc plays in a jukebox near the player. A disc is put in by the
 * item's own use, after the right click event, so the click only queues the jukebox and the end of the server tick
 * checks that it holds a disc now. Everyone within 64 blocks (a disc is audible that far) is credited. The radius is
 * inferred; BTW's hook sits in its patched JukeboxBlock.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class JukeboxHook {
    private JukeboxHook() {}

    public static final double RADIUS = 64.0;
    private static final List<Pending> PENDING = new ArrayList<>();

    private record Pending(ServerLevel level, BlockPos pos) {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && event.getItemStack().getItem() instanceof RecordItem) {
            queue(level, event.getPos());
        }
    }

    /** Remember a jukebox that is empty now; public for the tests. */
    public static void queue(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof JukeboxBlock && !s.getValue(JukeboxBlock.HAS_RECORD)) {
            PENDING.add(new Pending(level, pos.immutable()));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) check();
    }

    public static void clear() {
        PENDING.clear();
    }

    public static int pendingCount() {
        return PENDING.size();
    }

    /** Fire the event for every queued jukebox that holds a disc now. Public for the tests. */
    public static void check() {
        if (PENDING.isEmpty()) return;
        List<Pending> now = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Pending p : now) {
            BlockState s = p.level().getBlockState(p.pos());
            if (s.getBlock() instanceof JukeboxBlock && s.getValue(JukeboxBlock.HAS_RECORD)) {
                BtcfAdvancementApi.fireNear(p.level(), p.pos(), RADIUS, "listen_to_music", Map.of());
            }
        }
    }
}
