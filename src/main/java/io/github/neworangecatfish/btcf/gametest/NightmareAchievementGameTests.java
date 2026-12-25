package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.SinRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareAchievementHooks;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Nightmare Mode achievement hooks. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareAchievementGameTests {

    /** Every achievement the hooks fire by name must exist, or the event goes nowhere. */
    @GameTest(template = "empty", batch = "nmAchievementHooks")
    public static void hookedAchievementsExistAndUnlock(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getAdvancements();
        for (String path : new String[] {"sinner", "beacon_all", "lust", "greed", "pride", "sloth", "gluttony", "wrath", "envy",
                "beacon_spider", "kill_eclipse_animal", "snowball_mob_kill", "nightmare_merchant_level_5"}) {
            boolean found = manager.getAllAdvancements().stream().anyMatch(a -> a.getId().getNamespace().equals("btcf_nightmare")
                    && a.getId().getPath().endsWith("/" + path));
            helper.assertTrue(found, "no advancement " + path);
        }
        var level = helper.getLevel();
        var server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-nm-ach"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        try {
            Advancement sloth = manager.getAllAdvancements().stream()
                    .filter(a -> a.getId().getNamespace().equals("btcf_nightmare") && a.getId().getPath().endsWith("/sloth"))
                    .findFirst().orElseThrow();
            NightmareAchievementHooks.check(p, SinRules.SLOTH_TICKS - 1, 0);
            helper.assertTrue(!p.getAdvancements().getOrStartProgress(sloth).isDone(), "not yet slothful");
            NightmareAchievementHooks.check(p, SinRules.SLOTH_TICKS, 0);
            helper.assertTrue(p.getAdvancements().getOrStartProgress(sloth).isDone(), "48000 ticks in bed unlocks Sloth");
        } finally {
            server.getPlayerList().remove(p);
        }
        helper.succeed();
    }
}
