package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.gametest.ForgeGameTestHooks;

/**
 * Two things for the headless GameTest run. A normal game does nothing here.
 *
 * <p>1. Every test waits for its whole area before it starts. The server places a test's structure and runs the test one
 * tick later, when the chunks at the far side of it may not be ticking entities yet. Until they are, a search for
 * entities there finds nothing, so a dropped item or a spawned mob was "missing" now and then, more often on a busy
 * machine (ran). The wait runs the server's pending chunk work and takes no game ticks.
 *
 * <p>2. With the environment variable {@code BTCF_GAMETEST_FILTER} set to a regular expression, only tests whose method
 * or batch name contains a match are kept, so one test can be run over and over in seconds.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GameTestSupport {
    private static final long MAX_WAIT_NANOS = 30_000_000_000L;

    private GameTestSupport() {
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        if (!ForgeGameTestHooks.isGametestServer()) {
            return;
        }
        ForgeGameTestHooks.registerGametests();
        var all = GameTestRegistry.getAllTestFunctions();
        var copy = new ArrayList<>(all);
        String filter = System.getenv("BTCF_GAMETEST_FILTER");
        if (filter != null && !filter.isBlank()) {
            Pattern p = Pattern.compile(filter.toLowerCase(Locale.ROOT));
            int before = copy.size();
            copy.removeIf(f -> !p.matcher((f.getTestName() + " " + f.getBatchName()).toLowerCase(Locale.ROOT)).find());
            System.out.println("[btcf-gametest-filter] kept " + copy.size() + " of " + before + " tests for /" + filter + "/");
        }
        all.clear();
        for (TestFunction f : copy) {
            all.add(new TestFunction(f.getBatchName(), f.getTestName(), f.getStructureName(), f.getRotation(), f.getMaxTicks(),
                    f.getSetupTicks(), f.isRequired(), f.getRequiredSuccesses(), f.getMaxAttempts(), h -> {
                waitForArea(h, f.getStructureName());
                f.run(h);
            }));
        }
    }

    /** What a mob hit of this size takes off a player at the world's current difficulty, which earlier tests may have left changed. */
    static float mobDamageOnPlayer(GameTestHelper h, float damage) {
        return switch (h.getLevel().getDifficulty()) {
            case PEACEFUL -> 0.0F;
            case EASY -> Math.min(damage / 2.0F + 1.0F, damage);
            case NORMAL -> damage;
            case HARD -> damage * 1.5F;
        };
    }

    /**
     * Keeps the chunks of the test area, and one chunk around it, loaded, and waits until they all tick entities. Tests put
     * things just outside their structure, and part of a structure can reach into a chunk the server did not force.
     */
    private static void waitForArea(GameTestHelper h, String structure) {
        ServerLevel level = h.getLevel();
        Vec3i size = level.getStructureManager().get(new ResourceLocation(structure)).map(t -> t.getSize()).orElse(Vec3i.ZERO);
        BlockPos a = h.absolutePos(BlockPos.ZERO);
        BlockPos b = h.absolutePos(new BlockPos(Math.max(0, size.getX() - 1), 0, Math.max(0, size.getZ() - 1)));
        List<ChunkPos> chunks = ChunkPos.rangeClosed(
                new ChunkPos((Math.min(a.getX(), b.getX()) >> 4) - 1, (Math.min(a.getZ(), b.getZ()) >> 4) - 1),
                new ChunkPos((Math.max(a.getX(), b.getX()) >> 4) + 1, (Math.max(a.getZ(), b.getZ()) >> 4) + 1)).toList();
        chunks.forEach(c -> level.setChunkForced(c.x, c.z, true));
        long giveUp = System.nanoTime() + MAX_WAIT_NANOS;
        // The chunk source's own queue: the server only polls it between ticks when it has time to spare, which a test run
        // never does, so it has to be polled here.
        while (!ticking(level, chunks, a.getY()) && System.nanoTime() < giveUp) {
            if (!level.getChunkSource().pollTask()) {
                LockSupport.parkNanos(100_000L);
            }
        }
        if (!ticking(level, chunks, a.getY())) {
            System.out.println("[btcf-gametest] area at " + a.toShortString() + " still not ticking entities after 30 s, running anyway");
        }
    }

    private static boolean ticking(ServerLevel level, List<ChunkPos> chunks, int y) {
        return chunks.stream().allMatch(c -> level.isPositionEntityTicking(c.getMiddleBlockPosition(y)));
    }
}
