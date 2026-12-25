package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.TradeData;
import io.github.neworangecatfish.btcf.villager.TradeManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The owner's answers of 2026-12-25: blaze health, skeleton arrows, the Merchant's last trades, beds in the End. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareAnswersGameTests {
    private static void on() {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
        NightmareState.skeletonVariantsEnabled = false;
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    @GameTest(template = "empty", batch = "answersBlaze")
    public static void blazesFollowNightmareHealth(GameTestHelper h) {
        try {
            on();
            for (NightmareStage stage : NightmareStage.values()) {
                NightmareState.force(stage, false, false);
                var blaze = h.spawnWithNoFreeWill(EntityType.BLAZE, 2, 2, 2);
                double want = 16 + 10 * stage.progress();
                h.assertTrue(blaze.getMaxHealth() == want && blaze.getHealth() == want, stage + ": " + blaze.getMaxHealth() + ", not " + want);
                blaze.discard();
            }
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "answersArrows")
    public static void skeletonArrowsHitByWorldStage(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        try {
            on();
            for (NightmareStage stage : NightmareStage.values()) {
                NightmareState.force(stage, false, false);
                var skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, 2, 2, 2);
                int plain = 0;
                for (int i = 0; i < 20; i++) {
                    Arrow arrow = new Arrow(level, skeleton);
                    level.addFreshEntity(arrow);
                    if (!arrow.isOnFire()) {
                        double want = MobScaling.skeletonArrowBaseDamage(stage.progress());
                        h.assertTrue(arrow.getBaseDamage() == want, stage + ": " + arrow.getBaseDamage() + ", not " + want);
                        int hit = (int) Math.ceil(1.6 * arrow.getBaseDamage());
                        h.assertTrue(hit == 4 + 2 * stage.progress(), stage + ": hits for " + hit);
                        plain++;
                    }
                    arrow.discard();
                }
                h.assertTrue(plain > 0, "some arrows do not catch fire");
                skeleton.discard();
            }
        } finally {
            off();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "answersTrades")
    public static void theMerchantSellsAHealingSplashAndBuckets(GameTestHelper h) {
        List<TradeData.Trade> trades = TradeManager.INSTANCE.profession("merchant").trades;
        TradeData.Trade goods = trades.stream().filter(t -> t.id().equals("level_5_goods")).findFirst().orElseThrow();
        TradeData.Trade healing = goods.variants().stream().filter(t -> t.id().equals("level_5_healing_splash")).findFirst().orElseThrow();
        var potion = BtcfVillager.roll(healing.output(), RandomSource.create(1));
        h.assertTrue(potion.is(Items.SPLASH_POTION) && potion.getCount() == 1 && PotionUtils.getPotion(potion) == Potions.STRONG_HEALING,
                "one splash potion of Healing II, got " + potion + " " + potion.getTag());
        h.assertTrue(healing.input().item().equals("minecraft:emerald") && healing.input().max() == 1, "for one emerald");
        TradeData.Trade fluids = trades.stream().filter(t -> t.id().equals("level_5_fluids")).findFirst().orElseThrow();
        var sold = fluids.variants().stream().map(t -> t.output().item()).sorted().toList();
        h.assertTrue(sold.equals(List.of("minecraft:lava_bucket", "minecraft:water_bucket")), "buckets of water and lava, got " + sold);
        h.assertTrue(BtcfConfig.meaDriedCrystals(), "M.E.A.'s dried End crystals are on by default");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "answersEndBed")
    public static void aBedInTheEndSleepsAndLeavesTheSpawnAlone(GameTestHelper h) {
        ServerLevel home = h.getLevel();
        ServerLevel end = home.getServer().getLevel(Level.END);
        ServerPlayer p = new ServerPlayer(home.getServer(), home, new GameProfile(UUID.randomUUID(), "btcf-endbed"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        home.getServer().getPlayerList().placeNewPlayer(conn, p);
        // far from the main island, so that nothing starts a dragon fight
        BlockPos foot = new BlockPos(2008, 90, 2008);
        // Going to the End may mark the world as having been there, which later tests would feel: put it back.
        WorldProgressData progress = WorldProgressData.get(home.getServer());
        boolean nether = progress.netherReached;
        boolean reached = progress.endReached;
        try {
            for (BlockPos at : BlockPos.betweenClosed(foot.offset(-3, -1, -3), foot.offset(3, 3, 3))) {
                end.setBlockAndUpdate(at, at.getY() < foot.getY() ? Blocks.END_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            end.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 18);
            end.setBlock(foot.north(), bed.setValue(BedBlock.PART, BedPart.HEAD), 18);
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(end, foot.getX() + 1.5, foot.getY(), foot.getZ() + 0.5, 0f, 0f);
            var click = new BlockHitResult(Vec3.atCenterOf(foot), Direction.UP, foot, false);

            NightmareState.forceEnabled(false);
            p.gameMode.useItemOn(p, end, p.getMainHandItem(), InteractionHand.MAIN_HAND, click);
            h.assertTrue(!p.isSleeping() && end.getBlockState(foot).is(Blocks.RED_BED), "without Nightmare it only refuses");

            NightmareState.forceEnabled(true);
            BlockPos before = p.getRespawnPosition();
            p.gameMode.useItemOn(p, end, p.getMainHandItem(), InteractionHand.MAIN_HAND, click);
            h.assertTrue(p.isSleeping(), "with Nightmare the player goes to sleep");
            h.assertTrue(p.getRespawnDimension() != Level.END && java.util.Objects.equals(p.getRespawnPosition(), before),
                    "and the spawn point stays where it was, not " + p.getRespawnPosition());
        } finally {
            NightmareState.forceEnabled(null);
            if (p.isSleeping()) {
                p.stopSleeping();
            }
            end.removeBlock(foot.north(), false);
            end.removeBlock(foot, false);
            home.getServer().getPlayerList().remove(p);
            progress.netherReached = nether;
            progress.endReached = reached;
            progress.setDirty();
            NightmareState.refresh(home.getServer());
        }
        h.succeed();
    }
}
