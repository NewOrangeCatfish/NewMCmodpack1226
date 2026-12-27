package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.GearBoxBlock;
import io.github.neworangecatfish.btcf.power.HandCrankBlock;
import io.github.neworangecatfish.btcf.power.MechanicalConsumerBlock;
import io.github.neworangecatfish.btcf.power.MillEntity;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Mechanical power GameTests. Headless, no EULA. Template: a 16 x 16 x 16 air arena. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerGameTests {
    private static final String ARENA = "power_arena";

    private static BlockState axle(Direction.Axis axis) {
        return PowerRegistry.AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, axis);
    }

    private static BlockState sourceAxle(Direction.Axis axis) {
        return PowerRegistry.POWERED_AXLE.get().defaultBlockState().setValue(AxleBlock.AXIS, axis);
    }

    private static BlockState gear(Block block, Direction facing) {
        return block.defaultBlockState().setValue(GearBoxBlock.FACING, facing);
    }

    private static int levelAt(GameTestHelper h, BlockPos p) {
        BlockState s = h.getBlockState(p);
        return s.getBlock() instanceof AxleBlock a ? a.levelOf(s) : -1;
    }

    private static void expectLevel(GameTestHelper h, BlockPos p, int level) {
        int got = levelAt(h, p);
        h.assertTrue(got == level, "axle at " + p + " should be level " + level + " but is " + got + " (" + h.getBlockState(p) + ")");
    }

    /**
     * Spawns a mill and returns it, so no test searches the world for it. Its own 20 tick update is switched off:
     * every update in these tests is an explicit {@code fullUpdate()}, so the result does not depend on when the
     * entity happens to tick relative to the test (that depended on batch size and load).
     */
    @SuppressWarnings("unchecked")
    private static <T extends MillEntity> T spawnMill(GameTestHelper h, net.minecraft.world.entity.EntityType<T> type, BlockPos centre, Direction.Axis axis) {
        T m = type.create(h.getLevel());
        Vec3 v = h.absoluteVec(Vec3.atCenterOf(centre));
        m.setPos(v.x, v.y, v.z);
        m.setMillAxis(axis);
        m.setManualUpdateForTests(true);
        h.assertTrue(h.getLevel().addFreshEntity(m), "mill entity was added to the level");
        return m;
    }

    // The GameTest arena is generated deep underground, so the real sky and rain checks can never pass there.
    // Each test fixes the weather answers of its own mill (MillEntity.forceWeatherForTests); the real checks
    // are PowerWalk.openSky and PowerWalk.stormRainOn; realSkyAndStormChecksAboveGround tests them at the surface.
    private static void fixWeather(MillEntity m, boolean storm) {
        m.forceWeatherForTests(true, storm);
    }

    /** A source feeds at most 3 axles in a line: levels 3, 2, 1, and the 4th axle breaks. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void chainLengthLimit(GameTestHelper h) {
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(x));
        for (int i = 2; i <= 5; i++) h.setBlock(new BlockPos(i, 1, 1), axle(x));
        h.succeedWhen(() -> {
            expectLevel(h, new BlockPos(2, 1, 1), 3);
            expectLevel(h, new BlockPos(3, 1, 1), 2);
            expectLevel(h, new BlockPos(4, 1, 1), 1);
            h.assertBlockPresent(Blocks.AIR, new BlockPos(5, 1, 1));
        });
    }

    /** The power goes out again when the source goes away. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void lineDrainsWhenSourceRemoved(GameTestHelper h) {
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(x));
        for (int i = 2; i <= 4; i++) h.setBlock(new BlockPos(i, 1, 1), axle(x));
        h.startSequence()
                .thenWaitUntil(() -> expectLevel(h, new BlockPos(2, 1, 1), 3))
                .thenExecute(() -> h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR))
                .thenWaitUntil(() -> {
                    for (int i = 2; i <= 4; i++) expectLevel(h, new BlockPos(i, 1, 1), 0);
                })
                .thenSucceed();
    }

    /** A gear box that is on offers a fresh 4: source + 3 axles + gear box + 3 axles all carry power, a 4th after the gear box breaks. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void gearBoxRestartsTheChain(GameTestHelper h) {
        Direction.Axis x = Direction.Axis.X;
        BlockPos gearPos = new BlockPos(5, 1, 1);
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(x));
        for (int i = 2; i <= 4; i++) h.setBlock(new BlockPos(i, 1, 1), axle(x));
        h.setBlock(gearPos, gear(PowerRegistry.GEAR_BOX.get(), Direction.WEST));
        for (int i = 6; i <= 9; i++) h.setBlock(new BlockPos(i, 1, 1), axle(x));
        h.startSequence()
                // the gear box needs 10 ticks after its input got power: it must still be off 4 ticks after the start
                .thenExecuteAfter(4, () -> h.assertTrue(!h.getBlockState(gearPos).getValue(GearBoxBlock.ON), "gear box is still off after 4 ticks"))
                .thenWaitUntil(() -> {
                    h.assertTrue(h.getBlockState(gearPos).getValue(GearBoxBlock.ON), "gear box is on after power reached it");
                    expectLevel(h, new BlockPos(6, 1, 1), 3);
                    expectLevel(h, new BlockPos(7, 1, 1), 2);
                    expectLevel(h, new BlockPos(8, 1, 1), 1);
                    h.assertBlockPresent(Blocks.AIR, new BlockPos(9, 1, 1));
                })
                .thenSucceed();
    }

    /** A redstone clutch is a gear box that is forced off by redstone, and restarts when redstone goes. */
    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void clutchCutsAndRestarts(GameTestHelper h) {
        Direction.Axis x = Direction.Axis.X;
        BlockPos clutch = new BlockPos(3, 1, 1);
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(x));
        h.setBlock(new BlockPos(2, 1, 1), axle(x));
        h.setBlock(clutch, gear(PowerRegistry.REDSTONE_CLUTCH.get(), Direction.WEST));
        h.setBlock(new BlockPos(4, 1, 1), axle(x));
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertTrue(h.getBlockState(clutch).getValue(GearBoxBlock.ON), "clutch is on");
                    expectLevel(h, new BlockPos(4, 1, 1), 3);
                })
                .thenExecute(() -> h.setBlock(new BlockPos(3, 2, 1), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> {
                    h.assertTrue(!h.getBlockState(clutch).getValue(GearBoxBlock.ON), "clutch is off with redstone");
                    expectLevel(h, new BlockPos(4, 1, 1), 0);
                })
                .thenExecute(() -> h.setBlock(new BlockPos(3, 2, 1), Blocks.AIR))
                .thenWaitUntil(() -> {
                    h.assertTrue(h.getBlockState(clutch).getValue(GearBoxBlock.ON), "clutch is on again");
                    expectLevel(h, new BlockPos(4, 1, 1), 3);
                })
                .thenSucceed();
    }

    /** A machine turns on when an axle that points at it carries power and off when the power goes. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void consumerTurnsOnAndOff(GameTestHelper h) {
        Direction.Axis x = Direction.Axis.X;
        BlockPos machine = new BlockPos(3, 1, 1);
        h.setBlock(machine, PowerRegistry.MECHANICAL_INDICATOR.get());
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(x));
        h.setBlock(new BlockPos(2, 1, 1), axle(x));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "machine is on"))
                .thenExecute(() -> h.setBlock(new BlockPos(1, 1, 1), Blocks.AIR))
                .thenWaitUntil(() -> h.assertTrue(!h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "machine is off again"))
                .thenSucceed();
    }

    /**
     * The Create hook: a MechPower.ShaftSource installed by Create turns a machine on, and a machine that only knows
     * the BTW axles still works without it. Own batch, because the hook is global.
     */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = "btcf_shaft_source")
    public static void extraShaftSourcePowersAConsumer(GameTestHelper h) {
        BlockPos machine = new BlockPos(3, 1, 1);
        BlockPos shaft = new BlockPos(2, 1, 1);
        h.setBlock(machine, PowerRegistry.MECHANICAL_INDICATOR.get());
        var old = io.github.neworangecatfish.btcf.power.MechPower.shaftSource;
        // a pretend shaft: a gold block on the side counts as a running shaft pointing at the machine
        io.github.neworangecatfish.btcf.power.MechPower.shaftSource = (level, pos, side) -> level.getBlockState(pos.relative(side)).is(Blocks.GOLD_BLOCK);
        h.setBlock(shaft, Blocks.GOLD_BLOCK);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "powered through the extra source"))
                .thenExecute(() -> h.setBlock(shaft, Blocks.AIR))
                .thenWaitUntil(() -> h.assertTrue(!h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "off again"))
                .thenExecute(() -> io.github.neworangecatfish.btcf.power.MechPower.shaftSource = old)
                .thenSucceed();
    }

    /** An axle that does not point at the machine gives it nothing (checked every tick for 40 ticks). */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void axleMustPointAtMachine(GameTestHelper h) {
        BlockPos machine = new BlockPos(3, 1, 1);
        h.setBlock(machine, PowerRegistry.MECHANICAL_INDICATOR.get());
        h.setBlock(new BlockPos(1, 1, 1), sourceAxle(Direction.Axis.Z));
        h.setBlock(new BlockPos(2, 1, 1), axle(Direction.Axis.Z)); // beside the machine, pointing north/south
        h.startSequence()
                .thenExecuteFor(40, () -> h.assertTrue(!h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "machine stays off"))
                .thenSucceed();
    }

    /** Hand crank: powers the machine next to it for 48 ticks, then off; it never feeds an axle. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void handCrankPowersAdjacentMachine(GameTestHelper h) {
        BlockPos crank = new BlockPos(2, 1, 1);
        BlockPos machine = new BlockPos(3, 1, 1);
        h.setBlock(new BlockPos(2, 0, 1), Blocks.STONE);
        h.setBlock(crank, PowerRegistry.HAND_CRANK.get());
        h.setBlock(machine, PowerRegistry.MECHANICAL_INDICATOR.get());
        Player player = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(crank);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        h.getBlockState(crank).use(h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertTrue(HandCrankBlock.isOn(h.getBlockState(crank)), "crank is on");
                    h.assertTrue(h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "machine is on while the crank turns");
                })
                .thenWaitUntil(() -> {
                    h.assertTrue(!HandCrankBlock.isOn(h.getBlockState(crank)), "crank is off after its turn");
                    h.assertTrue(!h.getBlockState(machine).getValue(MechanicalConsumerBlock.POWERED), "machine is off again");
                })
                .thenSucceed();
    }

    /** A crank that touches two machines breaks when used. */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void handCrankWithTwoMachinesBreaks(GameTestHelper h) {
        BlockPos crank = new BlockPos(2, 1, 1);
        h.setBlock(new BlockPos(2, 0, 1), Blocks.STONE);
        h.setBlock(crank, PowerRegistry.HAND_CRANK.get());
        h.setBlock(new BlockPos(3, 1, 1), PowerRegistry.MECHANICAL_INDICATOR.get());
        h.setBlock(new BlockPos(1, 1, 1), PowerRegistry.MECHANICAL_INDICATOR.get());
        Player player = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(crank);
        h.getBlockState(crank).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertBlockPresent(Blocks.AIR, crank);
        h.succeed();
    }

    /** A wind mill in clear weather turns its axle into a source axle and feeds a machine. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void windMillGivesPower(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(c, axle(x));
        h.setBlock(c.east(), axle(x));
        h.setBlock(c.east(2), PowerRegistry.MECHANICAL_INDICATOR.get());
        var m = spawnMill(h, PowerRegistry.WINDMILL_ENTITY.get(), c, x);
        fixWeather(m, false);
        m.fullUpdate();
        h.assertTrue(m.isGivingPower(), "wind mill gives power in clear weather");
        h.assertTrue(h.getBlockState(c).is(PowerRegistry.POWERED_AXLE.get()), "centre axle is a source axle");
        h.assertTrue(m.getSpeed() < 0 && Math.abs(m.getSpeed()) > 0.1f && Math.abs(m.getSpeed()) < 0.13f, "normal wind speed is about -0.12, was " + m.getSpeed());
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getBlockState(c.east(2)).getValue(MechanicalConsumerBlock.POWERED), "machine at the end of the axle is on"))
                .thenExecute(() -> {
                    // block the disk: the mill drops its item and goes
                    h.setBlock(c.above(3), Blocks.STONE);
                    m.fullUpdate();
                    h.assertTrue(m.isRemoved(), "mill removed when the free area is blocked");
                })
                .thenSucceed();
    }

    /** Thunderstorm: after 30 full updates the mill breaks the first machine at each end of its axle line. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void stormOverpowerBreaksMachinesAtBothEnds(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(c, axle(x));
        h.setBlock(c.east(), axle(x));
        h.setBlock(c.east(2), axle(x));
        h.setBlock(c.east(3), PowerRegistry.MECHANICAL_INDICATOR.get());
        h.setBlock(c.west(), axle(x));
        h.setBlock(c.west(2), axle(x));
        h.setBlock(c.west(3), PowerRegistry.MECHANICAL_INDICATOR.get());
        var m = spawnMill(h, PowerRegistry.WINDMILL_ENTITY.get(), c, x);
        fixWeather(m, true);
        for (int i = 0; i < 30; i++) m.fullUpdate();
        h.assertTrue(Math.abs(m.getSpeed() + 2.0f) < 0.001f, "storm speed is -2.0, was " + m.getSpeed());
        h.assertTrue(h.getBlockState(c.east(3)).is(PowerRegistry.MECHANICAL_INDICATOR.get()), "no overpower during the 30 update grace");
        h.assertTrue(h.getBlockState(c.west(3)).is(PowerRegistry.MECHANICAL_INDICATOR.get()), "no overpower during the 30 update grace (west)");
        m.fullUpdate(); // update 31
        h.assertBlockPresent(Blocks.AIR, c.east(3));
        h.assertBlockPresent(Blocks.AIR, c.west(3));
        h.assertTrue(h.getBlockState(c.east(2)).getBlock() instanceof AxleBlock, "plain axles between are untouched");
        h.succeed();
    }

    /** No storm, no overpower, however long the mill runs. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void noOverpowerInClearWeather(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(c, axle(x));
        h.setBlock(c.east(), PowerRegistry.MECHANICAL_INDICATOR.get());
        var m = spawnMill(h, PowerRegistry.WINDMILL_ENTITY.get(), c, x);
        fixWeather(m, false);
        for (int i = 0; i < 40; i++) m.fullUpdate();
        h.assertTrue(h.getBlockState(c.east()).is(PowerRegistry.MECHANICAL_INDICATOR.get()), "machine survives clear weather");
        h.succeed();
    }

    /** Water wheel: water beside the disk turns it, and no water stops it. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void waterWheelTurnsWithWater(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 5, 8);
        Direction.Axis x = Direction.Axis.X;
        h.setBlock(c, axle(x));
        var m = spawnMill(h, PowerRegistry.WATER_WHEEL_ENTITY.get(), c, x);
        m.fullUpdate();
        h.assertTrue(!m.isGivingPower(), "no water, no power");
        h.setBlock(c.north(2), Blocks.WATER);
        m.fullUpdate();
        h.assertTrue(m.isGivingPower(), "water on one side turns the wheel");
        h.assertTrue(Math.abs(Math.abs(m.getSpeed()) - 0.25f) < 0.001f, "water wheel speed is 0.25, was " + m.getSpeed());
        h.assertTrue(h.getBlockState(c).is(PowerRegistry.POWERED_AXLE.get()), "centre axle is a source axle");
        // on a west-east axle, water on the north side pushes that side down: a negative turn about +X, as in BTW
        h.assertTrue(m.getSpeed() < 0f, "water on the north side turns a west-east wheel backwards, speed " + m.getSpeed());
        h.setBlock(c.north(2), Blocks.AIR);
        m.fullUpdate();
        h.assertTrue(!m.isGivingPower(), "wheel stops without water");
        h.assertTrue(h.getBlockState(c).is(PowerRegistry.AXLE.get()), "axle is plain again");
        h.succeed();
    }

    /** Vertical wind mill: all 7 axles of the column become source axles. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void verticalWindMillPowersItsColumn(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 6, 8);
        for (int dy = -3; dy <= 3; dy++) h.setBlock(c.above(dy), axle(Direction.Axis.Y));
        var m = spawnMill(h, PowerRegistry.VERTICAL_WINDMILL_ENTITY.get(), c, Direction.Axis.Y);
        fixWeather(m, false);
        m.fullUpdate();
        h.assertTrue(m.isGivingPower(), "vertical wind mill gives power");
        for (int dy = -3; dy <= 3; dy++) {
            h.assertTrue(h.getBlockState(c.above(dy)).is(PowerRegistry.POWERED_AXLE.get()), "column axle " + dy + " is a source axle");
        }
        h.succeed();
    }

    // ---- pulley, anchor, platform ----------------------------------------------------------------------------------

    private static void buildHangingPlatform(GameTestHelper h, BlockPos pulley, int ropeBlocks, int anchorY) {
        h.setBlock(pulley, PowerRegistry.PULLEY.get());
        for (int i = 1; i <= ropeBlocks; i++) h.setBlock(pulley.below(i), PowerRegistry.ROPE.get());
        BlockPos anchor = new BlockPos(pulley.getX(), anchorY, pulley.getZ());
        h.setBlock(anchor, PowerRegistry.ANCHOR.get());
        h.setBlock(anchor.below(), PowerRegistry.PLATFORM.get());
        h.setBlock(anchor.below().east(), PowerRegistry.PLATFORM.get());
        h.setBlock(anchor.below().west(), PowerRegistry.PLATFORM.get());
    }

    /** Mechanical power raises the anchor and its platforms one block per 20 ticks; it stops under the pulley and the rope goes back into it. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void pulleyRaisesPlatformWithPower(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 8, 3);
        buildHangingPlatform(h, pulley, 2, 5);
        RealModTestSupport.powerPulleyFromWest(h, pulley, sourceAxle(Direction.Axis.X));
        h.succeedWhen(() -> {
            h.assertBlockPresent(PowerRegistry.ANCHOR.get(), new BlockPos(3, 7, 3));
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(3, 6, 3));
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(4, 6, 3));
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(2, 6, 3));
            h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 5, 3));
            h.assertBlockNotPresent(PowerRegistry.ROPE.get(), new BlockPos(3, 6, 3));
            var be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class);
            h.assertTrue(be.getRope() == 2, "the 2 rope blocks went back into the pulley, it holds " + be.getRope());
            h.assertTrue(h.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.power.MovingPlatformEntity.class,
                    new net.minecraft.world.phys.AABB(h.absolutePos(pulley)).inflate(20)).isEmpty(), "no moving platform is left");
        });
    }

    /** No power, no redstone, rope in the pulley: the platform goes down until it meets a solid block, rope follows. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void pulleyLowersPlatformAndStopsOnSolid(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 4, 3);
        h.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        h.setBlock(new BlockPos(4, 0, 3), Blocks.STONE);
        h.setBlock(new BlockPos(2, 0, 3), Blocks.STONE);
        buildHangingPlatform(h, pulley, 0, 3);
        io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class).addRope(5);
        h.succeedWhen(() -> {
            h.assertBlockPresent(PowerRegistry.ANCHOR.get(), new BlockPos(3, 2, 3));
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(3, 1, 3));
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(4, 1, 3));
            h.assertBlockPresent(PowerRegistry.ROPE.get(), new BlockPos(3, 3, 3));
            var be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class);
            h.assertTrue(be.getRope() == 4, "one rope was used, the pulley holds " + be.getRope());
        });
    }

    /** A thing lying on a platform beside the anchor rides down with it instead of falling through. */
    @GameTest(template = ARENA, timeoutTicks = 300, batch = "pulley_rider")
    public static void whatLiesOnALoweringPlatformStaysOnIt(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 8, 3);
        for (int x = 2; x <= 4; x++) h.setBlock(new BlockPos(x, 0, 3), Blocks.STONE);
        buildHangingPlatform(h, pulley, 0, 7);
        var item = h.spawnItem(net.minecraft.world.item.Items.BRICK, 2.5F, 7.0F, 3.5F);
        item.setDeltaMovement(0, 0, 0);
        io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class).addRope(16);
        // while it moves the item is never under the platform top
        h.onEachTick(() -> {
            var moving = h.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.power.MovingPlatformEntity.class,
                    new net.minecraft.world.phys.AABB(h.absolutePos(pulley)).inflate(12));
            if (!moving.isEmpty() && moving.get(0).tickCount > 5) {
                double top = moving.get(0).getY();
                h.assertTrue(item.getY() > top - 0.6, "the item fell through: it is at " + item.getY() + ", the platform top at " + top);
            }
        });
        h.succeedWhen(() -> {
            h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(2, 1, 3));
            double top = h.absolutePos(new BlockPos(2, 2, 3)).getY();
            h.assertTrue(Math.abs(item.getY() - top) < 0.2, "the item lies on the landed platform, at " + (item.getY() - top));
        });
    }

    /** Rope put in long after the pulley was placed (through its screen or a hopper) still starts it. */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = "pulley_late_rope")
    public static void ropeAddedLaterStartsThePulley(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 4, 3);
        for (int x = 2; x <= 4; x++) h.setBlock(new BlockPos(x, 0, 3), Blocks.STONE);
        buildHangingPlatform(h, pulley, 0, 3);
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(PowerRegistry.ANCHOR.get(), new BlockPos(3, 3, 3));
            var be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class);
            be.getItems().insertItem(0, new net.minecraft.world.item.ItemStack(PowerRegistry.ROPE_ITEM.get(), 5), false);
            h.succeedWhen(() -> h.assertBlockPresent(PowerRegistry.ANCHOR.get(), new BlockPos(3, 2, 3)));
        });
    }

    /** Redstone on the pulley freezes it, with or without power. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void redstoneFreezesPulley(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 8, 3);
        buildHangingPlatform(h, pulley, 2, 5);
        RealModTestSupport.powerPulleyFromWest(h, pulley, sourceAxle(Direction.Axis.X));
        h.setBlock(pulley.east(), Blocks.REDSTONE_BLOCK);
        // frozen: nothing moves for 80 ticks (the pulley would start within 10 ticks without the redstone block)
        h.startSequence()
                .thenExecuteFor(80, () -> {
                    h.assertBlockPresent(PowerRegistry.ANCHOR.get(), new BlockPos(3, 5, 3));
                    h.assertBlockPresent(PowerRegistry.PLATFORM.get(), new BlockPos(3, 4, 3));
                })
                .thenSucceed();
    }

    /** Dye colours the four wind mill blades, one per click, in turn; it wraps after four. */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void dyeColoursWindMillBladesInTurn(GameTestHelper h) {
        BlockPos c = new BlockPos(8, 7, 8);
        h.setBlock(c, axle(Direction.Axis.X));
        var m = spawnMill(h, PowerRegistry.WINDMILL_ENTITY.get(), c, Direction.Axis.X);
        Player player = h.makeMockPlayer();
        net.minecraft.world.item.Item[] dyes = {net.minecraft.world.item.Items.RED_DYE, net.minecraft.world.item.Items.BLUE_DYE,
                net.minecraft.world.item.Items.LIME_DYE, net.minecraft.world.item.Items.YELLOW_DYE, net.minecraft.world.item.Items.PINK_DYE};
        for (net.minecraft.world.item.Item d : dyes) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(d, 3));
            m.interact(player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).getCount() == 2, "one dye is used per click");
        }
        h.assertTrue(m.getBladeColor(0) == net.minecraft.world.item.DyeColor.PINK.getId(), "blade 0 was dyed again after the wrap, is " + m.getBladeColor(0));
        h.assertTrue(m.getBladeColor(1) == net.minecraft.world.item.DyeColor.BLUE.getId(), "blade 1 is blue");
        h.assertTrue(m.getBladeColor(2) == net.minecraft.world.item.DyeColor.LIME.getId(), "blade 2 is lime");
        h.assertTrue(m.getBladeColor(3) == net.minecraft.world.item.DyeColor.YELLOW.getId(), "blade 3 is yellow");
        h.succeed();
    }

    /** A platform that rises into a block crushes what stands on it (damage 1.0 per hit). */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void risingPlatformCrushesAnimalAgainstCeiling(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 8, 3);
        buildHangingPlatform(h, pulley, 2, 5);
        h.setBlock(new BlockPos(4, 6, 3), Blocks.STONE);
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 5, 3));
        RealModTestSupport.powerPulleyFromWest(h, pulley, sourceAxle(Direction.Axis.X));
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < pig.getMaxHealth() || !pig.isAlive(), "the pig was crushed, health " + pig.getHealth());
        });
    }

    /** The pulley keeps rope in 4 slots that accept rope only. */
    @GameTest(template = ARENA, timeoutTicks = 50)
    public static void pulleyHoldsRopeInFourSlotsOnly(GameTestHelper h) {
        BlockPos pulley = new BlockPos(3, 3, 3);
        h.setBlock(pulley, PowerRegistry.PULLEY.get());
        var be = io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost.unwrap(h.getBlockEntity(pulley), io.github.neworangecatfish.btcf.power.PulleyBlockEntity.class);
        h.assertTrue(be.getItems().getSlots() == 4, "4 slots");
        h.assertTrue(be.addRope(300) == 256, "takes at most 256 rope, took more or less");
        h.assertTrue(be.getRope() == 256, "holds 256");
        h.assertTrue(!be.getItems().isItemValid(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK)), "sticks are refused");
        h.assertTrue(be.takeRope(10) && be.getRope() == 246, "takes 10 out");
        h.assertTrue(!be.takeRope(1000), "cannot take more than it holds");
        h.succeed();
    }

    /**
     * The real sky and storm queries, above ground. The arena is underground, so the mill tests force the weather;
     * this test asks {@link io.github.neworangecatfish.btcf.power.PowerWalk} directly at the surface of the same
     * column and under a temporary roof, with the weather passed in so the world's weather is never changed.
     */
    @GameTest(template = ARENA, timeoutTicks = 50)
    public static void realSkyAndStormChecksAboveGround(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos inArena = h.absolutePos(new BlockPos(3, 3, 3));
        h.setBlock(new BlockPos(3, 8, 3), Blocks.STONE); // the test's own ceiling: the top of this column is its upper face
        int surfaceY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, inArena.getX(), inArena.getZ());
        BlockPos surface = new BlockPos(inArena.getX(), surfaceY, inArena.getZ());
        h.assertTrue(surfaceY > inArena.getY() + 4, "the spot is below the ceiling: surface " + surfaceY + ", arena " + inArena.getY());
        h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.openSky(level, inArena), "no open sky under the ceiling");
        h.assertTrue(io.github.neworangecatfish.btcf.power.PowerWalk.openSky(level, surface), "open sky at the surface " + surface);
        boolean rainBiome = level.getBiome(surface).value().getPrecipitationAt(surface) == net.minecraft.world.level.biome.Biome.Precipitation.RAIN;
        h.assertTrue(io.github.neworangecatfish.btcf.power.PowerWalk.stormRainOn(level, surface, true, true) == rainBiome,
                "a thunderstorm counts at the surface exactly when the biome has rain (biome rain: " + rainBiome + ")");
        h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.stormRainOn(level, surface, true, false), "rain without thunder is no storm");
        h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.stormRainOn(level, surface, false, true), "thunder without rain is no storm");
        h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.stormRainOn(level, inArena, true, true), "no storm underground");
        BlockPos roof = surface.above(3);
        BlockState before = level.getBlockState(roof);
        level.setBlock(roof, Blocks.STONE.defaultBlockState(), 2);
        try {
            h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.openSky(level, surface), "a roof closes the sky");
            h.assertTrue(!io.github.neworangecatfish.btcf.power.PowerWalk.stormRainOn(level, surface, true, true), "no storm under a roof");
        } finally {
            level.setBlock(roof, before, 2);
        }
        h.assertTrue(io.github.neworangecatfish.btcf.power.PowerWalk.openSky(level, surface), "open again after the roof is gone");
        h.succeed();
    }
}
