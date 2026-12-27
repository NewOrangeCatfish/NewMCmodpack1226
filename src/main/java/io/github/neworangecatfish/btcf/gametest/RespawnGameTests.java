package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.github.neworangecatfish.btcf.spawn.HardcoreSpawn;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerPlayer;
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
        var respawn = new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN);
        p.kill();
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
        BtcfPlayerData.get(a).lastAssignTime = 0;
        BtcfPlayerData.get(b).lastAssignTime = 0;
        a.kill();
        b.kill();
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
        BtcfPlayerData.get(first).lastAssignTime = 0;
        first.kill();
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
