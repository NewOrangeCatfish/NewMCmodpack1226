package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchCreeper;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Headless tests of the safe Glitch Creeper. Own batch, so the shared Nightmare switches are not touched by other tests. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GlitchGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void off() {
        NightmareState.forceMoreVariants(null);
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    @GameTest(template = "empty", batch = "glitchCreeper")
    public static void glitchCreeperHasNightmareStatsAndNoBlast(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            GlitchCreeper c = helper.spawnWithNoFreeWill(GlitchMobs.GLITCH_CREEPER.get(), POS);
            helper.assertTrue(Math.abs(c.getMaxHealth() - 20.0F) < 1e-3, "health 16 + 2 per stage (stage 2): " + c.getMaxHealth());
            helper.assertTrue(!c.isPowered(), "never charged");
        } finally {
            off();
        }
        helper.succeed();
    }

    /** A real server player with a connection, placed the way the project's other tests do (a bare ServerPlayer leaks and broke unrelated tests, ran). */
    private static ServerPlayer realPlayer(GameTestHelper h, net.minecraft.network.Connection[] connOut) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-glitch"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        connOut[0] = conn;
        return p;
    }

    @GameTest(template = "empty", batch = "glitchCreeper")
    public static void glitchBlastScaresButNeverHurtsOrKicksTheTarget(GameTestHelper helper) {
        var conn = new net.minecraft.network.Connection[1];
        ServerPlayer player = realPlayer(helper, conn);
        try {
            float before = player.getHealth();
            GlitchCreeper c = helper.spawnWithNoFreeWill(GlitchMobs.GLITCH_CREEPER.get(), POS);
            List<ServerPlayer> hit = new ArrayList<>();
            c.sink = (p, seed) -> hit.add(p);
            c.setTarget(player);
            c.variantExplode();
            helper.assertTrue(hit.size() == 1 && hit.get(0) == player, "the target got the scare exactly once");
            helper.assertTrue(player.getHealth() == before, "health untouched (the original set it to a random value)");
            helper.assertTrue(c.isRemoved(), "the creeper is gone after the fuse");
            helper.assertTrue(conn[0].isConnected() && !player.hasDisconnected(), "the player is still connected (the original kicked them)");
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "glitchCreeper")
    public static void glitchCreeperNeedsMoreVariants(GameTestHelper helper) {
        try {
            NightmareState.forceEnabled(true);
            var level = helper.getLevel();
            BlockPos p = helper.absolutePos(POS);
            NightmareState.forceMoreVariants(false);
            for (int i = 0; i < 200; i++) {
                helper.assertTrue(!GlitchCreeper.checkSpawnRules(GlitchMobs.GLITCH_CREEPER.get(), level, MobSpawnType.NATURAL, p, level.getRandom()),
                        "no glitch creeper without More Variants");
            }
            NightmareState.forceEnabled(false);
            NightmareState.forceMoreVariants(true);
            for (int i = 0; i < 200; i++) {
                helper.assertTrue(!GlitchCreeper.checkSpawnRules(GlitchMobs.GLITCH_CREEPER.get(), level, MobSpawnType.NATURAL, p, level.getRandom()),
                        "no glitch creeper without Nightmare Mode");
            }
        } finally {
            off();
        }
        helper.succeed();
    }
}
