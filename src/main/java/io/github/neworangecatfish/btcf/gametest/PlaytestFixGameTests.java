package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.DaylightHostility;
import io.github.neworangecatfish.btcf.mob.KickBack;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Tests for the bugs of the owner's first playtest (2026-12-19). Run with tools/run_gametests.sh. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlaytestFixGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static Player survivalPlayer(GameTestHelper h, int x) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        Vec3 at = h.absoluteVec(new Vec3(x + 0.5, 1.0, 1.5));
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    /** A real server player in the level (mock players are not in the level's player list, so mobs never find them). */
    private static net.minecraft.server.level.ServerPlayer realPlayer(GameTestHelper h, int x) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new net.minecraft.server.level.ServerPlayer(server, level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "btcf-fix"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(x + 0.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    private static void drop(GameTestHelper h, net.minecraft.server.level.ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    private static boolean hasGoalOfPrefix(net.minecraft.world.entity.ai.goal.GoalSelector selector, String prefix) {
        return selector.getAvailableGoals().stream().anyMatch(g -> g.getGoal().getClass().getName().startsWith(prefix));
    }

    @GameTest(template = "empty")
    public static void spiderGoalsDoNotGiveUpInDaylight(GameTestHelper h) {
        Spider spider = h.spawn(EntityType.SPIDER, POS);
        String vanilla = "net.minecraft.world.entity.monster.Spider$";
        h.assertTrue(!hasGoalOfPrefix(spider.goalSelector, vanilla), "the light shy vanilla attack goal is gone");
        h.assertTrue(!hasGoalOfPrefix(spider.targetSelector, vanilla), "the light shy vanilla target goals are gone");
        h.assertTrue(spider.targetSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof NearestAttackableTargetGoal<?>),
                "a plain player target goal is there");
        h.assertTrue(!DaylightHostility.apply(spider), "a second pass changes nothing");
        h.succeed();
    }

    /** A spider next to a player picks the player as target whatever the light is (the vanilla goal needs light below 0.5). */
    @GameTest(template = "empty", batch = "playtestFixDay", timeoutTicks = 200)
    public static void spiderHuntsAPlayerAtNoon(GameTestHelper h) {
        long oldTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        var p = realPlayer(h, 4);
        Spider spider = h.spawn(EntityType.SPIDER, POS);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(spider.getTarget() == p, "the spider targets the player in daylight, target " + spider.getTarget()))
                .thenExecute(() -> {
                    h.getLevel().setDayTime(oldTime);
                    drop(h, p);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "playtestFixDay", timeoutTicks = 300)
    public static void skeletonsDoNotBurnInDaylight(GameTestHelper h) {
        long oldTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        h.getLevel().setWeatherParameters(6000, 0, false, false);
        // the mobs hang in the air well above the test area, clear of anything another test builds
        Skeleton skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 200, 1));
        skeleton.setNoGravity(true);
        skeleton.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        h.assertTrue(h.getLevel().canSeeSky(skeleton.blockPosition()), "the test spot sees the sky");
        // a zombie next to it proves the test would catch a burn: zombies still burn
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 200, 1));
        zombie.setNoGravity(true);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(zombie.isOnFire(), "control: a zombie still catches fire in the sun"))
                .thenExecute(() -> h.assertTrue(!skeleton.isOnFire(), "the skeleton is not on fire"))
                .thenExecute(() -> h.getLevel().setDayTime(oldTime))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void cowsAndHorsesKickBackOnceASecond(GameTestHelper h) {
        Player p = survivalPlayer(h, 2);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, POS);
        float before = p.getHealth();
        h.assertTrue(KickBack.kick(cow, p), "an adult cow kicks a player standing next to it");
        h.assertTrue(Math.abs(before - p.getHealth() - KickBack.COW_DAMAGE) < 0.01F, "7 damage, health went " + before + " to " + p.getHealth());
        h.assertTrue(!KickBack.kick(cow, p), "no second kick inside the cooldown");
        cow.getPersistentData().remove("btcf_last_kick");
        cow.setBaby(true);
        h.assertTrue(!cow.isBaby() || KickBack.damageOf(cow) > 0, "damage table has cows");
        var horse = h.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(1, 1, 3));
        h.assertTrue(KickBack.damageOf(horse) == KickBack.HORSE_DAMAGE, "horses kick for 3");
        h.assertTrue(KickBack.damageOf(h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 1, 3))) == 0, "pigs do not kick");
        h.succeed();
    }

    /** The real event path: a player hit on a cow gets kicked, and the cow runs away (vanilla panic). */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hitCowKicksBackAndRunsAway(GameTestHelper h) {
        Player p = survivalPlayer(h, 2);
        Cow cow = h.spawn(EntityType.COW, POS);
        float before = p.getHealth();
        Vec3 start = cow.position();
        cow.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
        h.assertTrue(p.getHealth() < before, "the player was kicked, health " + p.getHealth());
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(cow.position().distanceTo(start) > 1.5, "the cow ran off, moved " + cow.position().distanceTo(start)))
                .thenSucceed();
    }

    /** The real goal: a zombie near its target hops. Uses a batch of its own (and the creeper test another) because each forces Nightmare Mode on for several ticks and resets it when done. */
    @GameTest(template = "empty", batch = "playtestFixNightmare", timeoutTicks = 300)
    public static void realZombieLungesWithItsGoal(GameTestHelper h) {
        NightmareState.forceEnabled(true);
        // one level floor, so the height the hop is measured from stays right
        for (int x = 0; x <= 7; x++) {
            for (int z2 = 0; z2 <= 2; z2++) {
                h.setBlock(new BlockPos(x, 0, z2), net.minecraft.world.level.block.Blocks.STONE);
                for (int y = 1; y <= 3; y++) {
                    h.setBlock(new BlockPos(x, y, z2), net.minecraft.world.level.block.Blocks.AIR);
                }
            }
        }
        var p = realPlayer(h, 6); // 5 blocks away, inside the lunge range but far enough that the zombie walks for a while with a path
        // no random Nightmare loadout: a zombie that rolls a weapon never lunges, and a Shadow Zombie swap removes it
        NightmareState.zombieVariantsEnabled = false;
        Zombie z = h.spawn(EntityType.ZOMBIE, POS);
        NightmareState.zombieVariantsEnabled = true;
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        z.setTarget(p);
        // the hop is measured from where the zombie stands, not from where it spawned: the lunge is only 0.6 blocks high
        double[] groundY = {Double.NaN};
        h.startSequence()
                .thenWaitUntil(() -> {
                    z.setTarget(p);
                    h.assertTrue(z.onGround(), "the zombie landed, y " + z.getY());
                })
                .thenExecute(() -> groundY[0] = z.getY())
                .thenWaitUntil(() -> {
                    // once it has reached the player it has no path left and never lunges again, and in time it kills the player:
                    // keep the player alive and send the zombie back to run up again
                    p.setHealth(p.getMaxHealth());
                    if (h.getTick() % 60 == 0) {
                        Vec3 start = h.absoluteVec(Vec3.atBottomCenterOf(POS));
                        z.teleportTo(start.x, start.y, start.z);
                    }
                    z.setTarget(p);
                    var v = z.getDeltaMovement();
                    // the horizontal speed tells a lunge (0.8 at take off) from an ordinary jump over a ledge
                    h.assertTrue(z.getY() > groundY[0] + 0.15 && Math.hypot(v.x, v.z) > 0.3,
                            "the zombie lunged, y " + z.getY() + " from " + groundY[0] + ", speed " + Math.hypot(v.x, v.z)
                            + ", at " + z.position() + ", onGround " + z.onGround() + ", target " + z.getTarget() + ", navDone " + z.getNavigation().isDone()
                            + ", goals " + z.goalSelector.getRunningGoals().map(g -> g.getGoal().getClass().getSimpleName()).toList());
                })
                .thenExecute(() -> {
                    NightmareState.forceEnabled(null);
                    drop(h, p);
                })
                .thenSucceed();
    }
}
