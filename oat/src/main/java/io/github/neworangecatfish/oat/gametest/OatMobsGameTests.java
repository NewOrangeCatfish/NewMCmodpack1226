package io.github.neworangecatfish.oat.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.neworangecatfish.oat.Oat;
import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.mobs.FarThink;
import io.github.neworangecatfish.oat.mobs.NearestSearch;
import io.github.neworangecatfish.oat.mobs.SearchPause;
import io.github.neworangecatfish.oat.mobs.SolidEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Tests of the mobs part: each fix is applied, and picks, blocks and searches as the game did before. */
@GameTestHolder(Oat.MOD_ID)
@PrefixGameTestTemplate(false)
public class OatMobsGameTests {
    /** High above the test area, so that nothing from another test is in reach. */
    private static final int UP = 40;

    private static <T extends Mob> T still(GameTestHelper h, EntityType<T> type, double x, double y, double z) {
        T mob = h.spawn(type, new Vec3(x, y, z));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        return mob;
    }

    private static boolean patched(Class<?> target, String handler) {
        return Arrays.stream(target.getDeclaredMethods()).anyMatch(m -> m.getName().contains(handler));
    }

    @GameTest(template = "empty", batch = "oat_mobs_a")
    public static void everyFixIsInPlace(GameTestHelper h) {
        h.assertTrue(OatSwitches.on("mobs.search") && OatSwitches.on("mobs.collide") && OatSwitches.on("mobs.farthink"), "a mobs switch is off");
        h.assertTrue(patched(net.minecraft.world.entity.ai.goal.AvoidEntityGoal.class, "oat$nearest"), "running away is not patched");
        h.assertTrue(patched(NearestAttackableTargetGoal.class, "oat$nearest"), "target search is not patched");
        h.assertTrue(patched(Entity.class, "oat$entityCollisions"), "entity collision is not patched");
        h.assertTrue(patched(GoalSelector.class, "oat$canUse"), "goal search is not patched");
        h.assertTrue(patched(Mob.class, "oat$decide"), "far mobs are not decided");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_mobs_a")
    public static void nearestSearchPicksWhatVanillaPicks(GameTestHelper h) {
        List<Pig> pigs = new ArrayList<>();
        // The last two stand at the same distance from the first spot: the earlier one in the list must win.
        double[][] spots = {{4, 1}, {1, 1}, {6, 3}, {2, 5}, {3, 3}, {1, 6}, {6, 1}};
        for (double[] s : spots) {
            pigs.add(still(h, EntityType.PIG, s[0], UP, s[1]));
        }
        pigs.get(1).setHealth(0.0F); // dead: nobody may pick it
        Mob attacker = still(h, EntityType.ZOMBIE, 0.5, UP, 0.5);
        List<TargetingConditions> conditions = List.of(TargetingConditions.forNonCombat(), TargetingConditions.forCombat().range(4.0D),
                TargetingConditions.forNonCombat().selector(e -> e.getId() % 2 == 0), TargetingConditions.forNonCombat().selector(e -> false),
                TargetingConditions.forNonCombat().selector(e -> e != pigs.get(4)).ignoreLineOfSight());
        int picked = 0;
        for (TargetingConditions c : conditions) {
            for (double x = 0; x <= 7; x += 0.5) {
                for (double z = 0; z <= 7; z += 0.5) {
                    Vec3 from = h.absoluteVec(new Vec3(x, UP, z));
                    for (LivingEntity who : new LivingEntity[] {attacker, null}) {
                        Object vanilla = h.getLevel().getNearestEntity(pigs, c, who, from.x, from.y, from.z);
                        Object ours = NearestSearch.find(pigs, c, who, from.x, from.y, from.z);
                        h.assertTrue(vanilla == ours, "vanilla picks " + vanilla + ", OAT picks " + ours);
                        picked += ours != null ? 1 : 0;
                    }
                }
            }
        }
        h.assertTrue(picked > 100, "the comparison hardly ever found anyone: " + picked);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_mobs_a")
    public static void targetGoalStillFindsTheNearest(GameTestHelper h) {
        Pig near = still(h, EntityType.PIG, 2.5, UP, 1.5);
        still(h, EntityType.PIG, 6.5, UP, 1.5);
        Mob zombie = still(h, EntityType.ZOMBIE, 0.5, UP, 1.5);
        var goal = new NearestAttackableTargetGoal<>(zombie, Pig.class, 0, false, false, null);
        h.assertTrue(goal.canUse(), "no target found");
        goal.start();
        h.assertTrue(zombie.getTarget() == near, "picked " + zombie.getTarget());
        zombie.setTarget(null);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_mobs_b")
    public static void solidEntitiesStillBlockAndNothingElseIsAsked(GameTestHelper h) {
        Mob zombie = still(h, EntityType.ZOMBIE, 1.5, UP, 1.5);
        still(h, EntityType.PIG, 3.5, UP, 1.5);
        var level = h.getLevel();
        var box = zombie.getBoundingBox().expandTowards(4, 0, 0);
        h.assertTrue(!SolidEntities.mayCollide(level, zombie, box), "a pig is not solid");
        h.assertTrue(level.getEntityCollisions(zombie, box).isEmpty(), "vanilla found something where OAT does not look");

        double startX = zombie.getX();
        var boat = h.spawn(EntityType.BOAT, new BlockPos(4, UP, 1));
        boat.setNoGravity(true);
        boat.setPos(startX + 2.0, zombie.getY(), zombie.getZ());
        var shulker = still(h, EntityType.SHULKER, 1.5, UP + 6, 1.5);
        h.assertTrue(SolidEntities.isSolid(boat) && SolidEntities.isSolid(shulker) && !SolidEntities.isSolid(zombie), "wrong idea of solid");
        h.assertTrue(SolidEntities.mayCollide(level, zombie, box), "the boat is missed");
        h.assertTrue(SolidEntities.mayCollide(level, boat, box), "a boat chooses for itself, so it is always asked");
        zombie.move(MoverType.SELF, new Vec3(4, 0, 0));
        double blockedAt = zombie.getX();
        h.assertTrue(blockedAt - startX < 2.0, "the zombie walked through the boat, " + (blockedAt - startX));

        boat.discard();
        h.assertTrue(!SolidEntities.mayCollide(level, zombie, box), "the removed boat is still counted");
        zombie.setPos(startX, zombie.getY(), zombie.getZ());
        zombie.move(MoverType.SELF, new Vec3(4, 0, 0));
        h.assertTrue(zombie.getX() - startX > 3.9, "something still blocks, " + (zombie.getX() - startX));
        shulker.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_mobs_b")
    public static void aMovedBoatIsCountedWhereItIs(GameTestHelper h) {
        Mob zombie = still(h, EntityType.ZOMBIE, 1.5, UP, 1.5);
        var boat = h.spawn(EntityType.BOAT, new BlockPos(1, UP + 30, 1));
        boat.setNoGravity(true);
        var box = zombie.getBoundingBox();
        h.assertTrue(!SolidEntities.mayCollide(h.getLevel(), zombie, box), "the boat is far above");
        boat.setPos(zombie.getX(), zombie.getY(), zombie.getZ());
        h.assertTrue(SolidEntities.mayCollide(h.getLevel(), zombie, box), "the boat moved here and is missed");
        boat.setPos(zombie.getX(), zombie.getY() + 30, zombie.getZ());
        h.assertTrue(!SolidEntities.mayCollide(h.getLevel(), zombie, box), "the boat left and is still counted");
        boat.discard();
        h.succeed();
    }

    private static Player playerAt(GameTestHelper h, Mob mob, double blocks) {
        Player player = h.makeMockPlayer();
        player.setPos(mob.getX() + blocks, mob.getY(), mob.getZ());
        return player;
    }

    @GameTest(template = "empty", batch = "oat_mobs_c")
    public static void onlyCalmMobsFarFromPlayersThinkSlowly(GameTestHelper h) {
        Mob zombie = still(h, EntityType.ZOMBIE, 1.5, UP, 1.5);
        zombie.tickCount = 100;
        h.assertTrue(FarThink.far(zombie, List.of()), "a calm zombie with no players is far");
        h.assertTrue(!FarThink.far(zombie, List.of(playerAt(h, zombie, 40))), "a player at 40 blocks is near");
        h.assertTrue(FarThink.far(zombie, List.of(playerAt(h, zombie, 60))), "a player at 60 blocks is far for a zombie that sees 35");
        h.assertTrue(!FarThink.far(zombie, List.of(playerAt(h, zombie, 60), playerAt(h, zombie, 10))), "one near player is enough");

        // Nightmare's hunters see from much further than 48 blocks.
        zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(120.0D);
        h.assertTrue(!FarThink.far(zombie, List.of(playerAt(h, zombie, 100))), "a hunter that sees 120 blocks noticed late");
        h.assertTrue(FarThink.far(zombie, List.of(playerAt(h, zombie, 140))), "far even for a hunter");
        zombie.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(35.0D);

        Pig pig = still(h, EntityType.PIG, 3.5, UP, 1.5);
        zombie.setTarget(pig);
        h.assertTrue(!FarThink.far(zombie, List.of()), "a mob with a target stays at full speed");
        zombie.setTarget(null);
        zombie.setLastHurtByMob(pig);
        h.assertTrue(!FarThink.far(zombie, List.of()), "a hurt mob stays at full speed");
        zombie.setLastHurtByMob(null);
        zombie.tickCount = 5;
        h.assertTrue(!FarThink.far(zombie, List.of()), "a new mob stays at full speed");

        for (EntityType<? extends Mob> boss : List.of(EntityType.WITHER, EntityType.WARDEN, EntityType.ELDER_GUARDIAN)) {
            h.assertTrue(!FarThink.slowable(boss), boss + " is a boss");
        }
        h.assertTrue(FarThink.slowable(EntityType.ZOMBIE) && FarThink.slowable(EntityType.SHEEP), "the game's own mobs may slow down");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_mobs_c")
    public static void farMobsTakeTurns(GameTestHelper h) {
        for (int id = 0; id < 20; id++) {
            int even = 0;
            int turns = 0;
            for (int tick = 1000; tick < 1080; tick++) {
                // vanilla's full goal tick is the one where tick + id is even
                if ((tick + id) % 2 == 0) {
                    even++;
                    turns += FarThink.turn(tick, id) ? 1 : 0;
                }
            }
            h.assertTrue(even == 40 && turns == 10, "mob " + id + " searches on " + turns + " of " + even + " goal ticks");
        }
        h.succeed();
    }

    /** A goal that counts how often it is asked whether it wants to start, and how often it runs. */
    private static final class Counting extends Goal {
        final AtomicInteger asked = new AtomicInteger();
        final AtomicInteger ran = new AtomicInteger();
        boolean wants;

        @Override
        public boolean canUse() {
            asked.incrementAndGet();
            return wants;
        }

        @Override
        public boolean canContinueToUse() {
            return true;
        }

        @Override
        public void tick() {
            ran.incrementAndGet();
        }
    }

    /** The same counting, as a search for someone. */
    private static final class CountingSearch extends NearestAttackableTargetGoal<Pig> {
        int asked;
        int ran;
        boolean wants;

        CountingSearch(Mob mob) {
            super(mob, Pig.class, false);
        }

        @Override
        public boolean canUse() {
            asked++;
            return wants;
        }

        @Override
        public boolean canContinueToUse() {
            return true;
        }

        @Override
        public void tick() {
            ran++;
        }
    }

    @GameTest(template = "empty", batch = "oat_mobs_c")
    public static void aPausedSelectorStartsNoSearchButAsksEverythingElse(GameTestHelper h) {
        GoalSelector selector = new GoalSelector(h.getLevel().getProfilerSupplier());
        Mob zombie = still(h, EntityType.ZOMBIE, 0.5, UP, 1.5);
        CountingSearch search = new CountingSearch(zombie);
        // a goal that times itself by being asked, as a phantom's look for players does
        Counting other = new Counting();
        selector.addGoal(1, search);
        selector.addGoal(2, other);
        ((SearchPause) selector).oat$pause(true);
        selector.tick();
        h.assertTrue(search.asked == 0, "a paused selector asked its search");
        h.assertTrue(other.asked.get() == 1, "a goal that is not a search was not asked");
        ((SearchPause) selector).oat$pause(false);
        search.wants = true;
        selector.tick();
        h.assertTrue(search.asked == 1 && search.ran == 1, "the search did not start, asked " + search.asked + " ran " + search.ran);
        ((SearchPause) selector).oat$pause(true);
        selector.tick();
        h.assertTrue(search.ran == 2, "a running search stopped running");
        zombie.discard();
        h.succeed();
    }

    /** The GameTest world has no players, so a calm mob in it is far from everyone. A pig: a zombie burns by day, and a burning mob is not calm. */
    @GameTest(template = "empty", batch = "oat_mobs_d", timeoutTicks = 100)
    public static void aFarMobSearchesInTurns(GameTestHelper h) {
        Mob pig = h.spawn(EntityType.PIG, new Vec3(1.5, UP, 1.5));
        pig.setNoGravity(true);
        AtomicInteger paused = new AtomicInteger();
        AtomicInteger open = new AtomicInteger();
        for (int tick = 50; tick < 90; tick++) {
            h.runAfterDelay(tick, () -> {
                if (((SearchPause) pig.targetSelector).oat$paused()) {
                    paused.incrementAndGet();
                } else {
                    open.incrementAndGet();
                }
            });
        }
        h.runAfterDelay(92, () -> {
            h.assertTrue(paused.get() >= 25 && open.get() >= 5, "paused " + paused + " ticks, open " + open);
            pig.discard();
            h.succeed();
        });
    }
}
