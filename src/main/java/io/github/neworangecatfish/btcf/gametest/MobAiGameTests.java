package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.AnimalFoods;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.DireWolf;
import io.github.neworangecatfish.btcf.mob.MobRules;
import io.github.neworangecatfish.btcf.mob.ai.BreakBarricadeGoal;
import io.github.neworangecatfish.btcf.mob.ai.DireWolfHowlGoal;
import io.github.neworangecatfish.btcf.mob.ai.GrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.Grazing;
import io.github.neworangecatfish.btcf.mob.ai.SkeletonMountGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Headless tests of the part 2 mob behaviours: AI goals, head drops, food tables. Run with tools/run_gametests.sh. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MobAiGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    @GameTest(template = "empty")
    public static void zombieBreaksABarricadeInFrontOfTheTarget(GameTestHelper helper) {
        MobRules.setZombiesBreakBlocks(true);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.PUMPKIN);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.PUMPKIN); // eye height of a zombie is above the first block
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        zombie.setNoAi(true);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 1));
        zombie.setTarget(cow);
        BreakBarricadeGoal goal = new BreakBarricadeGoal(zombie);
        helper.assertTrue(goal.canUse(), "the pumpkin in front of the target counts as a barricade");
        MobRules.setZombiesBreakBlocks(false);
        helper.assertTrue(!goal.canUse(), "with CanZombiesBreakBlocks off the idle-target case does not start");
        MobRules.setZombiesBreakBlocks(true);
        helper.assertTrue(goal.canUse(), "back on");
        goal.start();
        for (int i = 0; i < BreakBarricadeGoal.BREAK_TICKS - 1; i++) {
            goal.tick();
        }
        helper.assertBlock(new BlockPos(2, 2, 1), b -> b == Blocks.PUMPKIN, () -> "pumpkin still there after 239 ticks");
        goal.tick();
        helper.assertBlock(new BlockPos(2, 2, 1), b -> b == Blocks.AIR, () -> "pumpkin broken after 240 ticks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zombieIgnoresStoneInFrontOfTheTarget(GameTestHelper helper) {
        MobRules.setZombiesBreakBlocks(true);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        zombie.setNoAi(true);
        zombie.setTarget(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 1)));
        helper.assertTrue(!new BreakBarricadeGoal(zombie).canUse(), "stone is not a barricade");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void skeletonWalksToASpiderAndMountsIt(GameTestHelper helper) {
        Spider spider = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(4, 1, 4));
        Skeleton skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 1, 1));
        skeleton.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        MobRules.setSkeletonsSeekSpiderMounts(true);
        skeleton.targetSelector.removeAllGoals(g -> true); // mock players of other tests nearby would give it a target
        skeleton.goalSelector.addGoal(4, new SkeletonMountGoal(skeleton, 1.0D));
        helper.succeedWhen(() -> helper.assertTrue(skeleton.getVehicle() == spider, "skeleton rides the spider (flaky about 1 run in 3; state: alive="
                + skeleton.isAlive() + " target=" + skeleton.getTarget() + " dist=" + skeleton.distanceTo(spider)
                + " spiderRider=" + spider.getPassengers() + " navDone=" + skeleton.getNavigation().isDone()
                + " goals=" + skeleton.goalSelector.getAvailableGoals().size() + " running=" + skeleton.goalSelector.getRunningGoals().count()
                + " noAi=" + skeleton.isNoAi() + " skelPos=" + skeleton.blockPosition() + " spiderPos=" + spider.blockPosition() + " time=" + helper.getLevel().getDayTime() + ")"));
    }

    @GameTest(template = "empty")
    public static void direWolfHowlSpreadsToNearbyDireWolves(GameTestHelper helper) {
        DireWolf a = helper.spawnWithNoFreeWill(BtcfMobs.DIRE_WOLF.get(), new BlockPos(1, 1, 1));
        DireWolf b = helper.spawnWithNoFreeWill(BtcfMobs.DIRE_WOLF.get(), new BlockPos(4, 1, 4));
        a.startHowl();
        helper.assertTrue(a.howlTicks() == DireWolfHowlGoal.HOWL_TICKS, "howl lasts 80 ticks");
        helper.assertTrue(b.howlTicks() == DireWolfHowlGoal.HOWL_TICKS, "the other dire wolf howls too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void howlTimeIsNightOnly(GameTestHelper helper) {
        helper.assertTrue(!DireWolfHowlGoal.isHowlTime(6000), "noon");
        helper.assertTrue(!DireWolfHowlGoal.isHowlTime(13499), "just before night window");
        helper.assertTrue(DireWolfHowlGoal.isHowlTime(13500), "window start");
        helper.assertTrue(DireWolfHowlGoal.isHowlTime(22499), "window end");
        helper.assertTrue(!DireWolfHowlGoal.isHowlTime(22500), "after window");
        helper.assertTrue(DireWolfHowlGoal.isHowlTime(24000L * 3 + 15000), "later days repeat");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void zombiesDropHeadsAboutOneInFortyKills(GameTestHelper helper) {
        for (int i = 0; i < 600; i++) {
            Zombie z = helper.spawn(EntityType.ZOMBIE, POS);
            z.setBaby(false);
            z.setNoAi(true);
            z.kill();
        }
        helper.runAfterDelay(2, () -> {
            List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(POS)).inflate(15.0));
            int heads = items.stream().filter(ie -> ie.getItem().is(Items.ZOMBIE_HEAD)).mapToInt(ie -> ie.getItem().getCount()).sum();
            // expected 600 x 5/200 = 15; zero heads has a chance of about 3e-7
            helper.assertTrue(heads > 0 && heads < 60, "zombie heads dropped from 600 kills: " + heads);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void grazingRulesFollowBtw(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.GRASS_BLOCK);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        BlockPos target = Grazing.target(cow, AnimalSpecies.COW, cow.blockPosition());
        helper.assertTrue(target != null, "a cow on grass finds something to graze");
        Grazing.consume(cow, target);
        helper.assertBlock(new BlockPos(1, 0, 1), b -> b == Blocks.DIRT, () -> "grass became dirt");
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.PUMPKIN);
        Cow cow2 = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 1));
        helper.assertTrue(Grazing.target(cow, AnimalSpecies.COW, helper.absolutePos(new BlockPos(3, 1, 1))) == null, "a cow does not eat a pumpkin");
        helper.assertTrue(Grazing.target(cow, AnimalSpecies.PIG, helper.absolutePos(new BlockPos(3, 1, 1))) != null, "a pig eats a pumpkin");
        helper.succeed();
    }

    /** BTW StrawItem.setHerbivoreFoodValue(1600): a quarter of wheat. Wicker has no herbivore value in BTW (WickerPieceItem). */
    @GameTest(template = "empty")
    public static void strawIsLowQualityHerbivoreFood(GameTestHelper helper) {
        ItemStack straw = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("straw"));
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.COW, straw) == 3200, "cow straw 1600 x 2");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.SHEEP, straw) == 4800, "sheep straw 1600 x 3");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.HORSE, straw) == 3200, "horse straw 1600 x 2");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.PIG, straw) == 0, "a pig does not eat straw");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.CHICKEN, straw) == 0, "a chicken does not eat straw");
        for (String name : new String[] {"wicker_piece", "wicker_pane"}) {
            var reg = io.github.neworangecatfish.btcf.registry.BtcfItems.all().get(name);
            helper.assertTrue(reg == null || AnimalFoods.foodValue(AnimalSpecies.COW, new ItemStack(reg.get())) == 0, name + " is no herbivore food");
        }
        helper.assertTrue(straw.is(net.minecraft.tags.ItemTags.create(new net.minecraft.resources.ResourceLocation("btcf", "herbivore_foods/low_quality"))),
                "straw is in the low quality herbivore tag");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foodValuesFollowBtw(GameTestHelper helper) {
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.COW, new ItemStack(Items.WHEAT)) == 12800, "cow wheat 6400 x 2");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.SHEEP, new ItemStack(Items.WHEAT)) == 19200, "sheep wheat 6400 x 3");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.PIG, new ItemStack(Items.CARROT)) == 19200, "pig carrot 6400 x 3");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.CHICKEN, new ItemStack(Items.WHEAT_SEEDS)) == 6400, "chicken seeds 6400 x 1");
        helper.assertTrue(AnimalFoods.foodValue(AnimalSpecies.COW, new ItemStack(Items.CARROT)) == 0, "a cow gets nothing from a carrot");
        helper.assertTrue(AnimalSpecies.COW.grazeGain() == 400 && AnimalSpecies.PIG.grazeDuration == 80 && AnimalSpecies.CHICKEN.grazeDuration == 20,
                "graze gain 200 x multiplier, duration 40/80/20");
        helper.assertTrue(GrazeGoal.APPLY_AT == 4, "graze applies at tick 4");
        helper.succeed();
    }
}
