package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.death.PlayerDeathDrops;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import io.github.neworangecatfish.btcf.mob.WitchSpawnRule;
import io.github.neworangecatfish.btcf.mob.ai.PanicOnHeadCrabGoal;
import io.github.neworangecatfish.btcf.mob.ai.SpiderWebGoal;
import io.github.neworangecatfish.btcf.mob.ai.WolfHowlGoal;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of mobs part 4: squid secondary targets, wolf panic under a head crab, the chopping block damage type. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MobPart4GameTests {
    private static void tank(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 3; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    private static void wall(GameTestHelper h) {
        for (int y = 1; y <= 4; y++) {
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(4, y, z), Blocks.STONE);
            }
        }
    }

    @GameTest(template = "empty")
    public static void squidSecondaryTargetNeedsNightAndSight(GameTestHelper helper) {
        tank(helper);
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 3, 2));
        Rabbit cow = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(6, 1, 2));
        cow.setNoAi(true);
        helper.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, true) == cow, "a cow in clear sight at night is a target");
        helper.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, false) == null, "by day and in the light there is no target");
        wall(helper);
        helper.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, true) == null, "a wall hides the cow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void squidSecondaryTargetTakesAnAnimalInWaterBehindAWall(GameTestHelper helper) {
        tank(helper);
        wall(helper);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.WATER);
        helper.setBlock(new BlockPos(6, 2, 2), Blocks.WATER);
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 3, 2));
        Rabbit villager = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(6, 1, 2));
        villager.setNoAi(true);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(villager.isInWater(), "the animal stands in water");
            helper.assertTrue(SquidEvents.findSecondaryTarget(squid, 16.0, true) == villager, "an animal or villager in water needs no clear sight");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wolfRunsWhileASquidSitsOnItsHead(GameTestHelper helper) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(3, 1, 3));
        helper.assertTrue(wolf.goalSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof PanicOnHeadCrabGoal && w.getPriority() == 2),
                "the wolf has the panic goal at priority 2");
        wolf.goalSelector.removeAllGoals(g -> !(g instanceof PanicOnHeadCrabGoal));
        Squid squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 1, 3));
        squid.startRiding(wolf, true);
        Vec3 start = wolf.position();
        helper.succeedWhen(() -> {
            helper.assertTrue(PanicOnHeadCrabGoal.hasHeadCrab(wolf), "the squid is still on the wolf");
            helper.assertTrue(wolf.position().distanceTo(start) > 1.5, "the wolf ran, moved " + wolf.position().distanceTo(start));
        });
    }

    @GameTest(template = "empty")
    public static void choppingBlockDamageTypeLoads(GameTestHelper helper) {
        ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, PlayerDeathDrops.CHOPPING_BLOCK);
        var holder = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key);
        helper.assertTrue(holder.isPresent(), "btcf:chopping_block is a registered damage type");
        helper.assertTrue(AnimalEvents.isChoppingBlock(new DamageSource(holder.get())), "recognised as the chopping block");
        helper.assertTrue(!AnimalEvents.isChoppingBlock(helper.getLevel().damageSources().generic()), "generic is not");
        helper.assertTrue(!AnimalEvents.isChoppingBlock(helper.getLevel().damageSources().fall()), "fall is not");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void spiderWebProjectilePlacesACobwebOnABlock(GameTestHelper helper) {
        helper.setBlock(new BlockPos(5, 1, 2), Blocks.STONE);
        Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(1, 1, 2));
        spider.setNoAi(true);
        SpiderWebProjectile web = new SpiderWebProjectile(helper.getLevel(), spider);
        Vec3 from = helper.absoluteVec(new Vec3(1.5, 1.5, 2.5));
        web.setPos(from);
        web.setDeltaMovement(1.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(web);
        helper.succeedWhenBlockPresent(Blocks.COBWEB, new BlockPos(4, 1, 2));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void spiderWithAWebSpitsAtATargetEightBlocksAway(GameTestHelper helper) {
        Spider spider = helper.spawn(EntityType.SPIDER, new BlockPos(0, 1, 2));
        helper.assertTrue(spider.goalSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof SpiderWebGoal), "the spider has the web goal");
        spider.goalSelector.removeAllGoals(g -> !(g instanceof SpiderWebGoal));
        spider.targetSelector.removeAllGoals(g -> true);
        spider.getPersistentData().putInt(SpiderWebGoal.TAG, 0);
        Rabbit pig = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(6, 1, 2));
        pig.setNoAi(true);
        spider.setTarget(pig);
        helper.succeedWhen(() -> {
            helper.assertTrue(SpiderWebGoal.timer(spider) > 20000, "the web timer restarted at 24000, now " + SpiderWebGoal.timer(spider));
        });
    }

    @GameTest(template = "empty")
    public static void newSpiderStartsWithoutAWebAndACaveSpiderWithOne(GameTestHelper helper) {
        Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(1, 1, 1));
        CaveSpider cave = helper.spawnWithNoFreeWill(EntityType.CAVE_SPIDER, new BlockPos(3, 1, 1));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!SpiderWebGoal.hasWeb(spider), "a spider needs 24000 ticks");
            helper.assertTrue(SpiderWebGoal.hasWeb(cave), "a cave spider has its web at once");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void witchSpawnRuleFollowsBtw(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 0, 1), Blocks.BEDROCK);
        helper.setBlock(new BlockPos(5, 0, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 2, 1), Blocks.STONE);
        helper.assertTrue(WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1))), "air over stone");
        helper.assertTrue(!WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 1))), "not over bedrock");
        helper.assertTrue(!WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(5, 1, 1))), "not under a solid block");
        helper.assertTrue(!WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(1, 0, 1))), "not inside stone");
        helper.setBlock(new BlockPos(7, 0, 1), Blocks.OAK_LEAVES);
        helper.assertTrue(WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(7, 1, 1))), "over leaves is fine");
        helper.setBlock(new BlockPos(7, 1, 1), Blocks.OAK_LEAVES);
        helper.assertTrue(!WitchSpawnRule.canSpawnAt(helper.getLevel(), helper.absolutePos(new BlockPos(7, 1, 1))), "not in leaves");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void wolfHowlGoalsAreAdded(GameTestHelper helper) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(2, 1, 2));
        helper.runAfterDelay(2, () -> {
            long n = wolf.goalSelector.getAvailableGoals().stream().filter(w -> w.getGoal() instanceof WolfHowlGoal).count();
            helper.assertTrue(n == 2, "standing and sitting howl goals, found " + n);
            helper.succeed();
        });
    }
}
