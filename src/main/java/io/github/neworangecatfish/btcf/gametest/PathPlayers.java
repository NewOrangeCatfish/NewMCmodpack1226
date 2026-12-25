package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * A real survival ServerPlayer (in the player list, with a connection on an in-memory channel) for tests that have to
 * go through the same path a playing person does, plus the advancement helpers those tests need. Holds no tests.
 */
final class PathPlayers {
    private PathPlayers() {}

    static ServerPlayer join(GameTestHelper h, BlockPos rel) {
        MinecraftServer server = h.getLevel().getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-path"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        // Forge reads this attribute when sending; "NONE" marks a vanilla client, so mod packets are skipped.
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(rel));
        p.teleportTo(h.getLevel(), at.x, at.y, at.z, 0f, 0f);
        p.setOnGround(true); // a standing player; BTW forbids building from mid-air and no client is here to report it
        return p;
    }

    /** Takes the player (or whatever player now has that id, after a respawn) out of the server again. */
    static void leave(ServerPlayer p) {
        ServerPlayer now = p.server.getPlayerList().getPlayer(p.getUUID());
        if (now != null) p.server.getPlayerList().remove(now);
    }

    static void succeed(GameTestHelper h, ServerPlayer p) {
        leave(p);
        h.succeed();
    }

    /** A new player cannot be hurt for its first 60 ticks. */
    static void endSpawnProtection(ServerPlayer p) {
        for (int i = 0; i < 61; i++) p.tick();
    }

    private static Advancement advancement(ServerPlayer p, String id) {
        Advancement a = p.server.getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) throw new net.minecraft.gametest.framework.GameTestAssertException("no advancement " + id);
        return a;
    }

    static boolean done(ServerPlayer p, String id) {
        return p.getAdvancements().getOrStartProgress(advancement(p, id)).isDone();
    }

    static void award(ServerPlayer p, String id) {
        Advancement a = advancement(p, id);
        List<String> left = new ArrayList<>();
        p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(left::add);
        left.forEach(c -> p.getAdvancements().award(a, c));
    }

    /** Awards everything the advancement's criteria list under "requires", read from the file, and checks it is still open. */
    static void unlock(GameTestHelper h, ServerPlayer p, String id) {
        ResourceLocation rl = new ResourceLocation(id);
        var file = new ResourceLocation(rl.getNamespace(), "advancements/" + rl.getPath() + ".json");
        try (Reader r = p.server.getResourceManager().getResource(file).orElseThrow().openAsReader()) {
            JsonObject criteria = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("criteria");
            for (String c : criteria.keySet()) {
                JsonObject conditions = criteria.getAsJsonObject(c).getAsJsonObject("conditions");
                if (conditions != null && conditions.has("requires")) {
                    for (JsonElement e : conditions.getAsJsonArray("requires")) award(p, e.getAsString());
                }
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        h.assertTrue(!done(p, id), id + " is not done before the action");
    }

    /**
     * Going to the Nether or End, building a wither or killing a dragon marks world progress for the whole test server, which
     * other tests read. Run what this returns afterwards to put it back.
     */
    static Runnable keepWorldProgress(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var w = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server);
        boolean nether = w.netherReached, wither = w.witherSummoned, end = w.endReached, dragon = w.dragonDefeated;
        long hardmodeAt = w.hardmodeAt;
        int warned = w.hardmodeWarned;
        return () -> {
            w.netherReached = nether;
            w.witherSummoned = wither;
            w.endReached = end;
            w.dragonDefeated = dragon;
            w.hardmodeAt = hardmodeAt;
            w.hardmodeWarned = warned;
            w.setDirty();
            io.github.neworangecatfish.btcf.worldgen_gate.DragonGate.refresh(server);
            io.github.neworangecatfish.btcf.nightmare.NightmareState.refresh(server);
        };
    }

    static void expect(GameTestHelper h, ServerPlayer p, String id) {
        h.assertTrue(done(p, id), id + " was awarded");
    }
}
