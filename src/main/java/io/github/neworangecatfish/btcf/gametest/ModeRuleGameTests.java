package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.difficulty.ModeEvents;
import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import io.github.neworangecatfish.btcf.mixin.AbstractSkeletonAccessor;
import io.github.neworangecatfish.btcf.mixin.RangedBowAttackGoalAccessor;
import io.github.neworangecatfish.btcf.mob.KickBack;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.torch.InfiniteTorchBlock;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The BTW difficulty mode rules that did nothing before. Each test switches {@link ModeRules} to a mode and puts the world's
 * own mode back at the end; they share one batch each, because the switches are global.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModeRuleGameTests {
    private static void mode(String id) {
        ModeRules.apply(DifficultyModes.get().byId(id));
    }

    private static void restore(GameTestHelper h) {
        ModeRules.apply(DifficultyData.current(h.getLevel().getServer()));
    }

    private static ServerPlayer survivalPlayer(GameTestHelper h, double x, double y, double z) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        server.setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-mode"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        move(h, p, x, y, z);
        return p;
    }

    private static void move(GameTestHelper h, ServerPlayer p, double x, double y, double z) {
        Vec3 at = h.absoluteVec(new Vec3(x, y, z));
        p.teleportTo(h.getLevel(), at.x, at.y, at.z, 0f, 0f);
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    private static net.minecraft.world.phys.AABB around(GameTestHelper h) {
        return new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(8, 8, 8)));
    }

    /** Removes the mobs, so none is left to walk into (or be picked by) a later test. */
    private static void clear(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(Mob.class, around(h).inflate(4.0)).forEach(net.minecraft.world.entity.Entity::discard);
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        }
    }

    private static void wall(GameTestHelper h, int x) {
        for (int y = 2; y < 6; y++) {
            for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
    }

    private static double follow(Mob mob) {
        return mob.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue();
    }

    @GameTest(template = "empty", batch = "mode_follow")
    public static void followDistancesAndBlastToughnessFollowTheMode(GameTestHelper h) {
        floor(h);
        try {
            mode("btw:standard");
            Zombie calm = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
            h.assertTrue(follow(calm) == 16.0, "Standard zombies notice from 16 blocks, was " + follow(calm));
            Zombie stone = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.STONE_ZOMBIE.get(), new BlockPos(2, 2, 3));
            h.assertTrue(follow(stone) == 16.0, "Nightmare's Stone Zombie keeps the same, was " + follow(stone));
            mode("btw:hostile");
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 4));
            Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(4, 2, 2));
            Skeleton s = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(4, 2, 4));
            h.assertTrue(follow(z) == 40.0 && follow(c) == 40.0 && follow(s) == 56.0,
                    "Hostile: 40, 40 and 56, was " + follow(z) + " " + follow(c) + " " + follow(s));
            float radius = ((RangedBowAttackGoalAccessor) ((AbstractSkeletonAccessor) s).btcf$getBowGoal()).btcf$getAttackRadiusSqr();
            h.assertTrue(Math.abs(radius - 52.5F * 52.5F) < 0.1F, "a Hostile skeleton shoots from 52.5 blocks, radius squared " + radius);
            float before = c.getHealth();
            c.hurt(h.getLevel().damageSources().explosion(null, null), 8.0F);
            h.assertTrue(Math.abs(before - c.getHealth() - 4.0F) < 0.01F, "a blast does half to a Hostile creeper, did " + (before - c.getHealth()));
        } finally {
            restore(h);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mode_height")
    public static void aZombieDoesNotNoticeAPlayerFarAboveIt(GameTestHelper h) {
        floor(h);
        ServerPlayer p = survivalPlayer(h, 5.5, 2.0, 5.5);
        try {
            mode("btw:standard");
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
            h.assertTrue(notices(z), "a player on the same floor is noticed");
            h.setBlock(new BlockPos(5, 7, 5), Blocks.STONE);
            move(h, p, 5.5, 8.0, 5.5);
            h.assertTrue(!notices(z), "6 blocks up is out of sight on Standard");
            mode("btw:hostile");
            h.assertTrue(notices(z), "Hostile looks 15 blocks up");
        } finally {
            restore(h);
            leave(h, p);
        }
        clear(h);
        h.succeed();
    }

    private static boolean notices(Zombie z) {
        var goal = new NearestAttackableTargetGoal<>(z, Player.class, false);
        for (int i = 0; i < 300; i++) {
            if (goal.canUse()) return true;
        }
        return false;
    }

    @GameTest(template = "empty", batch = "mode_wall")
    public static void onHostileAWalledOffCreeperBlowsAndABurningSkeletonShoots(GameTestHelper h) {
        floor(h);
        wall(h, 4);
        ServerPlayer p = survivalPlayer(h, 5.5, 2.0, 2.5);
        try {
            mode("btw:hostile");
            Creeper c = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(2, 2, 2));
            c.setTarget(p);
            c.getPersistentData().putInt("btcf_creeper_patience", 2);
            ModeEvents.creeperPatience(c);
            h.assertTrue(!c.isIgnited(), "one point of patience left");
            ModeEvents.creeperPatience(c);
            h.assertTrue(c.isIgnited(), "out of patience, it lights its own fuse");
            c.discard();

            Skeleton s = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 2, 5));
            s.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            s.setTarget(p);
            h.assertTrue(!ModeEvents.shootBlindWhileBurning(s), "not burning, no blind shot");
            s.setSecondsOnFire(8);
            h.assertTrue(ModeEvents.shootBlindWhileBurning(s), "burning, it shoots through the wall's direction");
        } finally {
            restore(h);
            leave(h, p);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mode_kick")
    public static void kicksAreWeakerOnRelaxedAndGoneOnClassic(GameTestHelper h) {
        floor(h);
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        // a mock player: a freshly joined real one cannot be hurt for three seconds
        Player p = h.makeMockPlayer();
        Vec3 at = h.absoluteVec(new Vec3(3.5, 2.0, 3.5));
        p.moveTo(at.x, at.y, at.z);
        try {
            Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 3));
            mode("btw:classic");
            h.assertTrue(!KickBack.kick(cow, p), "Classic cows do not kick");
            mode("btw:relaxed");
            float before = p.getHealth();
            h.assertTrue(KickBack.kick(cow, p), "Relaxed cows kick");
            float lost = before - p.getHealth();
            h.assertTrue(Math.abs(lost - 3.0F) < 0.01F, "half of 7, in whole points: 3, lost " + lost);
        } finally {
            restore(h);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mode_fire", timeoutTicks = 100)
    public static void hostileCampfiresAreStampedOutAndTorchesAndBurningMobsSpreadFire(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        floor(h);
        try {
            mode("btw:hostile");
            BlockPos rel = new BlockPos(2, 2, 2);
            h.setBlock(rel, BtcfBlocks.get("campfire"));
            BlockEntity be = level.getBlockEntity(h.absolutePos(rel));
            CompoundTag lit = new CompoundTag();
            lit.putBoolean("Lit", true);
            lit.putInt("Burn", 2000);
            be.load(lit);
            var fire = (io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity) be;
            fire.refreshState();
            var property = io.github.neworangecatfish.btcf.heat.block.CampfireBlock.LEVEL;
            h.assertTrue(h.getBlockState(rel).getValue(property) > 0, "the fire burns");
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, rel);
            BlockState state = h.getBlockState(rel);
            state.entityInside(level, h.absolutePos(rel), z);
            h.assertTrue(z.isOnFire(), "walking in sets you alight");
            h.assertTrue(h.getBlockState(rel).getValue(property) == 0, "and stamps the fire out");
            z.discard();

            // a torch below a plank ceiling
            BlockPos torch = new BlockPos(5, 2, 5);
            h.setBlock(torch.above(2), Blocks.OAK_PLANKS);
            mode("btw:relaxed");
            for (int i = 0; i < 2000; i++) InfiniteTorchBlock.flare(level, h.absolutePos(torch));
            h.assertTrue(h.getBlockState(torch.above()).isAir(), "no torch fires on Relaxed");
            mode("btw:standard");
            for (int i = 0; i < 2000 && h.getBlockState(torch.above()).isAir(); i++) InfiniteTorchBlock.flare(level, h.absolutePos(torch));
            h.assertTrue(h.getBlockState(torch.above()).is(Blocks.FIRE), "Standard torches can light what is above them");
            h.setBlock(torch.above(), Blocks.AIR);

            // a burning mob beside a plank
            BlockPos plank = new BlockPos(6, 2, 2);
            h.setBlock(plank, Blocks.OAK_PLANKS);
            Zombie burning = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 2));
            mode("btw:hostile");
            for (int i = 0; i < 400; i++) ModeEvents.setFiresAround(level, burning);
            boolean caught = net.minecraft.core.BlockPos.betweenClosedStream(burning.getBoundingBox().inflate(0.1))
                    .anyMatch(at -> level.getBlockState(at).is(Blocks.FIRE));
            h.assertTrue(caught, "a burning mob lights the space next to the plank");
            burning.discard();
            net.minecraft.core.BlockPos.betweenClosedStream(around(h)).forEach(at -> {
                if (level.getBlockState(at).is(Blocks.FIRE)) level.removeBlock(at, false);
            });
            h.setBlock(plank, Blocks.AIR);
        } finally {
            restore(h);
        }
        clear(h);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mode_lightning", timeoutTicks = 100)
    public static void relaxedLightningLightsNoFire(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        floor(h);
        mode("btw:relaxed");
        strike(h, new Vec3(2.5, 2.0, 2.5));
        h.runAfterDelay(20, () -> {
            boolean burning = h.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.FIRE);
            mode("btw:standard");
            strike(h, new Vec3(5.5, 2.0, 5.5));
            h.runAfterDelay(20, () -> {
                boolean lit = h.getBlockState(new BlockPos(5, 2, 5)).is(Blocks.FIRE);
                net.minecraft.core.BlockPos.betweenClosedStream(around(h)).forEach(at -> {
                    if (level.getBlockState(at).is(Blocks.FIRE)) level.removeBlock(at, false);
                });
                restore(h);
                h.assertTrue(!burning, "no fire from Relaxed lightning");
                h.assertTrue(lit, "Standard lightning starts a fire");
                clear(h);
                h.succeed();
            });
        });
    }

    private static void strike(GameTestHelper h, Vec3 rel) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(h.getLevel());
        bolt.moveTo(h.absoluteVec(rel));
        h.getLevel().addFreshEntity(bolt);
    }

    @GameTest(template = "empty", batch = "mode_nether", timeoutTicks = 100)
    public static void ghastFireAngersPigmenAtThePlayer(GameTestHelper h) {
        floor(h);
        ServerPlayer p = survivalPlayer(h, 6.5, 2.0, 6.5);
        mode("btw:standard");
        ZombifiedPiglin one = h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(2, 2, 2));
        ZombifiedPiglin friend = h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(2, 2, 5));
        one.hurt(h.getLevel().damageSources().explosion(null, null), 2.0F);
        h.runAfterDelay(5, () -> {
            boolean both = p.getUUID().equals(one.getPersistentAngerTarget()) && p.getUUID().equals(friend.getPersistentAngerTarget());
            restore(h);
            one.discard();
            friend.discard();
            leave(h, p);
            h.assertTrue(both, "both pigmen blame the nearest player");
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "mode_wither_skeleton")
    public static void onHostileSomeLowSkeletonsAreWitherSkeletons(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        floor(h);
        WorldProgressData data = WorldProgressData.get(level.getServer());
        boolean reached = data.netherReached;
        try {
            mode("btw:hostile");
            BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
            h.assertTrue(at.getY() < 50, "the test arena is below height 50");
            data.netherReached = false;
            h.assertTrue(!spawnsWither(level, at, 100), "none before the Nether has been visited");
            data.netherReached = true;
            h.assertTrue(spawnsWither(level, at, 300), "one in eight after it");
        } finally {
            data.netherReached = reached;
            restore(h);
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.WitherSkeleton.class, around(h))
                    .forEach(net.minecraft.world.entity.Entity::discard);
        }
        clear(h);
        h.succeed();
    }

    private static boolean spawnsWither(ServerLevel level, BlockPos at, int tries) {
        for (int i = 0; i < tries; i++) {
            Skeleton s = EntityType.SKELETON.create(level);
            s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
            ForgeEventFactory.onFinalizeSpawn(s, level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null, null);
            if (s.isSpawnCancelled()) return true;
        }
        return false;
    }

    @GameTest(template = "empty", batch = "mode_enderman")
    public static void aHostileEndermanTakesThePlayerWithIt(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        floor(h);
        ServerPlayer p = survivalPlayer(h, 1.5, 2.0, 1.5);
        try {
            mode("btw:hostile");
            EnderMan e = h.spawnWithNoFreeWill(EntityType.ENDERMAN, new BlockPos(4, 2, 4));
            e.setTarget(p);
            Vec3 from = p.position();
            for (int i = 0; i < 20 && p.position().distanceTo(from) < 0.1; i++) ModeEvents.dragAlong(e);
            h.assertTrue(p.position().distanceTo(from) > 0.1, "the player was moved");
            h.assertTrue(Math.abs(p.getX() - e.getX()) <= 16 && Math.abs(p.getZ() - e.getZ()) <= 16, "to near the enderman");
            e.discard();
        } finally {
            restore(h);
            leave(h, p);
        }
        clear(h);
        h.succeed();
    }
}
