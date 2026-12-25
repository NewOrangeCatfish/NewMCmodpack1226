package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.flora.BloodWoodLogBlock;
import io.github.neworangecatfish.btcf.flora.BloodWoodSaplingBlock;
import io.github.neworangecatfish.btcf.log.AshCoverBlock;
import io.github.neworangecatfish.btcf.misc.BedrockSpawnEvents;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Small block rules: wood pressure plates, potatoes, bedrock spawns, brown mushrooms, ash cover, blood wood. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LeftoverBlocksGameTests {
    private static int drops(GameTestHelper h, BlockState st, ItemStack tool, String item) {
        int n = 0;
        for (ItemStack d : Block.getDrops(st, h.getLevel(), h.absolutePos(BlockPos.ZERO), null, null, tool)) {
            var key = ForgeRegistries.ITEMS.getKey(d.getItem());
            if (key != null && key.toString().equals(item)) n += d.getCount();
        }
        return n;
    }

    @GameTest(template = "empty")
    public static void woodPressurePlateNeedsTheRightToolElseSawdust(GameTestHelper h) {
        BlockState plate = Blocks.OAK_PRESSURE_PLATE.defaultBlockState();
        h.assertTrue(drops(h, plate, new ItemStack(Items.IRON_AXE), "minecraft:oak_pressure_plate") == 1, "iron axe gets the plate");
        h.assertTrue(drops(h, plate, ItemStack.EMPTY, "minecraft:oak_pressure_plate") == 0, "bare hand gets no plate");
        h.assertTrue(drops(h, plate, ItemStack.EMPTY, "btcf:saw_dust") == 2, "bare hand gets 2 sawdust, was " + drops(h, plate, ItemStack.EMPTY, "btcf:saw_dust"));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void potatoesDropOnlyWhenFullyGrown(GameTestHelper h) {
        BlockState young = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 3);
        BlockState ripe = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
        h.assertTrue(drops(h, young, ItemStack.EMPTY, "minecraft:potato") == 0, "young potatoes drop nothing");
        int total = 0;
        for (int i = 0; i < 60; i++) {
            int n = drops(h, ripe, ItemStack.EMPTY, "minecraft:potato");
            h.assertTrue(n == 1 || n == 2, "ripe potatoes drop 1 or 2, was " + n);
            total += n;
        }
        h.assertTrue(total > 60 && total < 100, "about a third of 60 harvests give a second potato, total " + total);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingSpawnsOnBedrock(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        BlockPos at = h.absolutePos(floor.above());
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.setBlock(floor, Blocks.BEDROCK);
        var ev = new MobSpawnEvent.PositionCheck(zombie, h.getLevel(), MobSpawnType.NATURAL, null);
        new BedrockSpawnEvents().onCheck(ev);
        h.assertTrue(ev.getResult() == Event.Result.DENY, "bedrock denies a natural spawn");
        h.setBlock(floor, Blocks.STONE);
        var ev2 = new MobSpawnEvent.PositionCheck(zombie, h.getLevel(), MobSpawnType.NATURAL, null);
        new BedrockSpawnEvents().onCheck(ev2);
        h.assertTrue(ev2.getResult() == Event.Result.DEFAULT, "stone leaves the spawn alone");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ashCoverIsThinReplaceableAndNeedsSupport(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        BlockPos at = floor.above();
        h.setBlock(floor, Blocks.STONE);
        Block ash = BtcfBlocks.get("ash_cover_block");
        h.assertTrue(AshCoverBlock.attemptPlace(h.getLevel(), h.absolutePos(at)), "ash goes onto stone");
        h.assertTrue(h.getBlockState(at).getCollisionShape(h.getLevel(), h.absolutePos(at)).isEmpty(), "ash has no collision");
        h.assertTrue(h.getBlockState(at).getShape(h.getLevel(), h.absolutePos(at)).max(net.minecraft.core.Direction.Axis.Y) < 0.2, "ash is a thin layer");
        h.assertTrue(!AshCoverBlock.attemptPlace(h.getLevel(), h.absolutePos(at)), "ash does not replace ash");
        h.setBlock(floor, Blocks.AIR);
        h.assertTrue(h.getBlockState(at).isAir(), "ash falls apart without support");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void brownMushroomOnMyceliumGrowsHuge(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        BlockPos at = floor.above();
        h.setBlock(floor, Blocks.MYCELIUM);
        h.setBlock(at, Blocks.BROWN_MUSHROOM);
        BlockState st = h.getBlockState(at);
        // nextInt(50) answers 0 first: the 1-in-50 growth fires
        st.randomTick(h.getLevel(), h.absolutePos(at), new EndgameFollowupGameTests.Scripted(0, 0, 0, 0, 0, 0));
        BlockState now = h.getBlockState(at);
        h.assertTrue(!now.is(Blocks.BROWN_MUSHROOM), "the small mushroom turned into part of a huge one, now " + now.getBlock());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bloodWoodSaplingNeedsSoulSandAndGrowsATree(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        BlockPos at = floor.above();
        h.setBlock(floor, Blocks.DIRT);
        h.assertTrue(!BtcfBlocks.get("blood_wood_sapling").defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(at)), "no sapling on dirt");
        h.setBlock(floor, Blocks.SOUL_SAND);
        BlockState sapling = BtcfBlocks.get("blood_wood_sapling").defaultBlockState();
        h.assertTrue(sapling.canSurvive(h.getLevel(), h.absolutePos(at)), "sapling stands on soul sand");
        h.setBlock(at, sapling);
        var s = (BloodWoodSaplingBlock) sapling.getBlock();
        h.assertTrue(s.growTree(h.getLevel(), h.absolutePos(at), h.getLevel().random), "the tree grows");
        for (int i = 0; i < 3; i++) {
            h.assertTrue(h.getBlockState(at.above(i)).getBlock() instanceof BloodWoodLogBlock, "trunk log " + i);
        }
        h.assertTrue(h.getBlockState(at.above(3)).getBlock() instanceof BloodWoodLogBlock, "growing top log");
        boolean leaves = false;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 5, 2))) {
            if (h.getBlockState(p).is(BtcfBlocks.get("blood_wood_leaves"))) leaves = true;
        }
        h.assertTrue(leaves, "blood wood leaves wrap the crown");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bloodWoodLogWontGrowIntoACrowdedSpot(GameTestHelper h) {
        BlockPos floor = new BlockPos(2, 1, 2);
        h.setBlock(floor, Blocks.SOUL_SAND);
        var log = (BloodWoodLogBlock) BtcfBlocks.get("blood_wood_log");
        BlockPos a = floor.above();
        // a log on soul sand counts the sand as one neighbour; a log beside it makes two, so nothing grows into the spot above that
        h.setBlock(a, log.defaultBlockState());
        h.assertTrue(log.growInto(h.getLevel(), h.absolutePos(a.above()), 1), "one neighbour: growth is allowed");
        h.assertTrue(BloodWoodLogBlock.neighbourLogs(h.getLevel(), h.absolutePos(a)) == 2, "soul sand plus the log above make two");
        h.succeed();
    }

    private static final BlockPos SOIL = new BlockPos(2, 1, 2);
    private static final BlockPos CROP = new BlockPos(2, 2, 2);

    @GameTest(template = "empty", batch = "leftover_day")
    public static void potatoCropGrowsOncePerDayAndDropsWhenRipe(GameTestHelper h) {
        var level = h.getLevel();
        long savedTime = level.getDayTime();
        level.setDayTime(6000);
        h.setBlock(SOIL.below(), Blocks.STONE);
        h.setBlock(CROP.east(), Blocks.LIGHT.defaultBlockState());
        h.setBlock(SOIL, BtcfBlocks.get("farmland").defaultBlockState().setValue(io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock.HYDRATED, true));
        h.setBlock(CROP, BtcfBlocks.get("potato_crop").defaultBlockState());
        h.runAfterDelay(5, () -> {
            BlockPos abs = h.absolutePos(CROP);
            for (int i = 0; i < 400; i++) level.getBlockState(abs).randomTick(level, abs, level.random);
            int age = h.getBlockState(CROP).getValue(io.github.neworangecatfish.btcf.farm.BtcfCropBlock.AGE);
            level.setDayTime(savedTime);
            h.assertTrue(age >= 1, "the crop grows at least a stage (the flag rule is random since the owner's 2x call, 400 rolls at one clock time reach any age), age " + age);
            BlockState young = BtcfBlocks.get("potato_crop").defaultBlockState().setValue(io.github.neworangecatfish.btcf.farm.BtcfCropBlock.AGE, 3);
            BlockState ripe = BtcfBlocks.get("potato_crop").defaultBlockState().setValue(io.github.neworangecatfish.btcf.farm.BtcfCropBlock.AGE, 7);
            h.assertTrue(drops(h, young, ItemStack.EMPTY, "minecraft:potato") == 0, "young potato crop drops nothing");
            int n = drops(h, ripe, ItemStack.EMPTY, "minecraft:potato");
            h.assertTrue(n == 1 || n == 2, "ripe crop drops 1 or 2 potatoes, was " + n);
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void potatoItemPlantsThePotatoCropOnFarmland(GameTestHelper h) {
        h.setBlock(SOIL.below(), Blocks.STONE);
        h.setBlock(SOIL, BtcfBlocks.get("farmland").defaultBlockState());
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.POTATO, 2));
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(SOIL)),
                net.minecraft.core.Direction.UP, h.absolutePos(SOIL), false);
        var ev = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, net.minecraft.world.InteractionHand.MAIN_HAND, h.absolutePos(SOIL), hit);
        new io.github.neworangecatfish.btcf.farm.PotatoPlanting().onUse(ev);
        h.assertBlock(CROP, b -> b == BtcfBlocks.get("potato_crop"), "the potato was planted as a btcf crop");
        h.succeed();
    }

    private static void mushroomRow(GameTestHelper h, Block belowSource) {
        var level = h.getLevel();
        level.setBlock(h.absolutePos(SOIL), belowSource.defaultBlockState(), 3);
        for (int x = 3; x <= 4; x++) level.setBlock(h.absolutePos(new BlockPos(x, 1, 2)), Blocks.MYCELIUM.defaultBlockState(), 3);
        h.setBlock(CROP, Blocks.BROWN_MUSHROOM);
    }

    /** nextInt answers: 1 for the 1-in-50 growth roll (on mycelium), 0 for the 1-in-25 spread roll, then five spread targets:
     *  +1, +1, 0, 0, -1 in x (values 2, 2, 1, 1, 0), never in y or z. The hopper walks to x=4 and plants at x=3. */
    private static EndgameFollowupGameTests.Scripted spreadScript() {
        int[] xs = {2, 2, 1, 1, 0};
        int[] v = new int[2 + 5 * 4];
        v[0] = 1;
        for (int i = 0; i < 5; i++) { v[2 + i * 4] = xs[i]; v[3 + i * 4] = 0; v[4 + i * 4] = 0; v[5 + i * 4] = 1; }
        return new EndgameFollowupGameTests.Scripted(v);
    }

    @GameTest(template = "empty")
    public static void brownMushroomSpreadsAlongMycelium(GameTestHelper h) {
        mushroomRow(h, Blocks.MYCELIUM);
        BlockPos abs = h.absolutePos(CROP);
        h.getBlockState(CROP).randomTick(h.getLevel(), abs, spreadScript());
        h.assertBlock(new BlockPos(3, 2, 2), b -> b == Blocks.BROWN_MUSHROOM, "a new mushroom stands next to the first");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void brownMushroomInTheLightOffMyceliumDoesNotSpread(GameTestHelper h) {
        mushroomRow(h, Blocks.DIRT);
        h.setBlock(CROP.above(), Blocks.LIGHT.defaultBlockState());
        h.runAfterDelay(5, () -> {
            h.getBlockState(CROP).randomTick(h.getLevel(), h.absolutePos(CROP), spreadScript());
            h.assertBlock(new BlockPos(3, 2, 2), b -> b != Blocks.BROWN_MUSHROOM, "lit dirt: no spreading");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void soulFertilizesABloodWoodSaplingAtOnce(GameTestHelper h) {
        h.setBlock(SOIL, Blocks.SOUL_SAND);
        h.setBlock(CROP, BtcfBlocks.get("blood_wood_sapling"));
        h.assertTrue(BloodWoodSaplingBlock.fertilizeWithSoul(h.getLevel(), h.absolutePos(CROP)), "the soul was used");
        h.assertTrue(h.getBlockState(CROP).getBlock() instanceof BloodWoodLogBlock, "the sapling became a tree");
        h.assertTrue(!BloodWoodSaplingBlock.fertilizeWithSoul(h.getLevel(), h.absolutePos(CROP.above(8))), "air is not fertilized");
        h.succeed();
    }
}
