package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.countItems;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.floor;
import static io.github.neworangecatfish.btcf.gametest.MachineTestSupport.power;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.BlockDispenserBlock;
import io.github.neworangecatfish.btcf.automation.CompanionCubeBlock;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Round 2 of the machines: turntable swing, companion cube and slab under the saw, dispenser behaviours. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineRound2GameTests {
    private static final String ROOM = "machine_room";

    private static void stairsOnTurntable(GameTestHelper helper, BlockPos table, int height) {
        helper.setBlock(table, MachineRegistry.TURNTABLE.get());
        for (int i = 1; i <= height; i++) {
            helper.setBlock(table.above(i), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        power(helper, table, true);
    }

    // ---------------------------------------------------------------- turntable

    /** A companion cube on the turntable: a full, turnable block that a torch can hang on (a stairs side cannot hold one). */
    private static void cubeOnTurntable(GameTestHelper helper, BlockPos table) {
        helper.setBlock(table, MachineRegistry.TURNTABLE.get());
        helper.setBlock(table.above(), BtcfBlocks.get("companion_cube").defaultBlockState().setValue(CompanionCubeBlock.FACING, Direction.NORTH));
        power(helper, table, true);
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableSwingsAWallTorchAroundTheTurnedBlock(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        cubeOnTurntable(helper, table);
        helper.setBlock(new BlockPos(5, 2, 4), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
        helper.runAfterDelay(15, () -> {
            helper.assertBlockPresent(Blocks.WALL_TORCH, new BlockPos(4, 2, 5));
            helper.assertBlockProperty(new BlockPos(4, 2, 5), WallTorchBlock.FACING, Direction.SOUTH);
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 4)).isAir(), "the old place is empty");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableSwingsLadderAndButtonToo(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        cubeOnTurntable(helper, table);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(4, 2, 3), Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ButtonBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.WALL)
                .setValue(net.minecraft.world.level.block.ButtonBlock.FACING, Direction.NORTH));
        helper.runAfterDelay(15, () -> {
            helper.assertBlockPresent(Blocks.LADDER, new BlockPos(4, 2, 3)); // west goes to north
            helper.assertBlockPresent(Blocks.STONE_BUTTON, new BlockPos(5, 2, 4)); // north goes to east
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableDropsASwingingTorchWhenItsNewPlaceIsTaken(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        cubeOnTurntable(helper, table);
        helper.setBlock(new BlockPos(5, 2, 4), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(4, 2, 5), Blocks.STONE);
        helper.runAfterDelay(15, () -> {
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 2, 5));
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 4)).isAir(), "torch left its place");
            helper.assertTrue(countItems(helper, Items.TORCH, new BlockPos(5, 2, 4), 2.0) == 1, "the torch dropped as an item");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntablePassesTheTurnUpOnlyThroughStairs(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        stairsOnTurntable(helper, table, 2); // stairs transmit: both turn
        helper.runAfterDelay(15, () -> {
            helper.assertBlockProperty(new BlockPos(4, 2, 4), StairBlock.FACING, Direction.EAST);
            helper.assertBlockProperty(new BlockPos(4, 3, 4), StairBlock.FACING, Direction.EAST);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableStopsAtABlockThatCannotTurn(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(table, MachineRegistry.TURNTABLE.get());
        helper.setBlock(table.above(1), Blocks.STONE);
        helper.setBlock(table.above(2), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        power(helper, table, true);
        helper.runAfterDelay(25, () -> {
            helper.assertBlockProperty(table.above(2), StairBlock.FACING, Direction.NORTH);
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void turntableTurnsASawAndACompanionCube(GameTestHelper helper) {
        BlockPos table = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(table, MachineRegistry.TURNTABLE.get());
        helper.setBlock(table.above(1), MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, Direction.NORTH));
        helper.setBlock(table.above(2), BtcfBlocks.get("companion_cube").defaultBlockState().setValue(CompanionCubeBlock.FACING, Direction.NORTH));
        power(helper, table, true);
        helper.runAfterDelay(15, () -> {
            helper.assertBlockProperty(table.above(1), SawBlock.FACING, Direction.EAST);
            helper.assertBlockProperty(table.above(2), CompanionCubeBlock.FACING, Direction.EAST);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- block dispenser

    private static BlockDispenserBlockEntity dispenser(GameTestHelper helper, BlockPos pos, Direction facing) {
        MachineTestSupport.clean(helper);
        helper.setBlock(pos, MachineRegistry.BLOCK_DISPENSER.get().defaultBlockState().setValue(BlockDispenserBlock.FACING, facing));
        return (BlockDispenserBlockEntity) helper.getBlockEntity(pos);
    }

    private static int countInside(BlockDispenserBlockEntity be, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < be.getContainerSize(); i++) {
            if (be.getItem(i).is(item)) {
                n += be.getItem(i).getCount();
            }
        }
        return n;
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserThrowsAnEggAndAnArrow(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        be.setItem(0, new ItemStack(Items.EGG, 2));
        be.setItem(1, new ItemStack(Items.ARROW, 2));
        BlockPos redstone = new BlockPos(2, 1, 3);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 1, "an egg was thrown, left " + be.getItem(0).getCount());
            helper.setBlock(redstone, Blocks.AIR);
        });
        helper.runAfterDelay(30, () -> helper.setBlock(redstone, Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(be.getItem(1).getCount() == 1, "an arrow was shot, left " + be.getItem(1).getCount());
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserDoesNotThrowOtherItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        be.setItem(0, new ItemStack(Items.APPLE, 2));
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 2, "an apple stays inside");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserShootsBroadheadAndRottenArrows(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        net.minecraft.world.item.Item broadhead = BtcfItems.get("broadhead_arrow");
        net.minecraft.world.item.Item rotten = BtcfItems.get("rotten_arrow");
        be.setItem(0, new ItemStack(broadhead, 2));
        be.setItem(1, new ItemStack(rotten, 2));
        BlockPos redstone = new BlockPos(2, 1, 3);
        pulseDown(helper, redstone, 5, 15);
        pulseDown(helper, redstone, 25, 35);
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 1, "a broadhead arrow was shot, left " + be.getItem(0).getCount());
            helper.assertTrue(be.getItem(1).getCount() == 1, "a rotten arrow was shot, left " + be.getItem(1).getCount());
            helper.succeed();
        });
    }

    private static void pulseDown(GameTestHelper helper, BlockPos redstone, int onAt, int offAt) {
        helper.runAfterDelay(onAt, () -> helper.setBlock(redstone, Blocks.REDSTONE_BLOCK));
        helper.runAfterDelay(offAt, () -> helper.setBlock(redstone, Blocks.AIR));
    }

    @GameTest(template = ROOM, timeoutTicks = 120)
    public static void blockDispenserTakesOnlyRipeCrops(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        helper.setBlock(new BlockPos(3, 0, 4), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.GLOWSTONE); // the room is dark and a crop pops off without light
        helper.setBlock(front, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3));
        BlockPos redstone = new BlockPos(2, 1, 3);
        pulseDown(helper, redstone, 5, 15);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(Blocks.WHEAT, front);
            helper.assertTrue(countInside(be, Items.WHEAT) + countInside(be, Items.WHEAT_SEEDS) == 0, "a young crop is left alone");
            helper.setBlock(front, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        });
        pulseDown(helper, redstone, 40, 55);
        helper.runAfterDelay(75, () -> {
            helper.assertTrue(helper.getBlockState(front).isAir(), "the ripe crop is taken");
            helper.assertTrue(countInside(be, Items.WHEAT) >= 1, "wheat inside");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserLeavesBedrockAndTakesAPlainBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        helper.setBlock(front, Blocks.BEDROCK);
        BlockPos redstone = new BlockPos(2, 1, 3);
        pulseDown(helper, redstone, 5, 15);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(Blocks.BEDROCK, front);
            helper.setBlock(front, Blocks.COBBLESTONE);
        });
        pulseDown(helper, redstone, 35, 50);
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(helper.getBlockState(front).isAir(), "cobblestone taken");
            helper.assertTrue(countInside(be, Items.COBBLESTONE) == 1, "cobblestone inside");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserTurnsAWolfIntoACompanionCube(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 4));
        BlockPos redstone = new BlockPos(2, 1, 3);
        pulseDown(helper, redstone, 5, 15);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(wolf.isRemoved(), "the wolf is gone");
            helper.assertTrue(countInside(be, BtcfBlocks.get("companion_cube").asItem()) == 1, "a companion cube is inside");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserShearsASheepIntoWool(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 1, 4));
        BlockPos redstone = new BlockPos(2, 1, 3);
        pulseDown(helper, redstone, 5, 15);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(sheep.isSheared(), "the sheep is sheared");
            helper.assertTrue(countInside(be, io.github.neworangecatfish.btcf.registry.BtcfItems.get("white_wool_piece")) == 2, "2 wool pieces inside");
            helper.assertTrue(countItems(helper, Items.STRING, new BlockPos(3, 1, 4), 4.0) == 2, "two strings are spat out");
            helper.succeed();
        });
    }

    /** Puts {@code front} in front of an east facing dispenser, drops the power and waits for the pulse to be handled. */
    private static BlockDispenserBlockEntity takeFront(GameTestHelper helper, BlockState front, java.util.function.Consumer<BlockDispenserBlockEntity> check) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos redstone = new BlockPos(2, 1, 3);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        helper.setBlock(new BlockPos(3, 1, 4), front);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(pos, BlockDispenserBlock.TRIGGERED, true))
                .thenExecute(() -> helper.setBlock(redstone, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertBlockProperty(pos, BlockDispenserBlock.TRIGGERED, false))
                .thenExecute(() -> check.accept(be))
                .thenSucceed();
        return be;
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserTakesAWorkStumpAsALog(GameTestHelper helper) {
        BlockState stump = BtcfBlocks.get("work_stump").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.WOOD, 1); // spruce
        takeFront(helper, stump, be -> {
            helper.assertTrue(countInside(be, Items.SPRUCE_LOG) == 1, "a spruce log is inside");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 4)).isAir(), "the stump is gone");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserTakesAWallTorchAsTheTorchItem(GameTestHelper helper) {
        BlockState torch = BtcfBlocks.wallTorch("finite_burning_torch").defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.EAST);
        takeFront(helper, torch, be -> {
            helper.assertTrue(countInside(be, BtcfItems.get("finite_burning_torch")) == 1, "the crude torch item is inside");
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 4)).isAir(), "the torch is gone");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserLeavesDeepRoughStone(GameTestHelper helper) {
        takeFront(helper, BtcfBlocks.get("deep_strata_rough_stone").defaultBlockState(), be -> {
            helper.assertBlockPresent(BtcfBlocks.get("deep_strata_rough_stone"), new BlockPos(3, 1, 4));
            helper.assertTrue(be.isEmpty(), "nothing was taken");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserTakesAChewedLog(GameTestHelper helper) {
        takeFront(helper, BtcfBlocks.get("oak_chewed_log").defaultBlockState(), be -> {
            helper.assertTrue(countInside(be, BtcfItems.get("oak_chewed_log")) == 1, "the chewed log is inside");
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserTakesAChickenIntoAnEgg(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        var chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(3, 1, 4));
        pulseDown(helper, new BlockPos(2, 1, 3), 5, 15);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(chicken.isRemoved(), "the chicken is gone");
            helper.assertTrue(countInside(be, Items.EGG) == 1, "an egg is inside");
            helper.succeed();
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void blockDispenserLightsAMiningChargeInsteadOfPlacingIt(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        be.setItem(0, new ItemStack(BtcfItems.get("mining_charge"), 2));
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(be.getItem(0).getCount() == 1, "one charge used, left " + be.getItem(0).getCount());
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 4)).isAir(), "no block was placed");
            var charges = helper.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.automation.MiningChargeEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(3, 1, 4))).inflate(1.0));
            helper.assertTrue(charges.size() == 1, "a lit charge is in front, found " + charges.size());
            charges.forEach(net.minecraft.world.entity.Entity::discard);
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- finite torch burn counter

    @GameTest(template = ROOM, timeoutTicks = 100)
    public static void finiteTorchCountsDownAndItsItemKeepsTheTimeFromADispenser(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 4);
        BlockPos front = new BlockPos(3, 1, 4);
        BlockPos redstone = new BlockPos(2, 1, 3);
        floor(helper);
        BlockDispenserBlockEntity be = dispenser(helper, pos, Direction.EAST);
        helper.setBlock(front, BtcfBlocks.get("finite_burning_torch"));
        io.github.neworangecatfish.btcf.torch.FiniteTorch.setRemaining(helper.getLevel(), helper.absolutePos(front), 5000);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(pos, BlockDispenserBlock.TRIGGERED, true))
                .thenExecute(() -> helper.setBlock(redstone, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(countInside(be, BtcfItems.get("finite_burning_torch")) == 1, "the torch is inside"))
                .thenExecute(() -> {
                    ItemStack torch = ItemStack.EMPTY;
                    for (int i = 0; i < be.getContainerSize(); i++) {
                        if (be.getItem(i).is(BtcfItems.get("finite_burning_torch"))) torch = be.getItem(i);
                    }
                    long left = torch.getTag().getLong("outTime") - io.github.neworangecatfish.btcf.torch.FiniteTorch.clock(helper.getLevel());
                    helper.assertTrue(left > 4000 && left <= 5000, "the item keeps the burn time, left " + left);
                })
                .thenSucceed();
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void finiteTorchPlacedFromAnItemResumesItsBurnTime(GameTestHelper helper) {
        floor(helper);
        BlockPos at = new BlockPos(3, 1, 3);
        var level = helper.getLevel();
        long now = io.github.neworangecatfish.btcf.torch.FiniteTorch.clock(level);
        helper.setBlock(at, BtcfBlocks.get("finite_burning_torch"));
        ItemStack worn = new ItemStack(BtcfItems.get("finite_burning_torch"));
        worn.getOrCreateTag().putLong("outTime", now + 3000);
        io.github.neworangecatfish.btcf.torch.FiniteTorch.placedBy(level, helper.absolutePos(at), worn);
        int left = io.github.neworangecatfish.btcf.torch.FiniteTorch.remaining(level, helper.absolutePos(at));
        helper.assertTrue(left > 2900 && left <= 3000, "a worn torch resumes, left " + left);
        // an expired or absurd time gives a full day (BTW)
        ItemStack bad = new ItemStack(BtcfItems.get("finite_burning_torch"));
        bad.getOrCreateTag().putLong("outTime", now - 50);
        io.github.neworangecatfish.btcf.torch.FiniteTorch.placedBy(level, helper.absolutePos(at), bad);
        left = io.github.neworangecatfish.btcf.torch.FiniteTorch.remaining(level, helper.absolutePos(at));
        helper.assertTrue(left > 23900, "an invalid time gives a full day, left " + left);
        helper.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 60)
    public static void brokenFiniteTorchDropsItWithItsBurnTimeAndASpentOneDropsNothing(GameTestHelper helper) {
        floor(helper);
        BlockPos at = new BlockPos(3, 1, 3);
        var level = helper.getLevel();
        helper.setBlock(at, BtcfBlocks.get("finite_burning_torch"));
        io.github.neworangecatfish.btcf.torch.FiniteTorch.setRemaining(level, helper.absolutePos(at), 7000);
        level.destroyBlock(helper.absolutePos(at), true);
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(at)).inflate(1.5));
        helper.assertTrue(drops.size() == 1 && drops.get(0).getItem().hasTag() && drops.get(0).getItem().getTag().contains("outTime"),
                "the dropped torch carries its burn time, drops " + drops.size());
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        helper.setBlock(at, BtcfBlocks.get("finite_burning_torch"));
        io.github.neworangecatfish.btcf.torch.FiniteTorch.setRemaining(level, helper.absolutePos(at), 0);
        level.destroyBlock(helper.absolutePos(at), true);
        helper.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(at)).inflate(1.5)).isEmpty(), "a spent torch drops nothing");
        helper.succeed();
    }

    @GameTest(template = ROOM, timeoutTicks = 260)
    public static void millstoneGrindsACompanionCubeIntoStringButNotASlabIntoString(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 1, 4);
        floor(helper);
        helper.setBlock(pos, MachineRegistry.MILLSTONE.get());
        io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity be =
                (io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, new ItemStack(BtcfItems.get("companion_cube")));
        helper.assertTrue(be.containsWholeCompanionCube(), "a companion cube in the stone is a whole cube");
        power(helper, pos, true);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(be.getItem(0).isEmpty(), "the cube is ground"))
                .thenExecute(() -> {
                    helper.assertTrue(countItems(helper, Items.STRING, pos, 3) > 0, "the cube leaves string");
                    be.setItem(0, new ItemStack(BtcfItems.get("companion_slab")));
                    helper.assertTrue(!be.containsWholeCompanionCube(), "a slab is not a whole cube");
                }).thenSucceed();
    }
}
