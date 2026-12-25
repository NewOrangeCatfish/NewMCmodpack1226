package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW exhaustion costs vanilla does not have: walking, swimming, hitting, being hurt and food poisoning. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityHungerGameTests {

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-hunger"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        // a fresh player is invulnerable for 60 ticks, which would swallow the damage test
        for (int i = 0; i < 61; i++) {
            p.tick();
        }
        return p;
    }

    private static float exhaustion(ServerPlayer p) {
        return BtcfPlayerData.get(p).hunger.exhaustion();
    }

    private static void expect(GameTestHelper h, ServerPlayer p, float before, float cost, String what) {
        float got = exhaustion(p) - before;
        h.assertTrue(Math.abs(got - cost) < 1e-4f, what + " cost " + got + " exhaustion, expected " + cost);
    }

    @GameTest(template = "empty", batch = "parityhunger")
    public static void walkingSwimmingHittingAndDamageCostWhatBtwCharges(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        try {
            float multiplier = 1f; // the default mode, standard
            p.setOnGround(true);
            float before = exhaustion(p);
            p.checkMovementStatistics(3.0, 0.0, 4.0);
            expect(h, p, before, 0.05f, "walking 5 blocks");

            p.setSprinting(true);
            before = exhaustion(p);
            p.checkMovementStatistics(3.0, 0.0, 4.0);
            expect(h, p, before, 0.5f * multiplier, "sprinting 5 blocks");
            p.setSprinting(false);

            Zombie target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 2);
            p.resetAttackStrengthTicker();
            before = exhaustion(p);
            p.attack(target);
            expect(h, p, before, 0.3f, "hitting a zombie");

            before = exhaustion(p);
            boolean hurt = p.hurt(p.damageSources().cactus(), 1f);
            h.assertTrue(hurt, "the cactus did not hurt");
            expect(h, p, before, 0.3f, "a cactus prick");
        } finally {
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "parityhungerpoison", timeoutTicks = 60)
    public static void foodPoisoningDrainsAtBtwRate(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 0));
        // The mock connection is never ticked, so run the player's own tick by hand.
        float before = exhaustion(p);
        float foodBefore = BtcfPlayerData.get(p).hunger.food();
        for (int i = 0; i < 100; i++) {
            p.doTick();
        }
        float spent = (foodBefore - BtcfPlayerData.get(p).hunger.food()) * 1.33f + exhaustion(p) - before;
        h.getLevel().getServer().getPlayerList().remove(p);
        // 100 ticks at 0.025; the natural 0.5 per 600 ticks may land inside the window
        h.assertTrue(spent > 2.3f && spent < 3.1f, "100 ticks of food poisoning cost " + spent + " exhaustion, expected about 2.5");
        h.succeed();
    }
}
