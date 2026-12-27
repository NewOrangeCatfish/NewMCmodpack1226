package io.github.neworangecatfish.oat.world;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.base.Switches;
import io.github.neworangecatfish.oat.mixin.world.spawnrange.MobCategoryAccessor;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;

/**
 * The fix "world.spawnrange": how many chunks around a player mobs appear in. The size comes from the line
 * {@code world.spawnrange.chunks} in config/oat.properties, or {@code -Doat.spawnChunks} for one start (measuring runs).
 */
public final class SpawnRange {
    public static final String KEY = "world.spawnrange";
    private static int chunks = -1;
    /** For measuring runs: {@code -Doat.spawnShare=N} sets the percent of the mob limit used at 6 chunks. */
    private static final int SHARE = Integer.getInteger("oat.spawnShare", SpawnCircle.SHARE_AT_SIX);
    /** The game rule of Agony Mode, kept here every tick: the limit is asked for where no world is at hand. */
    static volatile boolean agony;
    /** Spawn attempts skipped because no player was near enough; the GameTests read it. */
    public static long skipped;

    private SpawnRange() {}

    /** Radius in chunks; {@link SpawnCircle#VANILLA} when the fix is off. */
    public static int chunks() {
        if (chunks < 0) {
            chunks = OatSwitches.on(KEY) ? read() : SpawnCircle.VANILLA;
        }
        return chunks;
    }

    private static int read() {
        String forStart = System.getProperty("oat.spawnChunks");
        if (forStart != null) {
            return SpawnCircle.parse(forStart);
        }
        Path file = FMLPaths.CONFIGDIR.get().resolve("oat.properties");
        String key = KEY + ".chunks";
        try {
            Properties p = new Properties();
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    p.load(in);
                }
            }
            if (p.containsKey(key)) {
                return SpawnCircle.parse(p.getProperty(key));
            }
            Switches.append(file, "# Chunks around a player in which mobs appear: 4 to 8. Minecraft uses 8.\n" + key + "=" + SpawnCircle.DEFAULT + "\n");
        } catch (IOException | IllegalArgumentException e) {
            LogManager.getLogger("oat").warn("Could not read {} from {}: {}", key, file, e.toString());
        }
        return SpawnCircle.DEFAULT;
    }

    /** The limit in force for this category, scaled to the circle. Animals that stay for good keep theirs. */
    public static int cap(MobCategory category) {
        int limit = category.getMaxInstancesPerChunk();
        return category.isPersistent() ? limit
                : SpawnCircle.cap(limit, chunks(), ((MobCategoryAccessor) (Object) category).oat$vanillaDespawnDistance(), agony, SHARE);
    }

    /** Whether any player who counts for spawning is within the circle around this chunk. */
    public static boolean inRange(ServerLevel level, ChunkPos chunk) {
        int radius = chunks();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && SpawnCircle.covers(radius, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), player.getX(), player.getZ())) {
                return true;
            }
        }
        return false;
    }
}
