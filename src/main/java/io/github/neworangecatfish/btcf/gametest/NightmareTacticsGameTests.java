package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.mixin.AbstractSkeletonAccessor;
import io.github.neworangecatfish.btcf.mixin.RangedBowAttackGoalAccessor;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.CreeperGhast;
import io.github.neworangecatfish.btcf.mob.FireSpider;
import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.SkeletonTactics;
import io.github.neworangecatfish.btcf.nightmare.SpiderShots;
import io.github.neworangecatfish.btcf.nightmare.WitherEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nightmare Mode skeleton, ghast, spider and Wither tricks (nm041, nm052, nm053, nm057, nm059). One batch per test: they force
 * the global Nightmare state.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareTacticsGameTests {
    /** Nightmare on, without the random swaps that would replace a spawned spider or skeleton with another kind. */
    private static void on() {
        NightmareState.forceEnabled(true);
        NightmareState.witherSwapEnabled = false;
    }

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static Player playerAt(GameTestHelper helper, Vec3 relative) {
        Player p = helper.makeMockPlayer();
        Vec3 at = helper.absoluteVec(relative);
        p.setPos(at.x, at.y, at.z);
        return p;
    }

    private static <T extends net.minecraft.world.entity.Entity> int count(GameTestHelper helper, Class<T> type, net.minecraft.world.entity.Entity around) {
        var found = helper.getLevel().getEntitiesOfClass(type, new AABB(around.blockPosition()).inflate(6.0D));
        found.forEach(net.minecraft.world.entity.Entity::discard);
        return found.size();
    }

    @GameTest(template = "empty", batch = "nmSkeletonJump")
    public static void skeletonsJumpToShootOverCover(GameTestHelper helper) {
        try {
            on();
            for (int y = 1; y <= 2; y++) {
                helper.setBlock(new BlockPos(3, y, 2), Blocks.STONE);
            }
            Skeleton s = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 1, 2));
            s.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            Player p = playerAt(helper, new Vec3(5.5, 1.0, 2.5));
            helper.assertTrue(SkeletonTactics.coverOnly(s, p), "the wall hides the player but not from one block up");
            boolean jumped = false;
            int ticks = 0;
            while (!jumped && ticks < 80) {
                s.setOnGround(true);
                jumped = SkeletonTactics.step(s, p);
                ticks++;
            }
            helper.assertTrue(jumped && ticks == 60, "jumps after 60 ticks, took " + ticks);
            helper.assertTrue(Math.abs(s.getDeltaMovement().y - 0.45) < 1.0e-6, "jump speed 0.45, was " + s.getDeltaMovement().y);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSkeletonVolley")
    public static void skeletonsShootMoreArrowsOnABloodMoon(GameTestHelper helper) {
        try {
            on();
            Skeleton s = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 3));
            s.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            Player p = playerAt(helper, new Vec3(5.5, 1.0, 3.5));
            count(helper, AbstractArrow.class, s);
            for (int i = 0; i < 20; i++) {
                s.performRangedAttack(p, 1.0F);
            }
            int plain = count(helper, AbstractArrow.class, s);
            helper.assertTrue(plain == 20, "one arrow a shot without a Blood Moon, was " + plain);
            NightmareState.force(NightmareStage.PRE_HARDMODE, true, false);
            for (int i = 0; i < 40; i++) {
                s.performRangedAttack(p, 1.0F);
            }
            int moon = count(helper, AbstractArrow.class, s);
            helper.assertTrue(moon > 40 && moon <= 120, "1 to 3 arrows a shot on a Blood Moon, 40 shots gave " + moon);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSkeletonBow")
    public static void skeletonsShootFasterAndFartherByStage(GameTestHelper helper) {
        try {
            on();
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            Skeleton s = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(3, 1, 3));
            s.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            var bow = (RangedBowAttackGoalAccessor) ((AbstractSkeletonAccessor) s).btcf$getBowGoal();
            helper.assertTrue(bow.btcf$getAttackRadiusSqr() == 27.0F * 27.0F, "bow range 27 after the Dragon, " + bow.btcf$getAttackRadiusSqr());
            int pause = bow.btcf$getAttackIntervalMin();
            helper.assertTrue(pause >= 20 && pause <= 24, "a shot every 40 to 44 ticks, pause " + pause);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGhastReflect")
    public static void aReflectedFireballHurtsAGhastAndEnragesIt(GameTestHelper helper) {
        try {
            on();
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Ghast g = helper.spawnWithNoFreeWill(EntityType.GHAST, new BlockPos(3, 3, 3));
            Player p = playerAt(helper, new Vec3(1.5, 1.0, 1.5));
            helper.assertTrue(GhastRules.fireThreshold(g, 20) == 40, "overworld ghasts fire half as often");
            g.hurt(g.damageSources().playerAttack(p), 1.0F);
            helper.assertTrue(GhastRules.rage(g) == 0, "a plain hit does not enrage");
            g.invulnerableTime = 0;
            float before = g.getHealth();
            LargeFireball ball = new LargeFireball(helper.getLevel(), p, 0.0, 0.0, 1.0, 1);
            g.hurt(g.damageSources().fireball(ball, p), 6.0F);
            float lost = before - g.getHealth();
            helper.assertTrue(Math.abs(lost - 5.0F) < 0.01F, "a reflected fireball does 5, did " + lost);
            helper.assertTrue(GhastRules.rage(g) > 0, "and enrages");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmCreeperGhast")
    public static void anEclipsedCreeperGhastFliesAtThePlayer(GameTestHelper helper) {
        try {
            on();
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            // Not through the helper: it makes mobs persistent, and a persistent creeper ghast never vanishes.
            CreeperGhast g = BtcfMobs.CREEPER_GHAST.get().create(helper.getLevel());
            Vec3 at = helper.absoluteVec(new Vec3(3.5, 4.0, 3.5));
            g.setPos(at.x, at.y, at.z);
            g.setNoAi(true);
            helper.getLevel().addFreshEntity(g);
            Player p = playerAt(helper, new Vec3(13.5, 1.0, 3.5));
            g.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            g.invulnerableTime = 0;
            g.dive(p);
            Vec3 want = p.position().subtract(g.position()).scale(0.1);
            helper.assertTrue(g.getDeltaMovement().distanceTo(want) < 1.0e-6, "moves a tenth of the way, " + g.getDeltaMovement());
            g.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, false);
            g.dive(p);
            helper.assertTrue(g.isRemoved(), "a creeper ghast from outside an eclipse vanishes");
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSpiderShots")
    public static void fireSpidersAndEclipsedSpidersThrowFireballs(GameTestHelper helper) {
        try {
            on();
            FireSpider fire = helper.spawnWithNoFreeWill(BtcfMobs.FIRE_SPIDER.get(), new BlockPos(3, 1, 3));
            Player p = playerAt(helper, new Vec3(7.5, 1.0, 3.5));
            int delay = SpiderShots.onSpit(fire, p);
            helper.assertTrue(delay == SpiderShots.FIRE_DELAY, "fire spider waits 600, was " + delay);
            helper.assertTrue(count(helper, SmallFireball.class, fire) == 1, "a fire spider throws a small fireball");
            Spider s = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(3, 1, 5));
            s.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            delay = SpiderShots.onSpit(s, p);
            helper.assertTrue(delay == 100 || delay == 200 || delay == 300, "eclipsed spider waits 100 to 300, was " + delay);
            SpiderShots.shoot(s, p, SpiderShots.Shot.LARGE_WITH_SPIDER);
            var balls = helper.getLevel().getEntitiesOfClass(LargeFireball.class, new AABB(s.blockPosition()).inflate(6.0D));
            helper.assertTrue(balls.stream().anyMatch(b -> !b.getPassengers().isEmpty()), "a spider rides one large fireball");
            balls.forEach(b -> {
                b.getPassengers().forEach(net.minecraft.world.entity.Entity::discard);
                b.discard();
            });
            count(helper, SmallFireball.class, s);
            count(helper, Spider.class, s);
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmWitherGolem")
    public static void theWitherBlowsUpGolemsThatHuntPlayers(GameTestHelper helper) {
        IronGolem friendly = null;
        IronGolem angry = null;
        try {
            on();
            // Never added to the level: a real Wither would count as the world's first one and change the monster cap.
            WitherBoss w = EntityType.WITHER.create(helper.getLevel());
            Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 3.5));
            w.setPos(at.x, at.y, at.z);
            friendly = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(5, 1, 3));
            angry = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 1, 3));
            angry.setTarget(playerAt(helper, new Vec3(1.5, 1.0, 1.5)));
            w.setHealth(100.0F);
            WitherEvents.killGolems(w);
            helper.assertTrue(angry.isDeadOrDying(), "the golem after a player dies");
            helper.assertTrue(!friendly.isDeadOrDying(), "the other golem lives");
            helper.assertTrue(w.getHealth() == 101.0F, "the Wither heals 1, health " + w.getHealth());
        } finally {
            if (friendly != null) {
                friendly.discard();
            }
            if (angry != null) {
                angry.discard();
            }
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmTerrence")
    public static void oneInTenChargedCreepersIsNamedTerrence(GameTestHelper helper) {
        var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(1, 1, 1));
        creeper.setCustomName(null);
        io.github.neworangecatfish.btcf.nightmare.NightmareMobs.nameTerrence(creeper, 1);
        helper.assertTrue(!creeper.hasCustomName(), "the other nine rolls leave it unnamed");
        io.github.neworangecatfish.btcf.nightmare.NightmareMobs.nameTerrence(creeper, 0);
        helper.assertTrue(creeper.hasCustomName() && "Terrence".equals(creeper.getCustomName().getString()), "roll 0 names it");
        creeper.setCustomName(net.minecraft.network.chat.Component.literal("Bob"));
        io.github.neworangecatfish.btcf.nightmare.NightmareMobs.nameTerrence(creeper, 0);
        helper.assertTrue("Bob".equals(creeper.getCustomName().getString()), "a named creeper keeps its name");
        creeper.discard();
        helper.succeed();
    }
}
