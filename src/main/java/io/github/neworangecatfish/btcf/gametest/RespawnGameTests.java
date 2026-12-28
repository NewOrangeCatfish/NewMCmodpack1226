package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A death and the Respawn button, the way a client sends it. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RespawnGameTests {
    /**
     * A click before the chunks of the new place are made used to freeze the game while they were made. Now the player
     * stays dead until they are, and then stands at the new place. The test world is superflat, where every respawn used
     * to go to the world spawn.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_wait", timeoutTicks = 1200)
    public static void anEarlyRespawnClickWaitsForTheNewPlace(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-respawn"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var network = p.connection;
        nobodyElseWasJustCastOut(h);
        var respawn = new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN);
        p.kill();
        placeFarAway(h, p, 0);
        network.handleClientCommand(respawn);   // the same tick as the death: nothing is made yet
        h.assertTrue(network.player == p, "respawned before the chunks were made");
        network.handleClientCommand(respawn);   // a second click changes nothing
        h.assertTrue(network.player == p, "respawned on the second click");
        h.succeedWhen(() -> {
            ServerPlayer now = network.player;
            h.assertTrue(now != p, "still waiting");
            BtcfPlayerData d = BtcfPlayerData.get(now);
            boolean random = d.hasSpawn;
            // no teleport has been confirmed: the server has to put the new body there itself
            boolean there = Math.abs(now.getX() - d.spawnX) < 1e-6 && Math.abs(now.getZ() - d.spawnZ) < 1e-6;
            server.getPlayerList().remove(now);
            h.assertTrue(random, "a random place, not the world spawn");
            h.assertTrue(there, "stands at the new place, got " + now.blockPosition());
        });
    }

    /**
     * Two players who die in the same tick and both click at once: both wait, both get up without clicking again, and each
     * stands where their own data says (the second may be put next to the first, if the mode lets players spawn together).
     */
    @GameTest(template = "empty", batch = "btcf_respawn_two", timeoutTicks = 1200)
    public static void twoPlayersWaitingBothRespawn(GameTestHelper h) {
        var a = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-a"));
        var b = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-b"));
        var na = a.connection;
        var nb = b.connection;
        // as if both had spawned long ago: otherwise each is "next to a player who was just cast out" and need not wait
        nobodyElseWasJustCastOut(h);
        a.kill();
        b.kill();
        placeFarAway(h, a, 1);
        placeFarAway(h, b, 2);
        click(na);
        click(nb);
        h.assertTrue(na.player == a && nb.player == b, "respawned before the chunks were made");
        h.succeedWhen(() -> {
            ServerPlayer x = na.player;
            ServerPlayer y = nb.player;
            h.assertTrue(x != a && y != b, "still waiting: a " + (x == a) + " b " + (y == b));
            boolean ok = atOwnSpawn(x) && atOwnSpawn(y);
            h.getLevel().getServer().getPlayerList().remove(x);
            h.getLevel().getServer().getPlayerList().remove(y);
            h.assertTrue(ok, "each at their own new place: " + x.blockPosition() + " and " + y.blockPosition());
        });
    }

    /**
     * A player who leaves while the respawn is held back is not respawned behind their back, comes back dead, and gets up
     * after clicking again. The server forgets the drawn columns in between, as after a restart, and draws them again.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_leave", timeoutTicks = 1200)
    public static void leavingWhileWaitingThenRejoining(GameTestHelper h) {
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-leave");
        var server = h.getLevel().getServer();
        var first = join(h, profile);
        var old = first.connection;
        nobodyElseWasJustCastOut(h);
        first.kill();
        placeFarAway(h, first, 3);
        click(old);
        h.assertTrue(old.player == first, "respawned before the chunks were made");
        old.onDisconnect(net.minecraft.network.chat.Component.literal("left the death screen"));
        h.assertTrue(server.getPlayerList().getPlayer(profile.getId()) == null, "still in the player list");
        ServerPlayer[] back = new ServerPlayer[1];
        h.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    h.assertTrue(old.player == first, "the player who left was respawned");
                    HardcoreSpawn.clearPlanned();
                    back[0] = join(h, profile);
                    h.assertTrue(back[0].getHealth() <= 0, "comes back dead, health " + back[0].getHealth());
                    h.assertTrue(!HardcoreSpawn.plannedColumns(profile.getId()).isEmpty(),
                            "no new place is being made for the player who came back dead");
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    h.assertTrue(back[0].connection.player == back[0], "respawned without a click");
                    click(back[0].connection);
                })
                .thenWaitUntil(() -> h.assertTrue(server.getPlayerList().getPlayer(profile.getId()) != back[0],
                        "still waiting after coming back"))
                .thenExecute(() -> {
                    ServerPlayer now = server.getPlayerList().getPlayer(profile.getId());
                    boolean ok = now.getHealth() > 0 && atOwnSpawn(now);
                    server.getPlayerList().remove(now);
                    h.assertTrue(ok, "alive at the new place, got " + now.blockPosition());
                })
                .thenSucceed();
    }

    /**
     * A second after the death the game removes the body, and its player data with it. The wait used to ask for that data,
     * so a click any later than this first second went straight through and froze the game while the chunks were made.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_body_gone", timeoutTicks = 1200)
    public static void aClickAfterTheBodyIsGoneStillWaits(GameTestHelper h) {
        var p = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-gone"));
        var network = p.connection;
        nobodyElseWasJustCastOut(h);
        p.kill();
        for (int i = 0; i < 20; i++) {
            p.doTick();   // what the connection does each tick; all in one tick, so no chunk gets made in between
        }
        h.assertTrue(p.isRemoved() && BtcfPlayerData.get(p) == null, "the body and its data are gone, as in a real game");
        placeFarAway(h, p, 4);
        click(network);
        h.assertTrue(network.player == p, "respawned before the chunks were made");
        h.succeedWhen(() -> {
            ServerPlayer now = network.player;
            h.assertTrue(now != p, "still waiting");
            boolean ok = atOwnSpawn(now);
            h.getLevel().getServer().getPlayerList().remove(now);
            h.assertTrue(ok, "stands at the new place, got " + now.blockPosition());
        });
    }

    /**
     * The other drawn places are spares: their chunks are made only if the first is unfit to stand on. Made all at once
     * they shared the processor, and the wait on the death screen was longer (1.6 s instead of 0.6 s in a real client).
     */
    @GameTest(template = "empty", batch = "btcf_respawn_spares", timeoutTicks = 1200)
    public static void theSparePlacesAreNotMadeAlongside(GameTestHelper h) {
        var source = h.getLevel().getChunkSource();
        var p = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-spares"));
        var network = p.connection;
        nobodyElseWasJustCastOut(h);
        p.kill();
        placeFarAway(h, p, 6);
        var drawn = HardcoreSpawn.plannedColumns(p.getUUID());
        click(network);
        // idle long enough for a spare that was asked for together with the first one to be made too
        h.startSequence().thenWaitUntil(() -> h.assertTrue(network.player != p, "still waiting")).thenIdle(100).thenExecute(() -> {
            boolean spareMade = drawn.stream().skip(1).anyMatch(c -> source.getChunkNow(c.getX() >> 4, c.getZ() >> 4) != null);
            h.getLevel().getServer().getPlayerList().remove(network.player);
            h.assertTrue(!spareMade, "a spare place was made although the first one was fit");
        }).thenSucceed();
    }

    /** When none of the drawn places is fit to stand on, more are drawn and the player goes on waiting. */
    @GameTest(template = "empty", batch = "btcf_respawn_unfit", timeoutTicks = 1200)
    public static void unfitPlacesAreDrawnAgain(GameTestHelper h) {
        var level = h.getLevel();
        var p = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-wait-unfit"));
        var network = p.connection;
        nobodyElseWasJustCastOut(h);
        p.kill();
        placeFarAway(h, p, 5);
        var first = HardcoreSpawn.plannedColumns(p.getUUID());
        h.assertTrue(!first.isEmpty(), "no column was drawn");
        for (var column : first) {
            var top = HardcoreSpawn.surface(level, column.getX(), column.getZ(), Integer.MIN_VALUE);
            level.setBlockAndUpdate(top.below(), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState());
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    level.getChunk((column.getX() >> 4) + x, (column.getZ() >> 4) + z);
                }
            }
        }
        click(network);
        h.assertTrue(network.player == p, "respawned although no drawn place was fit and new ones were not made");
        h.assertTrue(HardcoreSpawn.plannedColumns(p.getUUID()).size() > first.size(), "no new places were drawn");
        h.succeedWhen(() -> {
            ServerPlayer now = network.player;
            h.assertTrue(now != p, "still waiting");
            boolean ok = atOwnSpawn(now) && level.getFluidState(now.blockPosition().below()).isEmpty();
            h.getLevel().getServer().getPlayerList().remove(now);
            h.assertTrue(ok, "stands at a dry new place, got " + now.blockPosition());
        });
    }

    /**
     * A player who dies while another was just cast out is put beside them. Their new place can have next to nothing made
     * around it, so the click has to wait for those chunks too: it used to go straight through, and the second of two
     * players to respawn froze the game while the chunks were made.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_beside", timeoutTicks = 1200)
    public static void aClickBesideAnotherPlayerWaits(GameTestHelper h) {
        var pair = twoPlayersOneJustCastOut(h, "wait", 200_008.5, -199_992.5);
        var p = pair.dying();
        var network = p.connection;
        p.kill();
        click(network);
        h.assertTrue(network.player == p, "respawned beside the other player before the chunks there were made");
        h.succeedWhen(() -> {
            h.assertTrue(network.player != p, "still waiting");
            pair.expectBeside(h, network.player);
        });
    }

    /**
     * Where the ground beside the other player is already made, there is nothing to wait for: any made place near them is
     * taken at once, not only the few drawn at death.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_beside_made", timeoutTicks = 1200)
    public static void aClickBesideMadeGroundDoesNotWait(GameTestHelper h) {
        var level = h.getLevel();
        var pair = twoPlayersOneJustCastOut(h, "made", 210_008.5, -209_992.5);
        ChunkPos there = new ChunkPos(BlockPos.containing(210_008.5, 0, -209_992.5));
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                level.getChunk(there.x + x, there.z + z);   // every place within 100 blocks, and the chunks around it
            }
        }
        var p = pair.dying();
        var network = p.connection;
        p.kill();
        click(network);
        h.assertTrue(network.player != p, "waited although the ground beside the other player is made");
        pair.expectBeside(h, network.player);
        h.succeed();
    }

    /** A player cast out to (x, z) this moment and one who is about to die, before the Nether. */
    private record Pair(ServerPlayer other, ServerPlayer dying, double x, double z, boolean netherBefore) {
        void expectBeside(GameTestHelper h, ServerPlayer now) {
            var server = h.getLevel().getServer();
            boolean ok = atOwnSpawn(now);
            double far = Math.hypot(now.getX() - x, now.getZ() - z);
            io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server).netherReached = netherBefore;
            BtcfPlayerData.get(other).lastAssignTime = 0;
            server.getPlayerList().remove(now);
            server.getPlayerList().remove(other);
            h.assertTrue(ok && far <= 102, "stands beside the other player, got " + now.blockPosition());
        }
    }

    private static Pair twoPlayersOneJustCastOut(GameTestHelper h, String name, double x, double z) {
        var level = h.getLevel();
        var progress = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(level.getServer());
        boolean nether = progress.netherReached;
        var other = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-" + name + "-o"));
        var dying = join(h, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-" + name + "-d"));
        nobodyElseWasJustCastOut(h);
        progress.netherReached = false;   // players are only put together before the Nether
        BtcfPlayerData theirs = BtcfPlayerData.get(other);
        theirs.hasSpawn = true;
        theirs.spawnDimension = level.dimension().location().toString();
        theirs.spawnX = x;
        theirs.spawnZ = z;
        theirs.lastAssignTime = level.getGameTime();
        return new Pair(other, dying, x, z, nether);
    }

    /**
     * The sky base look reads four places about 5 blocks away, and its first one comes on a new player's first tick, when
     * the chunks around a respawn are still being made. Asking for one of them made the game wait for it.
     */
    @GameTest(template = "empty", batch = "btcf_respawn_skybase")
    public static void theSkyBaseLookNeverWaitsForAChunk(GameTestHelper h) {
        var level = h.getLevel();
        var source = level.getChunkSource();
        // not joined: moving a joined player makes the chunk by itself
        var p = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-skybase"));
        var far = new ChunkPos(1500, -1500);
        // asked for but not made yet, like the chunks around a player who has just arrived
        source.addRegionTicket(TicketType.FORCED, far, 2, far);
        source.getChunk(far.x, far.z, ChunkStatus.EMPTY, true);
        h.assertTrue(level.hasChunk(far.x, far.z) && source.getChunkNow(far.x, far.z) == null, "the chunk is not in the state needed");
        p.setPos(far.getMiddleBlockX(), 100, far.getMiddleBlockZ());
        io.github.neworangecatfish.btcf.nightmare.NightmareAchievementHooks.onSkybase(p);
        boolean made = source.getChunkNow(far.x, far.z) != null;
        source.removeRegionTicket(TicketType.FORCED, far, 2, far);
        h.assertTrue(!made, "the look made the game wait for the chunk");
        h.succeed();
    }

    /**
     * The drawn places are random, and other tests' players keep chunks loaded all over the ring, so a drawn place can be
     * ready at once and the click is then rightly not held. These tests use places far outside the ring instead, a
     * different one for each.
     */
    private static void placeFarAway(GameTestHelper h, ServerPlayer p, int which) {
        int x = 100_000 + which * 4_000;
        var columns = java.util.List.of(new BlockPos(x, 0, 100_000), new BlockPos(x, 0, 101_000), new BlockPos(x, 0, 102_000));
        h.assertTrue(!HardcoreSpawn.plannedColumns(p.getUUID()).isEmpty(), "no column was drawn");
        for (var column : columns) {
            h.assertTrue(h.getLevel().getChunkSource().getChunkNow(column.getX() >> 4, column.getZ() >> 4) == null,
                    "a far test place is already loaded: " + column);
        }
        HardcoreSpawn.replacePlannedColumns(p.getUUID(), columns);
    }

    /**
     * A player who dies next to someone who was just cast out is put beside them and does not wait. Players other tests
     * left online count as that someone, which made these tests fail now and then.
     */
    private static void nobodyElseWasJustCastOut(GameTestHelper h) {
        for (ServerPlayer other : h.getLevel().getServer().getPlayerList().getPlayers()) {
            BtcfPlayerData d = BtcfPlayerData.get(other);
            if (d != null) {
                d.lastAssignTime = 0;   // 0: never
            }
        }
    }

    /** A survival player joined through the server's own join code, with a connection that goes nowhere. */
    private static ServerPlayer join(GameTestHelper h, com.mojang.authlib.GameProfile profile) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, profile);
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        return p;
    }

    private static void click(net.minecraft.server.network.ServerGamePacketListenerImpl network) {
        network.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
    }

    private static boolean atOwnSpawn(ServerPlayer p) {
        BtcfPlayerData d = BtcfPlayerData.get(p);
        return d.hasSpawn && Math.abs(p.getX() - d.spawnX) < 1e-6 && Math.abs(p.getZ() - d.spawnZ) < 1e-6;
    }
}
