package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.AnimalHunger;
import io.github.neworangecatfish.btcf.mob.HungerCap;
import io.github.neworangecatfish.btcf.mob.MobSounds;
import io.github.neworangecatfish.btcf.mob.ai.WildWolfRules;
import io.github.neworangecatfish.btcf.mob.ai.WildWolfTargetGoal;
import io.github.neworangecatfish.btcf.mob.ai.ZombieSecondaryTargetGoal;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.mob.squid.SquidState;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

/** Headless tests of mobs part 3: squid, wild wolf targeting, zombie secondary targets, villager breeding, sounds. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MobPart3GameTests {
    private static void tank(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 3; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void squidTentacleFlingsALandAnimal(GameTestHelper helper) {
        tank(helper);
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 3, 2));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 1, 2));
        // the squid gets its BTW state on its first tick, which can come late when many tests start at once: wait for it
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(SquidEvents.state(squid) != null, "the squid has BTW state after a tick"))
                .thenExecute(() -> {
                    SquidState s = SquidEvents.state(squid);
                    Vec3 from = squid.position().add(0, squid.getBbHeight() / 2.0, 0);
                    Vec3 to = cow.position().add(0, cow.getBbHeight() / 2.0, 0);
                    SquidEvents.launchTentacle(squid, s, to.subtract(from).normalize());
                    helper.assertTrue(s.tentacleTick == 0, "attack started");
                    helper.assertTrue(s.tentacleCooldown == 100, "cooldown 100");
                })
                .thenWaitUntil(() -> helper.assertTrue(cow.getY() > helper.absolutePos(new BlockPos(5, 1, 2)).getY() + 0.3, "the cow was flung up, y " + cow.getY()))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void squidHeadCrabsAWolfAndHurtsIt(GameTestHelper helper) {
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 1, 2));
        wolf.setNoAi(true);
        Squid squid = helper.spawn(EntityType.SQUID, new BlockPos(2, 1, 2));
        float before = wolf.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(squid.getVehicle() == wolf, "the squid sits on the wolf");
            helper.assertTrue(wolf.getHealth() < before, "head crab bite: " + before + " -> " + wolf.getHealth());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void headCrabOnAZombieDoesNoDamage(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        zombie.setNoAi(true);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        Squid squid = helper.spawn(EntityType.SQUID, new BlockPos(2, 1, 2));
        float before = zombie.getHealth();
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(squid.getVehicle() == zombie, "the squid sits on the zombie");
            helper.assertTrue(zombie.getHealth() >= before, "zombie is immune to the bite: " + before + " -> " + zombie.getHealth());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void possessedSquidIsPersistentAndTurnsIntoAGhastInTheAir(GameTestHelper helper) {
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 8, 2));
        helper.assertTrue(SquidEvents.possess(squid), "possession works");
        helper.assertTrue(SquidEvents.isPossessed(squid), "flag set");
        helper.assertTrue(!SquidEvents.possess(squid), "a second possession does nothing");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(SquidEvents.state(squid) != null, "state exists"))
                .thenExecute(() -> SquidEvents.state(squid).ghastRoll = 0.1F)
                .thenWaitUntil(() -> {
                    helper.assertTrue(!squid.isAlive(), "the squid is gone");
                    helper.assertTrue(!helper.getLevel().getEntitiesOfClass(Ghast.class, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(2, 8, 2))).inflate(16)).isEmpty(),
                            "a ghast replaced the squid");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void wildWolfMoods(GameTestHelper helper) {
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 1, 2));
        HungerCap cap = AnimalEvents.cap(wolf).orElseThrow();
        cap.initialized = true;
        cap.hunger.load(0, 24000, AnimalHunger.HEALING_PERIOD);
        helper.assertTrue(!WildWolfRules.isWildAndHungry(wolf), "fed wolf is not hungry");
        cap.hunger.load(1, 24000, AnimalHunger.HEALING_PERIOD);
        helper.assertTrue(WildWolfRules.isWildAndHungry(wolf), "famished wolf is hungry");
        helper.assertTrue(!WildWolfRules.isWildAndStarving(wolf), "but not starving");
        helper.assertTrue(!WildWolfRules.isWildAndHostile(wolf), "and not hostile");
        cap.hunger.load(2, 24000, AnimalHunger.HEALING_PERIOD);
        helper.assertTrue(WildWolfRules.isWildAndStarving(wolf) && WildWolfRules.isWildAndHostile(wolf), "starving wolf is hostile");
        helper.assertTrue(WildWolfRules.isFullMoonNight(24000L * 2 + 15000, 0), "full moon night");
        helper.assertTrue(!WildWolfRules.isFullMoonNight(15000, 0), "not on the first day");
        helper.assertTrue(!WildWolfRules.isFullMoonNight(24000L * 2 + 15000, 3), "other moon phase");
        helper.assertTrue(!WildWolfRules.isFullMoonNight(24000L * 2 + 6000, 0), "not by day");
        wolf.setTame(true);
        helper.assertTrue(!WildWolfRules.isWildAndHostile(wolf) && !WildWolfRules.isWildAndHungry(wolf), "tame wolves are never wild");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hungryWildWolfHuntsAPig(GameTestHelper helper) {
        // next to the pig: a hungry wolf takes the NEAREST prey, and sheep of neighbouring test arenas are in range (ran: it targeted one)
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(5, 1, 5));
        helper.assertTrue(wolf.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof WildWolfTargetGoal),
                "wolf has the BTW target goals");
        helper.assertTrue(wolf.targetSelector.getAvailableGoals().stream().noneMatch(w -> w.getGoal() instanceof NonTameRandomTargetGoal),
                "vanilla prey goals are gone");
        HungerCap cap = AnimalEvents.cap(wolf).orElseThrow();
        cap.initialized = true;
        cap.hunger.load(1, 24000, AnimalHunger.HEALING_PERIOD);
        // each prey class has its own goal and the first one to fire wins: chickens and sheep of neighbouring test
        // arenas (in range) were targeted before the pig (ran). Keep only the pig goal, built as MobAiEvents builds it.
        wolf.targetSelector.removeAllGoals(g -> true);
        wolf.targetSelector.addGoal(4, new WildWolfTargetGoal<>(wolf, Pig.class, WildWolfRules::isWildAndHungry));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 6));
        pig.setNoAi(true);
        helper.succeedWhen(() -> helper.assertTrue(wolf.getTarget() == pig, "the hungry wolf targets the pig (state: target=" + wolf.getTarget()
                + " hungry=" + WildWolfRules.isWildAndHungry(wolf) + " tame=" + wolf.isTame() + " dist=" + wolf.distanceTo(pig)
                + " goals=" + wolf.targetSelector.getAvailableGoals().size() + " running=" + wolf.targetSelector.getRunningGoals().count()
                + " noAi=" + wolf.isNoAi() + " pigAlive=" + pig.isAlive() + " pigDmg=" + pig.getLastDamageSource() + " pigPos=" + pig.blockPosition() + " wolfPos=" + wolf.blockPosition() + ")"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fedWildWolfLeavesThePigAlone(GameTestHelper helper) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 1));
        HungerCap cap = AnimalEvents.cap(wolf).orElseThrow();
        cap.initialized = true;
        cap.hunger.load(0, 24000, AnimalHunger.HEALING_PERIOD);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 6));
        pig.setNoAi(true);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(wolf.getTarget() != pig, "a fed wolf does not hunt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void zombieHuntsACow(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        helper.assertTrue(zombie.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof ZombieSecondaryTargetGoal),
                "zombie has the secondary target goal");
        // other tests leave mock players around that the zombie would rather hunt: keep only the goal under test
        zombie.targetSelector.removeAllGoals(g -> !(g instanceof ZombieSecondaryTargetGoal));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(6, 1, 6));
        cow.setNoAi(true);
        helper.succeedWhen(() -> helper.assertTrue(zombie.getTarget() == cow, "the zombie targets the cow"));
    }

    @GameTest(template = "empty")
    public static void zombieSecondaryRuleForSquids(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Squid dry = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 1, 4));
        helper.assertTrue(ZombieSecondaryTargetGoal.isValidSecondaryTarget(zombie, dry) == !dry.isInWater(), "a squid is a target only out of water");
        helper.assertTrue(ZombieSecondaryTargetGoal.isValidSecondaryTarget(zombie, helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 1, 3))), "pigs are targets");
        helper.assertTrue(ZombieSecondaryTargetGoal.isValidSecondaryTarget(zombie, helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(2, 1, 3))), "sheep are targets");
        helper.assertTrue(!ZombieSecondaryTargetGoal.isValidSecondaryTarget(zombie, helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(2, 1, 4))), "chickens are not");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void twoVillagersInLoveHaveABaby(GameTestHelper helper) {
        BtcfVillager a = helper.spawn(BtcfVillagers.VILLAGER.get(), new BlockPos(2, 1, 2));
        BtcfVillager b = helper.spawn(BtcfVillagers.VILLAGER.get(), new BlockPos(3, 1, 2));
        a.setVillagerData(a.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("farmer").get()));
        b.setVillagerData(b.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get("farmer").get()));
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
        a.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(a.inLove() == 1, "a diamond puts a villager in love");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        b.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(b.inLove() == 0, "dirt does not");
        b.setInLove(1);
        // The villager brain may stroll one parent away; the goal needs 100 ticks beside the mate. Keep them within 1 block of each
        // other so the test waits only on the birth, not on where the brain sends them.
        helper.onEachTick(() -> {
            if (a.isAlive() && b.isAlive() && a.distanceToSqr(b) > 2.0) {
                a.moveTo(b.getX() + 1.0, b.getY(), b.getZ(), a.getYRot(), 0.0F);
                a.getNavigation().stop();
            }
        });
        helper.succeedWhen(() -> {
            boolean baby = !helper.getLevel().getEntitiesOfClass(BtcfVillager.class, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(2, 1, 2))).inflate(10),
                    v -> v.isBaby()).isEmpty();
            helper.assertTrue(baby, "a baby villager was born");
            helper.assertTrue(a.inLove() == 0 && b.inLove() == 0, "love is spent");
            helper.assertTrue(a.getAge() > 5000 && a.getAge() <= 6000 && b.getAge() > 5000 && b.getAge() <= 6000, "parents wait about 6000 ticks, age " + a.getAge());
        });
    }

    @GameTest(template = "empty")
    public static void babyProfessionFollowsTheCasteRule(GameTestHelper helper) {
        RandomSource rnd = RandomSource.create(7);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            seen.add(BtcfVillager.babyProfession("librarian", "librarian", rnd));
        }
        helper.assertTrue(seen.equals(Set.of("librarian", "priest")), "librarian parents give librarians or priests: " + seen);
        seen.clear();
        for (int i = 0; i < 300; i++) {
            seen.add(BtcfVillager.babyProfession("farmer", "farmer", rnd));
        }
        helper.assertTrue(seen.equals(Set.of("farmer")), "farmers stay farmers: " + seen);
        seen.clear();
        for (int i = 0; i < 400; i++) {
            seen.add(BtcfVillager.babyProfession("farmer", "butcher", rnd));
        }
        helper.assertTrue(seen.equals(Set.of("farmer", "butcher", "blacksmith")), "farmer x butcher: " + seen);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void btwSoundsReplaceTheVanillaOnes(GameTestHelper helper) {
        helper.assertTrue(MobSounds.replacement(SoundEvents.SQUID_HURT.getLocation()) == MobSounds.SQUID_HURT, "squid hurt");
        helper.assertTrue(MobSounds.replacement(SoundEvents.WITCH_DRINK.getLocation()) == MobSounds.WITCH_DRINK, "witch drink");
        helper.assertTrue(MobSounds.replacement(SoundEvents.WOLF_GROWL.getLocation()) == null, "no wolf howl replacement");
        helper.succeed();
    }
}
