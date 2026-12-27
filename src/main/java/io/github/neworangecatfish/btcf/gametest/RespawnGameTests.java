package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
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
}
