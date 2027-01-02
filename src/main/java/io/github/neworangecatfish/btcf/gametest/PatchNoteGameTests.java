package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.log.ChewedLogBlock;
import io.github.neworangecatfish.btcf.machine.DispenserRules;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.GearBoxBlock;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.power.PowerWalk;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.torch.FiniteTorch;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Bugs that BTW, Nightmare Mode or MITE fixed in their patch notes and that this mod also had. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PatchNoteGameTests {
    private static final String ARENA = "power_arena";
    private static final String BATCH = "patchNotes";

    // ------------------------------------------------------------------ BTW 3.1.0: a loop of gear boxes kept its own power

    private static final BlockPos[] BOXES = {new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(3, 1, 3), new BlockPos(1, 1, 3)};
    /** The side each box takes its power from, so that power goes round: box 0, 1, 2, 3 and back to 0. */
    private static final Direction[] INPUTS = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    private static final BlockPos FEED = new BlockPos(1, 1, 2);

    private static BlockState axle(Direction.Axis axis) {
        return PowerRegistry.AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, axis);
    }

    private static void ring(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 1, 1), axle(Direction.Axis.X));
        h.setBlock(new BlockPos(3, 1, 2), axle(Direction.Axis.Z));
        h.setBlock(new BlockPos(2, 1, 3), axle(Direction.Axis.X));
        for (int i = 0; i < 4; i++) {
            h.setBlock(BOXES[i], PowerRegistry.GEAR_BOX.get().defaultBlockState().setValue(GearBoxBlock.FACING, INPUTS[i]));
        }
        h.setBlock(FEED, PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
    }

    private static int onCount(GameTestHelper h) {
        int n = 0;
        for (BlockPos p : BOXES) {
            if (h.getBlockState(p).getValue(GearBoxBlock.ON)) n++;
        }
        return n;
    }

    /** What a mill does to its axle when it stops (MillAxles.swap and the gear box recheck after it). */
    private static void millStops(GameTestHelper h, BlockPos axlePos) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(axlePos);
        level.setBlock(abs, axle(level.getBlockState(abs).getValue(AxleBlock.AXIS)), 3);
        AxleBlock.recompute(level, abs);
        PowerWalk.recheckGearBoxesAlong(level, abs);
    }

    @GameTest(template = ARENA, timeoutTicks = 600, batch = BATCH)
    public static void aLoopOfGearBoxesStopsWhenTheMillStops(GameTestHelper h) {
        ring(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(onCount(h) == 4, "the mill starts all 4 gear boxes, on: " + onCount(h)))
                .thenExecute(() -> millStops(h, FEED))
                .thenExecuteAfter(100, () -> h.assertTrue(onCount(h) == 0, "no gear box keeps itself running without a mill, on: " + onCount(h)))
                .thenSucceed();
    }

    @GameTest(template = ARENA, timeoutTicks = 600, batch = BATCH)
    public static void aLoopOfGearBoxesRunsWhileTheMillRuns(GameTestHelper h) {
        ring(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(onCount(h) == 4, "the mill starts all 4 gear boxes, on: " + onCount(h)))
                .thenExecuteAfter(200, () -> h.assertTrue(onCount(h) == 4, "they stay on, on: " + onCount(h)))
                .thenSucceed();
    }

    // ------------------------------------------------------------------ block dispenser: taking a block must not make or lose items

    private static List<ItemStack> taken(GameTestHelper h, BlockState state) {
        return DispenserRules.retrieved(h.getLevel(), h.absolutePos(new BlockPos(5, 5, 5)), state);
    }

    private static void expectTaken(GameTestHelper h, BlockState state, int count) {
        List<ItemStack> got = taken(h, state);
        h.assertTrue(got != null && got.size() == 1 && got.get(0).getCount() == count, state + " should give " + count + " but gave " + got);
    }

    private static void expectLeft(GameTestHelper h, BlockState state) {
        List<ItemStack> got = taken(h, state);
        h.assertTrue(got == null, state + " must stay where it is but gave " + got);
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void aDispensedChewedLogStaysChewed(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3), cell = floor.above();
        h.setBlock(floor, Blocks.STONE);
        for (boolean stump : new boolean[] {false, true}) {
            BlockState chewed = BtcfBlocks.get("oak_chewed_log").defaultBlockState()
                    .setValue(ChewedLogBlock.DAMAGE, 2).setValue(ChewedLogBlock.STUMP, stump);
            List<ItemStack> got = taken(h, chewed);
            h.assertTrue(got != null && got.size() == 1, "taken: " + got);
            h.setBlock(cell, Blocks.AIR);
            ((BlockItem) got.get(0).getItem()).place(new DirectionalPlaceContext(h.getLevel(), h.absolutePos(cell), Direction.DOWN,
                    got.get(0), Direction.UP));
            BlockState placed = h.getBlockState(cell);
            h.assertTrue(placed.getBlock() instanceof ChewedLogBlock && placed.getValue(ChewedLogBlock.DAMAGE) == 2
                    && !placed.getValue(ChewedLogBlock.STUMP), "placed again with its damage, not as a stump: " + placed);
        }
        ItemStack fresh = taken(h, BtcfBlocks.get("oak_chewed_log").defaultBlockState()).get(0);
        h.assertTrue(!fresh.hasTag(), "an unchewed one stacks with new ones: " + fresh.getTag());
        h.succeed();
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void theDispenserGivesEveryPieceOfAStackedBlock(GameTestHelper h) {
        expectTaken(h, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 2);
        expectTaken(h, Blocks.OAK_SLAB.defaultBlockState(), 1);
        expectTaken(h, BtcfBlocks.get("dirt_slab").defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 2);
        expectTaken(h, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4), 4);
        expectTaken(h, BtcfBlocks.get("plain_candle").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT, 3), 3);
        expectTaken(h, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 3).setValue(SeaPickleBlock.WATERLOGGED, false), 3);
        expectTaken(h, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 5), 5);
        h.succeed();
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void theDispenserLeavesWhatItWouldDuplicate(GameTestHelper h) {
        expectTaken(h, Blocks.CAKE.defaultBlockState(), 1);
        expectLeft(h, Blocks.CAKE.defaultBlockState().setValue(CakeBlock.BITES, 3));
        expectLeft(h, Blocks.POWDER_SNOW.defaultBlockState()); // would hand out the bucket too
        expectLeft(h, Blocks.BUDDING_AMETHYST.defaultBlockState());
        expectLeft(h, Blocks.REINFORCED_DEEPSLATE.defaultBlockState());
        expectLeft(h, Blocks.FROGSPAWN.defaultBlockState());
        expectLeft(h, BtcfBlocks.get("carrot_crop").defaultBlockState()); // BTW: only a ripe crop can be taken
        h.succeed();
    }

    // ------------------------------------------------------------------ BTW 3.1.0: a carried or dropped burning crude torch

    private static ItemStack torch(String name, long outTime) {
        ItemStack s = new ItemStack(BtcfItems.get(name), 3);
        s.getOrCreateTag().putLong(FiniteTorch.OUT_TIME, outTime);
        return s;
    }

    private static Player survivor(GameTestHelper h, BlockPos at) {
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = false;
        Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(at));
        p.setPos(v.x, v.y, v.z);
        return p;
    }

    private static void carry(GameTestHelper h, Player p) {
        Container inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) s.inventoryTick(h.getLevel(), p, i, false);
        }
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void aCarriedBurningTorchBurnsOut(GameTestHelper h) {
        long now = FiniteTorch.clock(h.getLevel());
        Player p = survivor(h, new BlockPos(5, 1, 5));
        p.getInventory().setItem(0, torch("finite_burning_torch", now + 1000));
        p.getInventory().setItem(1, torch("finite_burning_torch", now - 1));
        for (int i = 0; i < 3; i++) carry(h, p);
        h.assertTrue(p.getInventory().getItem(0).getCount() == 3, "a torch with time left stays: " + p.getInventory().getItem(0));
        h.assertTrue(p.getInventory().getItem(1).isEmpty(), "a spent torch is used up: " + p.getInventory().getItem(1));
        h.succeed();
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void waterPutsOutCarriedTorches(GameTestHelper h) {
        BlockPos feet = new BlockPos(8, 1, 8);
        h.setBlock(feet.below(), Blocks.STONE);
        h.setBlock(feet, Blocks.WATER);
        h.setBlock(feet.above(), Blocks.WATER);
        long now = FiniteTorch.clock(h.getLevel());
        Player p = survivor(h, feet);
        p.getInventory().setItem(0, torch("finite_burning_torch", now + 1000));
        p.getInventory().offhand.set(0, new ItemStack(BtcfItems.get("infinite_burning_torch"), 4));
        for (int i = 0; i < 3; i++) carry(h, p);
        h.assertTrue(p.getInventory().getItem(0).isEmpty(), "the crude torches are gone: " + p.getInventory().getItem(0));
        ItemStack off = p.getOffhandItem();
        h.assertTrue(off.is(BtcfItems.get("infinite_unlit_torch")) && off.getCount() == 4, "the lasting torches are only put out: " + off);
        h.setBlock(feet, Blocks.AIR);
        h.setBlock(feet.above(), Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void waterPutsOutADroppedTorch(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos wet = new BlockPos(11, 1, 11), dry = new BlockPos(13, 1, 11);
        h.setBlock(wet.below(), Blocks.STONE);
        h.setBlock(wet, Blocks.WATER);
        long now = FiniteTorch.clock(level);
        for (BlockPos at : new BlockPos[] {wet, dry}) {
            Vec3 v = h.absoluteVec(Vec3.atCenterOf(at));
            ItemEntity e = new ItemEntity(level, v.x, v.y, v.z, torch("finite_burning_torch", now + 1000));
            level.addFreshEntity(e);
            e.baseTick(); // notices the water
            e.getItem().onEntityItemUpdate(e);
            h.assertTrue(e.isRemoved() == at.equals(wet), "only the torch in water goes out, at " + at);
            e.discard();
        }
        h.setBlock(wet, Blocks.AIR);
        h.succeed();
    }

    // ------------------------------------------------------------------ BTW 3.0.0: comparators read what a machine holds

    @GameTest(template = ARENA, batch = BATCH)
    public static void comparatorsReadTheMachines(GameTestHelper h) {
        String[] names = {"millstone", "cauldron", "crucible", "pulley", "oven"};
        for (int i = 0; i < names.length; i++) {
            BlockPos at = new BlockPos(2 + i * 2, 1, 13);
            h.setBlock(at.below(), Blocks.STONE);
            h.setBlock(at, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, names[i])));
            ServerLevel level = h.getLevel();
            BlockPos abs = h.absolutePos(at);
            BlockState state = level.getBlockState(abs);
            h.assertTrue(state.hasAnalogOutputSignal() && state.getAnalogOutputSignal(level, abs) == 0, names[i] + " reads empty");
            var be = level.getBlockEntity(abs);
            if (be instanceof Container c) {
                c.setItem(0, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
            } else {
                be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).orElseThrow(IllegalStateException::new)
                        .insertItem(0, new ItemStack(io.github.neworangecatfish.btcf.power.PowerRegistry.ROPE_ITEM.get(), 64), false);
            }
            h.assertTrue(state.getAnalogOutputSignal(level, abs) > 0, names[i] + " reads its contents");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ Nightmare Mode: magic arrows could be multiplied

    private static int magicArrows(Player p) {
        return p.getInventory().countItem(io.github.neworangecatfish.btcf.nightmare.NightmareItems.MAGIC_ARROW.get());
    }

    private static net.minecraft.world.entity.projectile.AbstractArrow magicArrow(GameTestHelper h, Player p) {
        var item = (io.github.neworangecatfish.btcf.nightmare.MagicArrowItem) io.github.neworangecatfish.btcf.nightmare.NightmareItems.MAGIC_ARROW.get();
        var arrow = item.createArrow(h.getLevel(), new ItemStack(item), p);
        arrow.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.ALLOWED; // what a bow sets for a player
        return arrow;
    }

    private static void hits(net.minecraft.world.entity.projectile.AbstractArrow arrow, net.minecraft.world.entity.LivingEntity target, int times) {
        for (int i = 0; i < times; i++) {
            io.github.neworangecatfish.btcf.nightmare.EclipseBeasts.onImpact(new net.minecraftforge.event.entity.ProjectileImpactEvent(
                    arrow, new net.minecraft.world.phys.EntityHitResult(target)));
        }
    }

    @GameTest(template = ARENA, batch = BATCH)
    public static void aMagicArrowComesBackOnceAndNeverFromAFreeShot(GameTestHelper h) {
        BlockPos at = new BlockPos(8, 1, 3);
        h.setBlock(at.below(), Blocks.STONE);
        var target = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, at);
        Player p = survivor(h, new BlockPos(5, 1, 3));
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(net.minecraft.world.item.Items.STICK));

        var free = magicArrow(h, p);
        free.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.CREATIVE_ONLY; // an Infinity shot
        hits(free, target, 60);
        h.assertTrue(magicArrows(p) == 0, "a free shot pays nothing back, even with the bow put away: " + magicArrows(p));

        var paid = magicArrow(h, p);
        hits(paid, target, 60); // a piercing arrow crossing a crowd
        h.assertTrue(magicArrows(p) == 1, "one arrow comes back once: " + magicArrows(p));
        h.assertTrue(paid.pickup == net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED,
                "and cannot also be picked up");
        target.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ BTW 3.1.1: the block dispenser could not place beds

    @GameTest(template = ARENA, timeoutTicks = 200, batch = BATCH)
    public static void theBlockDispenserPlacesABed(GameTestHelper h) {
        BlockPos dispenser = new BlockPos(2, 1, 9);
        for (int x = 2; x <= 5; x++) {
            for (int z = 8; z <= 10; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        h.setBlock(dispenser, net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "block_dispenser")).defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.EAST));
        var be = (Container) h.getBlockEntity(dispenser);
        be.setItem(0, new ItemStack(net.minecraft.world.item.Items.RED_BED));
        h.startSequence()
                .thenExecuteAfter(2, () -> h.setBlock(dispenser.above(), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> h.assertTrue(h.getBlockState(dispenser.east()).getBlock() == Blocks.RED_BED,
                        "the bed is placed: " + h.getBlockState(dispenser.east())))
                .thenSucceed();
    }
}
