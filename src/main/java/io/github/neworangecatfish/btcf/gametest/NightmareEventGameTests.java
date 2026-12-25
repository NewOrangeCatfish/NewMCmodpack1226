package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event;
import io.github.neworangecatfish.btcf.farm.BtcfCropBlock;
import io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.RandomEvents;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode Random Events (nm013). One batch per test: they force the global Nightmare state. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareEventGameTests {
    private static void off() {
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static void on(Event event) {
        NightmareState.forceEnabled(true);
        NightmareState.force(NightmareStage.HARDMODE, false, false);
        NightmareState.forceEvent(event);
    }

    @GameTest(template = "empty", batch = "nmSpiderRain")
    public static void spiderRainTurnsZombiesIntoToughSpiders(GameTestHelper helper) {
        try {
            on(Event.SPIDER_RAIN);
            NightmareState.witherSwapEnabled = false;
            Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
            helper.assertTrue(RandomEvents.spiderInstead(zombie, helper.getLevel(), 0) == null, "one in three stays");
            Spider spider = RandomEvents.spiderInstead(zombie, helper.getLevel(), 1);
            helper.assertTrue(spider != null, "the others come as spiders");
            helper.assertTrue(spider.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).getBaseValue() == 32.0,
                    "and see 32 blocks");
            helper.assertTrue(spider.getMaxHealth() >= 36.0F, "with 16 more health than a hardmode spider, was " + spider.getMaxHealth());
            Mob cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 4));
            helper.assertTrue(RandomEvents.spiderInstead(cow, helper.getLevel(), 1) == null, "animals are left alone");
            spider.discard();
            zombie.discard();
        } finally {
            NightmareState.witherSwapEnabled = true;
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmJellySlime")
    public static void jellySlimesAreBiggerAndMarked(GameTestHelper helper) {
        try {
            on(Event.JELLY_SLIMES);
            Slime slime = helper.spawnWithNoFreeWill(EntityType.SLIME, new BlockPos(2, 1, 2));
            slime.setSize(1, true);
            RandomEvents.grow(slime, 3);
            helper.assertTrue(slime.getSize() == 4, "grew to 4, was " + slime.getSize());
            helper.assertTrue(NightmareMobs.isEclipsed(slime), "counts as eclipsed");
            slime.discard();
        } finally {
            off();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmGreatHarvest")
    public static void greatHarvestGrowsCropsAndClearsWeeds(GameTestHelper helper) {
        try {
            on(Event.GREAT_HARVEST);
            BlockPos soilAt = new BlockPos(2, 1, 2);
            BlockState soil = BtcfBlocks.get("farmland").defaultBlockState().setValue(BtcfFarmlandBlock.HYDRATED, true)
                    .setValue(BtcfFarmlandBlock.WEEDS, 3);
            helper.setBlock(soilAt.below(), net.minecraft.world.level.block.Blocks.STONE); // farmland over air collapses (BTW)
            helper.setBlock(soilAt, soil);
            helper.setBlock(soilAt.above(), BtcfBlocks.get("carrot_crop").defaultBlockState().setValue(BtcfCropBlock.GROWN_TODAY, true));
            BtcfCropBlock crop = (BtcfCropBlock) BtcfBlocks.get("carrot_crop");
            BlockPos abs = helper.absolutePos(soilAt.above());
            crop.greatHarvest(helper.getLevel().getBlockState(abs), helper.getLevel(), abs, helper.getLevel().getRandom(),
                    helper.getBlockState(soilAt));
            helper.assertTrue(helper.getBlockState(soilAt).getValue(BtcfFarmlandBlock.WEEDS) == 0, "weeds are gone");
            crop.greatHarvest(helper.getLevel().getBlockState(abs), helper.getLevel(), abs, helper.getLevel().getRandom(),
                    helper.getBlockState(soilAt));
            int age = helper.getBlockState(soilAt.above()).getValue(BtcfCropBlock.AGE);
            helper.assertTrue(age >= 1 && age <= 2, "grew one or two stages although it had grown today, age " + age);
        } finally {
            off();
        }
        helper.succeed();
    }
}
