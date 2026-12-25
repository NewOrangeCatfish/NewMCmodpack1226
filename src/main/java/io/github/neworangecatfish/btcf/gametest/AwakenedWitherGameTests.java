package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.underworld.AwakenedRitual;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.mob.AwakenedEvents;
import io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither;
import io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The Awakened Wither: its build, its two phases, what can hurt it and what it does to players. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AwakenedWitherGameTests {
    private static final BlockPos HIGH = new BlockPos(1, 30, 1);

    /** One that has finished gathering itself, hanging still. */
    private static AwakenedWither awake(GameTestHelper h) {
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(HIGH));
        var progress = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(h.getLevel().getServer());
        boolean before = progress.witherSummoned;
        AwakenedWither wither = AwakenedWither.summon(h.getLevel(), at.x, at.y, at.z);
        h.assertTrue(progress.witherSummoned == before, "it must not move the world on");
        wither.introStep(h.getLevel(), 0);
        return wither;
    }

    private static void clear(GameTestHelper h) {
        AABB around = new AABB(h.absolutePos(HIGH)).inflate(64.0);
        h.getLevel().getEntitiesOfClass(Entity.class, around, e -> e instanceof AwakenedWither || e instanceof WitherSkull
                || e instanceof ItemEntity || e.getPersistentData().getBoolean(AwakenedWither.SUMMONED_TAG)).forEach(Entity::discard);
    }

    @GameTest(template = "empty", batch = "awakenedRitual")
    public static void theBuildCallsItButOnlyInTheShadowRealm(GameTestHelper h) {
        for (int x = 0; x < 3; x++) {
            h.setBlock(HIGH.offset(x, 0, 0), UnderworldBlocks.VOID_STONE.get());
            h.setBlock(HIGH.offset(x, 1, 0), EndgameRegistry.INFUSED_SKULL.get());
        }
        h.setBlock(HIGH.offset(1, -1, 0), UnderworldBlocks.VOID_STONE.get());
        BlockPos head = h.absolutePos(HIGH.offset(2, 1, 0));
        NightmareState.forceEnabled(true);
        try {
            h.assertTrue(!AwakenedRitual.attempt(h.getLevel(), head), "nothing happens in the overworld");
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.assertTrue(AwakenedRitual.build(h.getLevel(), head), "the build itself is read");
        var found = h.getLevel().getEntitiesOfClass(AwakenedWither.class, new AABB(head).inflate(4.0));
        h.assertTrue(found.size() == 1 && found.get(0).getInvulnerableTicks() == AwakenedWither.INTRO_TICKS
                && found.get(0).getHealth() == 20.0F, "one, gathering itself at a twentieth of its health");
        h.assertTrue(h.getBlockState(HIGH).isAir() && h.getBlockState(HIGH.offset(1, -1, 0)).isAir(), "the build is used up");
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "awakenedPhases", timeoutTicks = 400)
    public static void itChangesPhaseInsteadOfDying(GameTestHelper h) {
        AwakenedWither wither = awake(h);
        Player player = h.makeMockPlayer();
        h.assertTrue(wither.phase() == AwakenedWither.FIRST && wither.showing() && !wither.isPowered(), "awake, first phase");
        wither.setHealth(wither.getMaxHealth());
        wither.hurt(player.damageSources().playerAttack(player), 100.0F);
        float lost = wither.getMaxHealth() - wither.getHealth();
        h.assertTrue(lost > 0 && lost <= AwakenedWither.DAMAGE_CAP, "no hit takes more than 20, took " + lost);
        wither.setHealth(2.0F);
        wither.invulnerableTime = 0;
        h.assertTrue(!wither.hurt(player.damageSources().playerAttack(player), 20.0F), "the last blow is turned");
        h.assertTrue(wither.phase() == AwakenedWither.CHANGING && wither.getHealth() == 400.0F && wither.isInvisible(),
                "it heals in full and is gone, health " + wither.getHealth());
        wither.invulnerableTime = 0;
        h.assertTrue(!wither.hurt(player.damageSources().playerAttack(player), 20.0F), "nothing reaches it while it changes");
        h.succeedWhen(() -> {
            h.assertTrue(wither.phase() == AwakenedWither.SECOND, "still changing");
            h.assertTrue(wither.showing() && wither.isPowered(), "back, armoured");
            wither.invulnerableTime = 0;
            var arrow = new net.minecraft.world.entity.projectile.Arrow(h.getLevel(), player);
            h.assertTrue(wither.hurt(player.damageSources().arrow(arrow, player), 10.0F), "arrows still find it");
            clear(h);
        });
    }

    @GameTest(template = "empty", batch = "awakenedDrain")
    public static void itsDrainAndSkullsHitAsTheSourceSays(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        float before = player.getMaxHealth();
        AwakenedWither.drain(player);
        AwakenedWither.drain(player);
        h.assertTrue(player.getMaxHealth() == before - 2.0F && player.getHealth() <= player.getMaxHealth(), "two points gone");
        AwakenedWither wither = awake(h);
        WitherSkull skull = new WitherSkull(h.getLevel(), wither, 0.0, -1.0, 0.0);
        var source = player.damageSources().witherSkull(skull, wither);
        h.assertTrue(ForgeHooks.onLivingHurt(player, source, 8.0F) == 18.0F, "18 from its skulls");
        skull.getPersistentData().putBoolean(AwakenedWither.RAIN_TAG, true);
        h.assertTrue(ForgeHooks.onLivingHurt(player, source, 8.0F) == 55.0F, "55 from the rain");
        NightmareState.forceEnabled(true);
        try {
            h.assertTrue(!wither.getPersistentData().contains("btcf_wither_timer") && wither.getArmorValue() == 10,
                    "the Wither's own Nightmare rules leave it alone");
        } finally {
            NightmareState.forceEnabled(null);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "awakenedCancer", timeoutTicks = 100)
    public static void cancerModeDoesNotSendItAway(GameTestHelper h) {
        // Cancer Mode removes a Wither with no target below height 63; this one is often without one
        io.github.neworangecatfish.btcf.nightmare.NightmareToggles.forceModes(null, true, null);
        AwakenedWither wither = awake(h);
        wither.setNoAi(true);
        h.runAfterDelay(20, () -> {
            boolean there = wither.isAlive();
            io.github.neworangecatfish.btcf.nightmare.NightmareToggles.forceModes(null, null, null);
            clear(h);
            h.assertTrue(there, "it stayed");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "awakenedDeath", timeoutTicks = 100)
    public static void itLeavesTheAwakenedStar(GameTestHelper h) {
        AwakenedWither wither = awake(h);
        AABB around = wither.getBoundingBox().inflate(8.0);
        wither.kill();
        h.succeedWhen(() -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, around);
            h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(UnderworldMobs.AWAKENED_STAR.get())), "the star");
            h.assertTrue(drops.stream().noneMatch(e -> e.getItem().is(Items.NETHER_STAR)), "and no nether star");
            clear(h);
        });
    }

    @GameTest(template = "empty", batch = "awakenedAttacks", timeoutTicks = 3000)
    public static void itAttacksAndHoldsItsPreyBackMeanwhile(GameTestHelper h) {
        var server = h.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf_prey"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, player);
        player.setGameMode(GameType.SURVIVAL);
        // nothing hurts it: the test is about the Wither
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 4));
        h.setBlock(HIGH.offset(0, -10, 0), Blocks.BEDROCK);
        Vec3 stand = Vec3.atBottomCenterOf(h.absolutePos(HIGH.offset(0, -9, 0)));
        player.teleportTo(stand.x, stand.y, stand.z);
        AwakenedWither wither = awake(h);
        boolean[] seen = new boolean[1];
        h.onEachTick(() -> {
            player.teleportTo(stand.x, stand.y, stand.z);
            if (!wither.showing() && AwakenedWither.holdsBack(player)) {
                seen[0] = true;
                var broken = new net.minecraftforge.event.level.BlockEvent.BreakEvent(h.getLevel(),
                        h.absolutePos(HIGH.offset(0, -10, 0)), Blocks.BEDROCK.defaultBlockState(), player);
                h.assertTrue(net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(broken), "no digging while it is gone");
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(seen[0], "no attack yet");
            wither.discard();
            clear(h);
            server.getPlayerList().remove(player);
        });
    }
}
