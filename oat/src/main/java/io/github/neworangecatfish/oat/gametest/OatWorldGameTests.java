package io.github.neworangecatfish.oat.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.oat.Oat;
import io.github.neworangecatfish.oat.world.AgonyMode;
import io.github.neworangecatfish.oat.world.SaveScan;
import io.github.neworangecatfish.oat.world.SpawnCircle;
import io.github.neworangecatfish.oat.world.SpawnRange;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LocalMobCapCalculator;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The "world" part. These run with the default radius of 6 chunks. */
@GameTestHolder(Oat.MOD_ID)
@PrefixGameTestTemplate(false)
public class OatWorldGameTests {
    @GameTest(template = "empty", batch = "oat_world_despawn")
    public static void monstersVanishAtTheCircle(GameTestHelper h) {
        h.assertTrue(SpawnRange.chunks() == SpawnCircle.DEFAULT, "radius " + SpawnRange.chunks());
        h.assertTrue(MobCategory.MONSTER.getDespawnDistance() == 96, "monster " + MobCategory.MONSTER.getDespawnDistance());
        h.assertTrue(MobCategory.CREATURE.getDespawnDistance() == 128, "animals changed");
        h.assertTrue(MobCategory.WATER_AMBIENT.getDespawnDistance() == 64, "fish changed");
        // fish vanish at 64 blocks with or without the circle, so their limit must not shrink
        h.assertTrue(SpawnRange.cap(MobCategory.WATER_AMBIENT) == MobCategory.WATER_AMBIENT.getMaxInstancesPerChunk(),
                "fewer fish: " + SpawnRange.cap(MobCategory.WATER_AMBIENT));
        h.assertTrue(SpawnRange.cap(MobCategory.WATER_CREATURE) < MobCategory.WATER_CREATURE.getMaxInstancesPerChunk(), "squid limit not scaled");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_world_agony")
    public static void agonyModeKeepsTheWholeLimit(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var rule = server.getGameRules().getRule(AgonyMode.rule());
        int full = MobCategory.MONSTER.getMaxInstancesPerChunk();
        h.assertTrue(!rule.get(), "Agony Mode must be off in a new world");
        AgonyMode.read(server);
        int normal = SpawnRange.cap(MobCategory.MONSTER);
        h.assertTrue(normal == Math.round(full * SpawnCircle.SHARE_AT_SIX / 100.0F) && normal < full, "limit " + normal + " of " + full);
        try {
            h.assertTrue(server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamerule oatAgonyMode true") >= 0,
                    "the command failed");
            h.assertTrue(rule.get(), "the command did not set the rule");
            AgonyMode.read(server);
            h.assertTrue(SpawnRange.cap(MobCategory.MONSTER) == full, "Agony Mode: " + SpawnRange.cap(MobCategory.MONSTER) + " of " + full);
        } finally {
            rule.set(false, server);
            AgonyMode.read(server);
        }
        h.succeed();
    }

    /** A real player in the player list, as the spawner sees one. Removed again by the test that made it. */
    private static ServerPlayer join(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes("oat-world".getBytes(StandardCharsets.UTF_8)), "oat-world");
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", connection);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("FML3");
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        player.setGameMode(GameType.SURVIVAL);
        player.setNoGravity(true);
        BlockPos at = h.absolutePos(BlockPos.ZERO).above(2);
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        return player;
    }

    @GameTest(template = "empty", batch = "oat_world_spawn")
    public static void noSpawnTriesOutsideTheCircle(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = join(h);
        try {
            ChunkPos here = player.chunkPosition();
            ChunkPos far = new ChunkPos(here.x + 7, here.z);
            ChunkPos near = new ChunkPos(here.x + 4, here.z);
            h.assertTrue(SpawnRange.inRange(level, near), "4 chunks away is in the circle");
            h.assertTrue(!SpawnRange.inRange(level, far), "7 chunks away is outside");
            long before = SpawnRange.skipped;
            NaturalSpawner.spawnCategoryForChunk(MobCategory.MONSTER, level, level.getChunk(far.x, far.z), (t, p, c) -> false, (m, c) -> {});
            h.assertTrue(SpawnRange.skipped == before + 1, "the far chunk was not skipped");
            NaturalSpawner.spawnCategoryForChunk(MobCategory.CREATURE, level, level.getChunk(far.x, far.z), (t, p, c) -> false, (m, c) -> {});
            NaturalSpawner.spawnCategoryForChunk(MobCategory.MONSTER, level, level.getChunk(near.x, near.z), (t, p, c) -> false, (m, c) -> {});
            h.assertTrue(SpawnRange.skipped == before + 1, "animals or a near chunk were skipped");

            // the limit per player: scaled from whatever limit is in force now
            int cap = SpawnRange.cap(MobCategory.MONSTER);
            h.assertTrue(cap < MobCategory.MONSTER.getMaxInstancesPerChunk(), "limit not smaller: " + cap);
            LocalMobCapCalculator caps = new LocalMobCapCalculator(level.getChunkSource().chunkMap);
            for (int i = 0; i < cap - 1; i++) {
                caps.addMob(here, MobCategory.MONSTER);
            }
            h.assertTrue(caps.canSpawn(MobCategory.MONSTER, here), "one below the limit must allow a spawn");
            caps.addMob(here, MobCategory.MONSTER);
            h.assertTrue(!caps.canSpawn(MobCategory.MONSTER, here), "at " + cap + " no more may spawn");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_world_far", timeoutTicks = 200)
    public static void farMonsterIsRemovedNearOneStays(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = join(h);
        Zombie near = EntityType.ZOMBIE.create(level);
        Zombie far = EntityType.ZOMBIE.create(level);
        near.setPos(player.getX() + 80, player.getY(), player.getZ());
        far.setPos(player.getX() + 100, player.getY(), player.getZ());
        try {
            near.checkDespawn();
            far.checkDespawn();
            h.assertTrue(!near.isRemoved(), "a monster 80 blocks away must stay");
            h.assertTrue(far.isRemoved(), "a monster 100 blocks away must vanish");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_world_save", timeoutTicks = 200)
    public static void changedChunksAreSavedUnchangedAreSkipped(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // the test's own chunk: held for as long as the test runs, so it stays in vanilla's saving walk
        var chunk = level.getChunkAt(h.absolutePos(BlockPos.ZERO));
        h.runAfterDelay(40, () -> {
            // a chunk saved a moment ago may not be written again for 10 seconds; forget that, for this test only
            it.unimi.dsi.fastutil.longs.Long2LongMap cooldowns = net.minecraftforge.fml.util.ObfuscationReflectionHelper
                    .getPrivateValue(net.minecraft.server.level.ChunkMap.class, level.getChunkSource().chunkMap, "f_202981_");
            cooldowns.clear();
            chunk.setUnsaved(true);
            level.getChunkSource().save(false);
            h.assertTrue(!chunk.isUnsaved(), "a changed chunk was not saved");
            long before = SaveScan.unchanged;
            level.getChunkSource().save(false);
            h.assertTrue(SaveScan.unchanged > before, "no unchanged chunk took the short way");
            h.succeed();
        });
    }
}
