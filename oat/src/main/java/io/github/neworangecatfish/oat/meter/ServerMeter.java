package io.github.neworangecatfish.oat.meter;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;

import io.github.neworangecatfish.oat.base.Samples;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Times server ticks and counts the memory the server thread uses up per tick. Costs two clock reads per tick. */
public final class ServerMeter {
    public static final ServerMeter INSTANCE = new ServerMeter();
    /** 600 ticks are 30 seconds at full speed. */
    public final Samples ticks = new Samples(600);
    private final Samples allocated = new Samples(600);
    private long start;
    private long startBytes;

    private ServerMeter() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onStart(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            start = System.nanoTime();
            startBytes = threadBytes();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onEnd(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && start != 0) {
            ticks.add(System.nanoTime() - start);
            allocated.add(threadBytes() - startBytes);
            start = 0;
        }
    }

    public void reset() {
        ticks.clear();
        allocated.clear();
    }

    /** Average new memory per tick on the server thread, in KB. Steadier than tick time on a busy computer. */
    public double allocatedKbPerTick() {
        return allocated.summary().avg() / 1024;
    }

    /** Bytes the calling thread has allocated so far, or 0 when this Java cannot tell. */
    public static long threadBytes() {
        if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean bean && bean.isThreadAllocatedMemorySupported()) {
            return bean.getThreadAllocatedBytes(Thread.currentThread().getId());
        }
        return 0;
    }

    /** Garbage collections since the start of the game: {count, milliseconds}. */
    public static long[] garbage() {
        long count = 0;
        long millis = 0;
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            count += Math.max(0, bean.getCollectionCount());
            millis += Math.max(0, bean.getCollectionTime());
        }
        return new long[] {count, millis};
    }

    public static long heapUsedMb() {
        return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed() >> 20;
    }

    /**
     * What is loaded right now. Block entities are counted in the chunks within view distance of a player, each chunk once.
     * Must run on the server thread.
     */
    public static Counts count(MinecraftServer server) {
        int chunks = 0;
        int entities = 0;
        int blockEntities = 0;
        int view = server.getPlayerList().getViewDistance();
        for (ServerLevel level : server.getAllLevels()) {
            chunks += level.getChunkSource().getLoadedChunksCount();
            for (Entity e : level.getAllEntities()) {
                if (e != null) {
                    entities++;
                }
            }
            java.util.Set<net.minecraft.world.level.ChunkPos> seen = new java.util.HashSet<>();
            for (ServerPlayer player : level.players()) {
                net.minecraft.world.level.ChunkPos at = player.chunkPosition();
                for (int x = at.x - view; x <= at.x + view; x++) {
                    for (int z = at.z - view; z <= at.z + view; z++) {
                        LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                        if (chunk != null && seen.add(chunk.getPos())) {
                            blockEntities += chunk.getBlockEntities().size();
                        }
                    }
                }
            }
        }
        return new Counts(chunks, entities, blockEntities);
    }

    public record Counts(int chunks, int entities, int blockEntities) {}
}
