package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.farm.BtcfCropBlock;
import io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Farmland, crops (wheat, hemp), seeds drops and falling loose blocks. Headless: `tools/run_gametests.sh`. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FarmGameTests {
    private static final BlockPos SOIL = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = SOIL.above();

    private static BlockState wetFarmland() {
        return BtcfBlocks.get("farmland").defaultBlockState().setValue(BtcfFarmlandBlock.HYDRATED, true);
    }

    private static void floor(GameTestHelper h) {
        h.setBlock(SOIL.below(), Blocks.STONE); // loose dirt falls when nothing holds it
        // sky light depends on the time of day the server last computed, so light the crop with a block instead
        h.setBlock(CROP.east(), Blocks.LIGHT.defaultBlockState());
    }

    private static void tick(GameTestHelper h, BlockPos rel, int times) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        for (int i = 0; i < times; i++) {
            BlockState st = level.getBlockState(abs);
            st.randomTick(level, abs, level.random);
        }
    }

    private static int drops(GameTestHelper h, BlockState st, String item) {
        int n = 0;
        for (ItemStack d : Block.getDrops(st, h.getLevel(), h.absolutePos(BlockPos.ZERO), null, null, ItemStack.EMPTY)) {
            var key = ForgeRegistries.ITEMS.getKey(d.getItem());
            if (key != null && key.toString().equals(item)) n += d.getCount();
        }
        return n;
    }

    @GameTest(template = "empty", batch = "daytime1")
    public static void wheatGrowsAFewStagesPerDayOnWetFarmland(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long savedTime = level.getDayTime();
        level.setDayTime(6000);
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState());
        h.runAfterDelay(5, () -> { // the light block needs a tick to light the crop
            // owner 2026-12-20: food crops grow about twice as fast (flag set on 2 rolls in 5), so the stages a day are random
            for (int i = 0; i < 400 && !h.getBlockState(CROP).getValue(BtcfCropBlock.GROWN_TODAY)
                    && h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) < 7; i++) tick(h, CROP, 1);
            int age = h.getBlockState(CROP).getValue(BtcfCropBlock.AGE);
            h.assertTrue(age >= 1, "grows at least one stage in a day, age " + age);
            if (h.getBlockState(CROP).getValue(BtcfCropBlock.GROWN_TODAY)) {
                tick(h, CROP, 400);
                h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == age, "the flag stops the crop for the rest of the day");
            }
            // A crop that became fully grown today no longer ticks and keeps its flag, and whether it got that far is chance.
            // So the night reset is checked on a half grown crop that has grown today.
            int half = 3;
            h.setBlock(CROP.above(), Blocks.AIR); // a wheat that got far has a top half
            h.setBlock(SOIL, wetFarmland());      // and a day of growth can use up the soil
            h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState()
                    .setValue(BtcfCropBlock.AGE, half).setValue(BtcfCropBlock.GROWN_TODAY, true));
            level.setDayTime(16000);
            tick(h, CROP, 1);
            h.assertTrue(!h.getBlockState(CROP).getValue(BtcfCropBlock.GROWN_TODAY), "night resets the flag");
            level.setDayTime(30000); // next morning
            tick(h, CROP, 400);
            int next = h.getBlockState(CROP).getValue(BtcfCropBlock.AGE);
            level.setDayTime(savedTime);
            h.assertTrue(next > half, "next day it grows again, age " + half + " then " + next);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "daytime2")
    public static void cropsDoNotGrowOnDryFarmland(GameTestHelper h) {
        long savedTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        floor(h);
        h.setBlock(SOIL, BtcfBlocks.get("farmland").defaultBlockState());
        h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState());
        tick(h, CROP, 300);
        h.getLevel().setDayTime(savedTime);
        h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == 0, "dry farmland: no growth");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "daytime3")
    public static void wheatGrowsATopBlockAtTheLastStage(GameTestHelper h) {
        long savedTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 6));
        h.runAfterDelay(5, () -> { // the light block needs a tick to light the crop
            tick(h, CROP, 400);
            h.getLevel().setDayTime(savedTime);
            h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == 7, "wheat reached stage 7");
            h.assertTrue(h.getBlockState(CROP.above()).is(BtcfBlocks.get("wheat_crop_top")), "top block placed above");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "daytime4")
    public static void hempRootsGrowATopBlock(GameTestHelper h) {
        long savedTime = h.getLevel().getDayTime();
        h.getLevel().setDayTime(6000);
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, BtcfBlocks.get("hemp_roots").defaultBlockState().setValue(BtcfCropBlock.AGE, 7));
        h.runAfterDelay(5, () -> { // the light block needs a tick to light the crop
            tick(h, CROP, 600);
            h.getLevel().setDayTime(savedTime);
            h.assertTrue(h.getBlockState(CROP.above()).is(BtcfBlocks.get("hemp_crop")), "hemp top above fully grown roots");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void farmlandWetNearWaterThenReverts(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, BtcfBlocks.get("farmland").defaultBlockState());
        h.setBlock(SOIL.east(2), Blocks.WATER);
        tick(h, SOIL, 1);
        h.assertTrue(h.getBlockState(SOIL).getValue(BtcfFarmlandBlock.HYDRATED), "water within range wets the farmland");
        h.setBlock(SOIL.east(2), Blocks.AIR);
        tick(h, SOIL, 1);
        h.assertTrue(!h.getBlockState(SOIL).getValue(BtcfFarmlandBlock.HYDRATED), "without water it dries");
        // At night a random tick can sprout weeds, and weeds hold the soil as a crop does. Pull them, so this only checks the
        // bare soil. Stop at the revert: a random tick given to what it turned into is not part of the check either.
        for (int i = 0; i < 300 && h.getBlockState(SOIL).is(BtcfBlocks.get("farmland")); i++) {
            h.setBlock(CROP, Blocks.AIR);
            tick(h, SOIL, 1);
        }
        h.assertTrue(h.getBlockState(SOIL).is(BtcfBlocks.get("loose_dirt")), "dry farmland with no crop reverts to loose dirt");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cropsNeedFarmland(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.DIRT);
        h.assertTrue(!BtcfBlocks.get("wheat_crop").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(CROP)), "wheat does not survive on dirt");
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.assertTrue(BtcfBlocks.get("wheat_crop").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(CROP)), "wheat survives on farmland");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void cropDrops(GameTestHelper h) {
        Block wheat = BtcfBlocks.get("wheat_crop");
        h.assertTrue(drops(h, wheat.defaultBlockState(), "btcf:straw") == 0, "young wheat drops nothing");
        h.assertTrue(drops(h, wheat.defaultBlockState().setValue(BtcfCropBlock.AGE, 7), "btcf:straw") == 1, "grown wheat drops straw");
        Block top = BtcfBlocks.get("wheat_crop_top");
        h.assertTrue(drops(h, top.defaultBlockState().setValue(BtcfCropBlock.AGE, 3), "btcf:wheat") == 1, "grown wheat top drops wheat");
        h.assertTrue(drops(h, top.defaultBlockState().setValue(BtcfCropBlock.AGE, 2), "btcf:wheat") == 0, "young wheat top drops nothing");
        h.assertTrue(drops(h, BtcfBlocks.get("hemp_roots").defaultBlockState().setValue(BtcfCropBlock.AGE, 7), "btcf:hemp_seeds") == 1, "grown hemp roots drop seeds");
        h.assertTrue(drops(h, BtcfBlocks.get("hemp_crop").defaultBlockState(), "btcf:hemp") == 1, "hemp top drops hemp");
        h.assertTrue(drops(h, BtcfBlocks.get("carrot_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 7), "btcf:carrot") == 1, "grown carrot drops a carrot");
        h.assertTrue(drops(h, BtcfBlocks.get("flowering_carrot_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 7), "btcf:carrot_seeds") == 2, "flowering carrot drops 2 seeds");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void looseBlocksFall(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        h.setBlock(new BlockPos(3, 4, 3), BtcfBlocks.get("loose_dirt"));
        h.succeedWhenBlockPresent(BtcfBlocks.get("loose_dirt"), new BlockPos(3, 2, 3));
    }

    @GameTest(template = "empty")
    public static void hoeNeedsNothingFromVanillaFarmland(GameTestHelper h) {
        // a solid block on top of btcf farmland turns it back into loose dirt
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, Blocks.STONE);
        h.succeedWhen(() -> h.assertBlock(SOIL, b -> b == BtcfBlocks.get("loose_dirt"), () -> "farmland under stone becomes loose dirt"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void saplingGrowsThroughStagesIntoATree(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.DIRT);
        h.setBlock(CROP, BtcfBlocks.get("oak_sapling").defaultBlockState());
        h.runAfterDelay(5, () -> {
            ServerLevel level = h.getLevel();
            long savedTime = level.getDayTime();
            level.setDayTime(6000);
            tick(h, CROP, 300);
            net.minecraft.world.level.block.state.BlockState after = h.getBlockState(CROP);
            level.setDayTime(savedTime);
            // grind cut: saplings are no longer held to one stage a day (1 in 16 to set the flag after a stage), so 300 random
            // ticks at 0.4 give at least one stage and mostly several, or already a tree (the sapling block is gone)
            boolean grew = !(after.getBlock() instanceof io.github.neworangecatfish.btcf.flora.BtcfSaplingBlock)
                    || after.getValue(io.github.neworangecatfish.btcf.flora.BtcfSaplingBlock.AGE) >= 1;
            h.assertTrue(grew, "a sapling grows in a day, state " + after);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "saplingFlag")
    public static void saplingWithTheGrownTodayFlagWaitsForTomorrow(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.DIRT);
        h.setBlock(CROP, BtcfBlocks.get("oak_sapling").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.flora.BtcfSaplingBlock.GROWN_TODAY, true));
        h.runAfterDelay(5, () -> {
            ServerLevel level = h.getLevel();
            long savedTime = level.getDayTime();
            level.setDayTime(6000);
            tick(h, CROP, 300);
            int age = h.getBlockState(CROP).getValue(io.github.neworangecatfish.btcf.flora.BtcfSaplingBlock.AGE);
            level.setDayTime(savedTime);
            h.assertTrue(age == 0, "the flag still stops a sapling for the rest of the day, age " + age);
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void grownSaplingMakesATree(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.DIRT);
        h.setBlock(CROP, BtcfBlocks.get("oak_sapling").defaultBlockState().setValue(io.github.neworangecatfish.btcf.flora.BtcfSaplingBlock.AGE, 7));
        h.runAfterDelay(5, () -> {
            ServerLevel level = h.getLevel();
            long savedTime = level.getDayTime();
            level.setDayTime(6000);
            tick(h, CROP, 300);
            level.setDayTime(savedTime);
            BlockPos abs = h.absolutePos(CROP);
            boolean log = false;
            for (int dy = 0; dy < 8; dy++) log |= level.getBlockState(abs.above(dy)).is(net.minecraft.tags.BlockTags.LOGS);
            h.assertTrue(log, "a fully grown sapling grows a tree");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void saplingsNeedDirtAndDropThemselves(GameTestHelper h) {
        h.setBlock(SOIL, Blocks.STONE);
        h.assertTrue(!BtcfBlocks.get("oak_sapling").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(CROP)), "no sapling on stone");
        h.setBlock(SOIL, Blocks.DIRT);
        h.assertTrue(BtcfBlocks.get("oak_sapling").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(CROP)), "sapling on dirt");
        h.assertTrue(drops(h, BtcfBlocks.get("oak_sapling").defaultBlockState(), "btcf:oak_sapling") == 1, "young sapling drops itself");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void flamingLadderBurnsAndSpreadsUp(GameTestHelper h) {
        BlockPos wall = new BlockPos(2, 1, 2);
        BlockPos low = wall.north(); // ladders on the north face of the wall block, they face north
        h.setBlock(wall, Blocks.STONE);
        h.setBlock(wall.above(), Blocks.STONE);
        var ladder = BtcfBlocks.get("ladder").defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, net.minecraft.core.Direction.NORTH);
        h.setBlock(low, ladder);
        h.setBlock(low.above(), ladder);
        h.assertTrue(io.github.neworangecatfish.btcf.flora.FlamingLadderBlock.ignite(h.getLevel(), h.absolutePos(low)), "ignite turns a ladder into a flaming one");
        h.assertTrue(h.getBlockState(low).is(BtcfBlocks.get("flaming_ladder")), "flaming ladder placed");
        h.assertTrue(drops(h, h.getBlockState(low), "btcf:flaming_ladder") == 0 && drops(h, h.getBlockState(low), "btcf:ladder") == 0, "a flaming ladder drops nothing");
        // it burns down within 4 steps of at most 89 ticks and lights the ladder above on the last one
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(low).isAir(), "the ladder burned away");
            h.assertTrue(h.getBlockState(low.above()).is(BtcfBlocks.get("flaming_ladder")) || h.getBlockState(low.above()).isAir(), "the fire went up");
        });
    }

    private static boolean hempCutBy(GameTestHelper h, String mode, net.minecraft.world.item.ItemStack tool) {
        var server = h.getLevel().getServer();
        DifficultyData.get(server).set(DifficultyModes.get().byId(mode));
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, BtcfBlocks.get("hemp_roots").defaultBlockState().setValue(BtcfCropBlock.AGE, 7));
        h.setBlock(CROP.above(), BtcfBlocks.get("hemp_crop"));
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        BtcfBlocks.get("hemp_crop").playerWillDestroy(h.getLevel(), h.absolutePos(CROP.above()), h.getBlockState(CROP.above()), player);
        boolean pulled = h.getBlockState(CROP).isAir();
        DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
        return pulled;
    }

    @GameTest(template = "empty", batch = "farm_modes")
    public static void hempNeedsShearsInStandardMode(GameTestHelper h) {
        h.assertTrue(hempCutBy(h, "btw:standard", ItemStack.EMPTY), "by hand the roots are pulled up");
        h.assertTrue(!hempCutBy(h, "btw:standard", new ItemStack(net.minecraft.world.item.Items.SHEARS)), "with shears the roots stay");
        h.assertTrue(!hempCutBy(h, "btw:classic", ItemStack.EMPTY), "classic mode does not need shears");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "farm_modes")
    public static void removedCropsRetillTheFarmlandInStandardMode(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (String mode : new String[]{"btw:standard", "btw:classic"}) {
            DifficultyData.get(server).set(DifficultyModes.get().byId(mode));
            floor(h);
            h.setBlock(SOIL, wetFarmland());
            h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState());
            h.setBlock(CROP, Blocks.AIR);
            boolean loose = h.getBlockState(SOIL).is(BtcfBlocks.get("loose_dirt"));
            h.assertTrue(loose == mode.equals("btw:standard"), mode + ": farmland after the crop is gone is " + h.getBlockState(SOIL));
        }
        DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
        h.succeed();
    }

    private static int weeds(GameTestHelper h) {
        return h.getBlockState(SOIL).getValue(BtcfFarmlandBlock.WEEDS);
    }

    @GameTest(template = "empty", batch = "farm_modes", timeoutTicks = 300)
    public static void weedsGrowOnEmptyFarmlandAtNight(GameTestHelper h) {
        var server = h.getLevel().getServer();
        DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(SOIL.east(2), Blocks.WATER); // keeps the farmland wet, dry farmland reverts to loose dirt
        h.runAfterDelay(2, () -> {
            var oldSky = BtcfFarmlandBlock.skyTest;
            BtcfFarmlandBlock.skyTest = (l, p) -> true; // the arena sits under other test structures, so the sky is faked
            long savedTime = h.getLevel().getDayTime();
            h.getLevel().setDayTime(16000);
            tick(h, SOIL, 2000);
            h.assertTrue(weeds(h) == 1, "night: weeds start at level 1, level " + weeds(h)); 
            h.assertTrue(h.getBlockState(CROP).is(BtcfBlocks.get("weeds")), "a weeds block stands on the farmland");
            h.getLevel().setDayTime(6000);
            tick(h, SOIL, 1);
            h.assertTrue(weeds(h) == 2, "daylight: level 1 grows to 2, level " + weeds(h));
            h.assertTrue(h.getBlockState(CROP).getValue(io.github.neworangecatfish.btcf.farm.BtcfWeedsBlock.WEEDS) == 2, "the weeds block follows the level");
            io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock.setWeeds(h.getLevel(), h.absolutePos(SOIL), 0);
            h.assertTrue(weeds(h) == 0 && h.getBlockState(CROP).isAir(), "clearing the weeds removes the block");
            h.getLevel().setDayTime(savedTime);
            BtcfFarmlandBlock.skyTest = oldSky;
            DifficultyData.get(server).set(DifficultyModes.get().byId("btw:standard"));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void weedsStopCropGrowthAndShowOnTheCrop(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, wetFarmland().setValue(BtcfFarmlandBlock.WEEDS, 3));
        h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState());
        io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock.setWeeds(h.getLevel(), h.absolutePos(SOIL), 3);
        h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.WEEDS) == 3, "the crop shows the weed level of its farmland");
        h.runAfterDelay(5, () -> {
            long savedTime = h.getLevel().getDayTime();
            h.getLevel().setDayTime(6000);
            tick(h, CROP, 400);
            h.getLevel().setDayTime(savedTime);
            h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == 0, "weeds block crop growth");
            // pulling the weeds by using the crop frees it
            h.getLevel().getBlockState(h.absolutePos(CROP)).use(h.getLevel(), h.makeMockPlayer(), net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(CROP)), net.minecraft.core.Direction.UP, h.absolutePos(CROP), false));
            h.assertTrue(weeds(h) == 0 && h.getBlockState(CROP).getValue(BtcfCropBlock.WEEDS) == 0, "using the crop pulls the weeds");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void soilPlanterIsWetNextToWaterAndHoldsCrops(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, BtcfBlocks.get("planter_soil_fertilized"));
        h.setBlock(SOIL.east(), Blocks.WATER);
        tick(h, SOIL, 1);
        h.assertTrue(h.getBlockState(SOIL).getValue(io.github.neworangecatfish.btcf.farm.SoilPlanterBlock.HYDRATED), "water beside the planter wets it");
        h.assertTrue(io.github.neworangecatfish.btcf.farm.CropSoil.canHoldCrops(h.getBlockState(SOIL))
                && io.github.neworangecatfish.btcf.farm.CropSoil.isFertilized(h.getBlockState(SOIL)), "crops grow in it and it is fertilized");
        h.setBlock(CROP, BtcfBlocks.get("carrot_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 6));
        h.runAfterDelay(5, () -> {
            long savedTime = h.getLevel().getDayTime();
            h.getLevel().setDayTime(6000);
            tick(h, CROP, 400);
            h.getLevel().setDayTime(savedTime);
            h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == 7, "the carrot grows in the planter");
            h.assertTrue(h.getBlockState(SOIL).is(BtcfBlocks.get("planter_soil")), "fertilized planter soil is used up at the last stage");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void animalsGrazeOnCrops(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, wetFarmland());
        h.setBlock(CROP, BtcfBlocks.get("wheat_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 3));
        var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, CROP);
        var target = io.github.neworangecatfish.btcf.mob.ai.Grazing.target(cow, io.github.neworangecatfish.btcf.mob.AnimalSpecies.COW, h.absolutePos(CROP));
        h.assertTrue(target != null && target.equals(h.absolutePos(CROP)), "a cow standing in a crop eats it");
        io.github.neworangecatfish.btcf.mob.ai.Grazing.consume(cow, target);
        h.assertTrue(h.getBlockState(CROP).isAir(), "the eaten crop is gone");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void boneMealFertilizesFarmlandAndPlantersAndIsUsedUp(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, wetFarmland().setValue(BtcfFarmlandBlock.WEEDS, 2));
        var stack = new ItemStack(net.minecraft.world.item.Items.BONE_MEAL, 2);
        h.assertTrue(io.github.neworangecatfish.btcf.farm.Fertilizer.apply(h.getLevel(), h.absolutePos(SOIL), stack, false), "bone meal fertilizes farmland");
        h.assertTrue(h.getBlockState(SOIL).is(BtcfBlocks.get("fertilized_farmland")) && h.getBlockState(SOIL).getValue(BtcfFarmlandBlock.HYDRATED)
                && weeds(h) == 2 && stack.getCount() == 1, "fertilized farmland keeps wetness and weeds, one bone meal used");
        h.assertTrue(!io.github.neworangecatfish.btcf.farm.Fertilizer.apply(h.getLevel(), h.absolutePos(SOIL), stack, false), "already fertilized");
        // a plant that reaches its last stage uses the fertilizer up
        h.setBlock(CROP, BtcfBlocks.get("carrot_crop").defaultBlockState().setValue(BtcfCropBlock.AGE, 6));
        h.setBlock(SOIL, BtcfBlocks.get("fertilized_farmland").defaultBlockState().setValue(BtcfFarmlandBlock.HYDRATED, true));
        h.setBlock(SOIL.east(2), Blocks.WATER);
        h.runAfterDelay(5, () -> {
            long savedTime = h.getLevel().getDayTime();
            h.getLevel().setDayTime(6000);
            tick(h, CROP, 400);
            h.getLevel().setDayTime(savedTime);
            h.assertTrue(h.getBlockState(CROP).getValue(BtcfCropBlock.AGE) == 7, "carrot is grown");
            h.assertTrue(h.getBlockState(SOIL).is(BtcfBlocks.get("farmland")), "fertilized farmland is plain farmland after the last stage");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void netherWartGrowsOnlyInSoulSandPlanters(GameTestHelper h) {
        var wart = Blocks.NETHER_WART.defaultBlockState();
        h.setBlock(SOIL, BtcfBlocks.get("planter_soul_sand"));
        h.assertTrue(wart.canSurvive(h.getLevel(), h.absolutePos(CROP)), "nether wart survives in a soul sand planter");
        h.setBlock(SOIL, BtcfBlocks.get("planter"));
        h.assertTrue(!wart.canSurvive(h.getLevel(), h.absolutePos(CROP)), "nothing grows in an empty planter");
        h.setBlock(SOIL, BtcfBlocks.get("planter_soil"));
        h.assertTrue(!wart.canSurvive(h.getLevel(), h.absolutePos(CROP)), "no nether wart in a soil planter");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void finiteTorchSputtersThenGoesOut(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.STONE);
        var burning = BtcfBlocks.get("finite_burning_torch").defaultBlockState();
        h.setBlock(CROP, burning);
        BlockPos abs = h.absolutePos(CROP);
        // set the burn counter by hand instead of waiting a day: 600 ticks left sputter, none left is out
        io.github.neworangecatfish.btcf.torch.FiniteTorch.setRemaining(h.getLevel(), abs, 600);
        h.getLevel().getBlockState(abs).tick(h.getLevel(), abs, h.getLevel().random);
        h.assertTrue(h.getBlockState(CROP).getValue(io.github.neworangecatfish.btcf.torch.FiniteTorch.SPUTTERING), "the torch sputters before it goes out");
        io.github.neworangecatfish.btcf.torch.FiniteTorch.setRemaining(h.getLevel(), abs, 0);
        h.getLevel().getBlockState(abs).tick(h.getLevel(), abs, h.getLevel().random);
        h.assertTrue(h.getBlockState(CROP).is(BtcfBlocks.get("finite_unlit_torch")), "then it is the unlit torch");
        h.assertTrue(io.github.neworangecatfish.btcf.torch.FiniteTorch.light(h.getLevel(), abs) && h.getBlockState(CROP).is(BtcfBlocks.get("finite_burning_torch")), "lighting makes it burn again");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void finiteTorchHasAScheduledBurnOut(GameTestHelper h) {
        floor(h);
        h.setBlock(SOIL, Blocks.STONE);
        h.setBlock(CROP, BtcfBlocks.get("finite_burning_torch"));
        BlockPos abs = h.absolutePos(CROP);
        h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(abs, BtcfBlocks.get("finite_burning_torch")), "placing a crude torch schedules its burn out");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gourdBurstsAfterALongFall(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("fresh_pumpkin"));
        var level = h.getLevel();
        var state = level.getBlockState(h.absolutePos(at));
        var entity = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(at.above(5)), state);
        entity.fallDistance = 20.0F;
        ((io.github.neworangecatfish.btcf.farm.GourdBlock) state.getBlock()).onLand(level, h.absolutePos(at), state, Blocks.AIR.defaultBlockState(), entity);
        entity.discard();
        h.runAfterDelay(2, () -> {
            h.assertBlock(at, b -> b == Blocks.AIR, "the pumpkin bursts after a 20 block fall");
            long seeds = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(2)).stream()
                    .filter(e -> e.getItem().is(net.minecraft.world.item.Items.PUMPKIN_SEEDS)).count();
            if (seeds != 4) h.fail("expected 4 pumpkin seeds, got " + seeds);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void gourdSurvivesAShortFall(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("fresh_pumpkin"));
        var level = h.getLevel();
        var state = level.getBlockState(h.absolutePos(at));
        var entity = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(at.above(3)), state);
        entity.fallDistance = 3.0F;
        ((io.github.neworangecatfish.btcf.farm.GourdBlock) state.getBlock()).onLand(level, h.absolutePos(at), state, Blocks.AIR.defaultBlockState(), entity);
        entity.discard();
        h.assertBlock(at, b -> b == state.getBlock(), "a short fall leaves the pumpkin standing");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fastArrowBurstsAGourdSlowOneDoesNot(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("carved_pumpkin"));
        var level = h.getLevel();
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, h.absolutePos(at).getX() + 0.5, h.absolutePos(at).getY() + 1.5, h.absolutePos(at).getZ() + 0.5);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(at)), net.minecraft.core.Direction.UP, h.absolutePos(at), false);
        arrow.setDeltaMovement(0, -0.5, 0);
        new io.github.neworangecatfish.btcf.farm.GourdEvents().onArrow(new net.minecraftforge.event.entity.ProjectileImpactEvent(arrow, hit));
        h.assertBlock(at, b -> b == BtcfBlocks.get("carved_pumpkin"), "a slow arrow (speed 0.5) leaves it");
        arrow.setDeltaMovement(0, -3.0, 0);
        new io.github.neworangecatfish.btcf.farm.GourdEvents().onArrow(new net.minecraftforge.event.entity.ProjectileImpactEvent(arrow, hit));
        h.assertBlock(at, b -> b == Blocks.AIR, "a fast arrow (speed 3) bursts it");
        h.succeed();
    }

    private static BlockState snow(int layers) {
        return Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, layers);
    }

    @GameTest(template = "empty")
    public static void snowDropsSnowballsByLayers(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        for (int layers = 1; layers <= 8; layers++) {
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(at)))
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY);
            int n = snow(layers).getDrops(params).stream().filter(st -> st.is(net.minecraft.world.item.Items.SNOWBALL)).mapToInt(ItemStack::getCount).sum();
            int want = io.github.neworangecatfish.btcf.snow.SnowRules.snowballs(layers);
            if (n != want) h.fail("layers " + layers + ": expected " + want + " snowballs, got " + n);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void shovelTakesOneSnowLayerAtATime(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, snow(3));
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.IRON_SHOVEL));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(at)), net.minecraft.core.Direction.UP, h.absolutePos(at), false);
        var ev = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, net.minecraft.world.InteractionHand.MAIN_HAND, h.absolutePos(at), hit);
        new io.github.neworangecatfish.btcf.snow.SnowEvents().onShovel(ev);
        h.assertBlockState(at, st -> st.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == 2, () -> "one layer gone");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deepSnowSlowsWalkers(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, snow(7));
        var pig = h.spawn(net.minecraft.world.entity.EntityType.PIG, at);
        pig.setOnGround(true);
        pig.setDeltaMovement(1.0, 0.0, 0.0);
        new io.github.neworangecatfish.btcf.snow.SnowEvents().onTick(new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(pig));
        double x = pig.getDeltaMovement().x;
        if (Math.abs(x - 0.85) > 1e-6) h.fail("expected 0.85, got " + x);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void grassSpreadsOntoLooseDirtAndMatures(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("loose_dirt"));
        h.setBlock(at.above(5), Blocks.LIGHT.defaultBlockState());
        var level = h.getLevel();
        var abs = h.absolutePos(at);
        var into = BtcfBlocks.get("loose_sparse_grass").defaultBlockState();
        if (!io.github.neworangecatfish.btcf.flora.GrassSpread.spreadInto(level, abs, into)) h.fail("loose dirt should take grass");
        h.assertBlock(at, b -> b == into.getBlock(), "loose dirt became sparse loose grass");
        // plain dirt is left alone
        h.setBlock(at.east(), Blocks.DIRT);
        if (io.github.neworangecatfish.btcf.flora.GrassSpread.spreadInto(level, h.absolutePos(at.east()), into)) h.fail("plain dirt must not be taken");
        // dark: a block above kills it back to loose dirt
        h.setBlock(at.above(), Blocks.STONE);
        io.github.neworangecatfish.btcf.flora.GrassSpread.tickSparseGrass(level, abs, level.random);
        h.assertBlock(at, b -> b == BtcfBlocks.get("loose_dirt"), "buried sparse grass dies back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void snowMeltsOneLayerAtATimeInLight(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, snow(3));
        h.setBlock(at.east(), Blocks.LIGHT.defaultBlockState());
        h.runAfterDelay(5, () -> {
            var level = h.getLevel();
            var abs = h.absolutePos(at);
            // a random tick may have melted a layer already, so count from what is there now
            int layers = level.getBlockState(abs).getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
            if (!io.github.neworangecatfish.btcf.snow.SnowRework.reworkTick(level, abs, level.getBlockState(abs))) h.fail("melt should handle the tick");
            h.assertBlockState(at, st -> st.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) == layers - 1, () -> "one layer melts from " + layers);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fastArrowBurstsAMelonIntoMashedMelon(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, Blocks.MELON);
        var level = h.getLevel();
        var arrow = new net.minecraft.world.entity.projectile.Arrow(level, h.absolutePos(at).getX() + 0.5, h.absolutePos(at).getY() + 1.5, h.absolutePos(at).getZ() + 0.5);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(at)), net.minecraft.core.Direction.UP, h.absolutePos(at), false);
        arrow.setDeltaMovement(0, -3.0, 0);
        new io.github.neworangecatfish.btcf.farm.GourdEvents().onArrow(new net.minecraftforge.event.entity.ProjectileImpactEvent(arrow, hit));
        h.assertBlock(at, b -> b == Blocks.AIR, "a fast arrow bursts the melon");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fallingBlockCrushesAFlower(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, Blocks.DANDELION);
        var level = h.getLevel();
        var sand = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(at.above(3)), Blocks.SAND.defaultBlockState());
        h.runAfterDelay(40, () -> {
            h.assertBlock(at, b -> b == Blocks.SAND, "the sand landed where the flower was, the flower is gone");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void myceliumSpreadsSparseAndMatures(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("loose_dirt"));
        var level = h.getLevel();
        var sparse = BtcfBlocks.get("sparse_mycelium").defaultBlockState();
        if (!io.github.neworangecatfish.btcf.flora.GrassSpread.spreadInto(level, h.absolutePos(at), sparse)) h.fail("loose dirt should take mycelium");
        h.assertBlock(at, b -> b == sparse.getBlock(), "loose dirt became sparse mycelium");
        // buried: back to plain dirt
        h.setBlock(at.above(), Blocks.STONE);
        io.github.neworangecatfish.btcf.flora.GrassSpread.tickSparseMycelium(level, h.absolutePos(at), level.random);
        h.assertBlock(at, b -> b == Blocks.DIRT, "buried sparse mycelium dies back to dirt");
        // open: eventually grows in
        h.setBlock(at.above(), Blocks.AIR);
        h.setBlock(at, sparse);
        boolean grew = false;
        for (int i = 0; i < 200 && !grew; i++) {
            io.github.neworangecatfish.btcf.flora.GrassSpread.tickSparseMycelium(level, h.absolutePos(at), level.random);
            grew = level.getBlockState(h.absolutePos(at)).is(Blocks.MYCELIUM);
        }
        if (!grew) h.fail("sparse mycelium should grow into mycelium within 200 ticks (1 in 4 each)");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void melonWithNothingUnderItFalls(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 5, 2);
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, Blocks.STONE);
        h.setBlock(at, Blocks.MELON);
        io.github.neworangecatfish.btcf.farm.MelonFall.check(h.getLevel(), h.absolutePos(at));
        // wait for the landing instead of a fixed delay: a loaded server can take longer than 40 ticks (it failed once)
        h.succeedWhen(() -> {
            h.assertBlock(at, b -> b == Blocks.AIR, "the melon left its place");
            // it landed on the floor (3 blocks fall: never bursts) and is a melon again
            h.assertBlock(floor.above(), b -> b == Blocks.MELON, "the melon landed on the floor");
        });
    }

    @GameTest(template = "empty")
    public static void infestedBlocksReleaseASilverfish(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("infested_cobbled_deepslate"));
        h.getLevel().destroyBlock(h.absolutePos(at), true);
        // check at once: the silverfish is added in this tick (a peaceful world would remove it on its first tick)
        long n = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Silverfish.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(at)).inflate(3)).size();
        if (n < 1) h.fail("no silverfish came out");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyInfestedBlockIsAnInfestedBlock(GameTestHelper h) {
        int n = 0;
        for (String name : io.github.neworangecatfish.btcf.infested.InfestedSetup.NAMES) {
            if (!(BtcfBlocks.get(name) instanceof io.github.neworangecatfish.btcf.infested.BtcfInfestedBlock)) h.fail(name + " is not a BtcfInfestedBlock");
            n++;
        }
        long spec = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKeys().stream()
                .filter(k -> k.getNamespace().equals("btcf") && k.getPath().startsWith("infested_")).count();
        if (spec != n) h.fail("registered infested blocks " + spec + " but hooked " + n);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void waterPutsAnInfiniteTorchOutAndDropsTheUnlitOne(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("infinite_burning_torch"));
        h.setBlock(at.east(), Blocks.WATER);
        var level = h.getLevel();
        var abs = h.absolutePos(at);
        var stacks = level.getBlockState(abs).getDrops(new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(abs)));
        if (stacks.size() != 1 || stacks.get(0).getItem() != BtcfBlocks.get("infinite_unlit_torch").asItem())
            h.fail("water should drop the unlit infinite torch, got " + stacks);
        // a player breaking it still gets the burning torch
        var withTool = level.getBlockState(abs).getDrops(new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(abs))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY));
        if (withTool.size() != 1 || withTool.get(0).getItem() != BtcfBlocks.get("infinite_burning_torch").asItem())
            h.fail("a hand break drops the burning torch, got " + withTool);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void flintAndSteelLightsAnUnlitTorch(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("infinite_unlit_torch"));
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.FLINT_AND_STEEL));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(at)), net.minecraft.core.Direction.UP, h.absolutePos(at), false);
        new io.github.neworangecatfish.btcf.torch.TorchEvents().onLight(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, net.minecraft.world.InteractionHand.MAIN_HAND, h.absolutePos(at), hit));
        h.assertBlock(at, b -> b == BtcfBlocks.get("infinite_burning_torch"), "the unlit torch is burning");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lavaLightsAnUnlitTorchNextToIt(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("finite_unlit_torch"));
        h.setBlock(at.east(), Blocks.LAVA);
        var level = h.getLevel();
        var lavaPos = h.absolutePos(at.east());
        // the random tick of the lava (it is a source block: always ticks as fluid)
        for (int i = 0; i < 3; i++) Blocks.LAVA.defaultBlockState().getFluidState().randomTick(level, lavaPos, level.random);
        h.assertBlock(at, b -> b == BtcfBlocks.get("finite_burning_torch"), "lava lit the torch");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fallingBlockCrushesAnUnlitTorch(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("infinite_unlit_torch"));
        var level = h.getLevel();
        net.minecraft.world.entity.item.FallingBlockEntity.fall(level, h.absolutePos(at.above(3)), Blocks.SAND.defaultBlockState());
        h.runAfterDelay(40, () -> {
            h.assertBlock(at, b -> b == Blocks.SAND, "the sand landed where the torch was");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void everyLooseStoneFusesIntoAnExistingBlock(GameTestHelper h) {
        for (var e : io.github.neworangecatfish.btcf.lava.LavaSetup.SOLIDIFIES_TO.entrySet()) {
            var b = BtcfBlocks.get(e.getKey());
            if (!(b instanceof io.github.neworangecatfish.btcf.lava.LavaReceiverBlock lr)) { h.fail(e.getKey() + " is not a LavaReceiverBlock"); return; }
            var target = lr.solidBlock();
            var want = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(e.getValue()));
            if (want == null || want == Blocks.AIR || target != want) h.fail(e.getKey() + " fuses into " + target + " but should into " + e.getValue());
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void lavaFillsLooseCobblestoneAndWaterHardensIt(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 2, 2);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("loose_cobblestone"));
        h.setBlock(at.above(), Blocks.LAVA);
        var level = h.getLevel();
        var abs = h.absolutePos(at);
        // run the scheduled work directly (no waiting for 20 ticks of lava)
        var self = (io.github.neworangecatfish.btcf.lava.LavaReceiverBlock) BtcfBlocks.get("loose_cobblestone");
        self.tick(level.getBlockState(abs), level, abs, level.random);
        h.assertBlockState(at, s -> s.getValue(io.github.neworangecatfish.btcf.lava.LavaReceiverBlock.LAVA_CRACKS), () -> "lava ran into the cracks");
        h.setBlock(at.above(), Blocks.WATER);
        self.tick(level.getBlockState(abs), level, abs, level.random);
        h.assertBlock(at, b -> b == Blocks.STONE, "water hardened the lava-filled block into stone");
        h.succeed();
    }
}
