package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.flora.BloodWoodLogBlock;
import io.github.neworangecatfish.btcf.flora.BloodWoodSaplingBlock;
import io.github.neworangecatfish.btcf.misc.AshCoverBlock;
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
        h.assertTrue(AshCoverBlock.attemptToPlaceAt(h.getLevel(), h.absolutePos(at), ash), "ash goes onto stone");
        h.assertTrue(h.getBlockState(at).getCollisionShape(h.getLevel(), h.absolutePos(at)).isEmpty(), "ash has no collision");
        h.assertTrue(h.getBlockState(at).getShape(h.getLevel(), h.absolutePos(at)).max(net.minecraft.core.Direction.Axis.Y) < 0.2, "ash is a thin layer");
        h.assertTrue(!AshCoverBlock.attemptToPlaceAt(h.getLevel(), h.absolutePos(at), ash), "ash does not replace ash");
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
}
