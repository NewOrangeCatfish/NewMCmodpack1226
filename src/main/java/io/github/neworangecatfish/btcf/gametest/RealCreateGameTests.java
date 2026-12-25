package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.RealModTestSupport.motor;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.machine.entity.BlockEntityHost;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The btcf machines on real Create shafts (runs with REAL_MODS=create; without Create every test passes at once and the
 * plain BTW tests cover the machines). Create is reached only through the registry and NBT: nothing here names its classes.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RealCreateGameTests {
    private static final String ROOM = "machine_room";
    private static final String BATCH = "realcreate";

    private static boolean skip(GameTestHelper h) {
        if (RealModTestSupport.create()) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static BlockState block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id)).defaultBlockState();
    }

    private static float speed(GameTestHelper h, BlockPos pos) {
        BlockEntity be = h.getBlockEntity(pos);
        return be == null ? 0F : Math.abs(be.saveWithoutMetadata().getFloat("Speed"));
    }

    /** A creative motor turns the hopper: it ejects into the chest below, and stops when the motor is gone. */
    @GameTest(template = ROOM, timeoutTicks = 200, batch = BATCH)
    public static void createShaftDrivesTheHopper(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos hopper = new BlockPos(4, 3, 4);
        BlockPos chest = new BlockPos(4, 2, 4);
        h.setBlock(chest, Blocks.CHEST);
        h.setBlock(hopper, MachineRegistry.HOPPER.get());
        var be = BlockEntityHost.unwrap(h.getBlockEntity(hopper), MechanicalHopperBlockEntity.class);
        h.assertTrue(be != null, "the Create hopper has no BTW hopper inside");
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        h.startSequence()
                .thenIdle(30)
                .thenExecute(() -> {
                    h.assertTrue(be.getItem(0).getCount() == 16, "a hopper without a shaft ejects nothing");
                    h.setBlock(hopper.west(), motor(Direction.EAST));
                })
                .thenWaitUntil(() -> {
                    h.assertTrue(PoweredEntityBlock.isOn(h.getBlockState(hopper)), "the hopper turns, speed " + speed(h, hopper));
                    ChestBlockEntity c = (ChestBlockEntity) h.getBlockEntity(chest);
                    int n = 0;
                    for (int i = 0; i < c.getContainerSize(); i++) {
                        n += c.getItem(i).getCount();
                    }
                    h.assertTrue(n == 16, "chest has " + n);
                })
                .thenExecute(() -> h.setBlock(hopper.west(), Blocks.AIR))
                .thenWaitUntil(() -> h.assertTrue(!PoweredEntityBlock.isOn(h.getBlockState(hopper)), "stops without the shaft"))
                .thenSucceed();
    }

    /** The turntable takes a shaft from below and turns a clay block on top. */
    @GameTest(template = ROOM, timeoutTicks = 200, batch = BATCH)
    public static void createShaftDrivesTheTurntable(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos table = new BlockPos(4, 2, 4);
        h.setBlock(table.below(), motor(Direction.UP));
        h.setBlock(table, MachineRegistry.TURNTABLE.get());
        h.succeedWhen(() -> h.assertTrue(PoweredEntityBlock.isOn(h.getBlockState(table)), "the turntable turns, speed " + speed(h, table)));
    }

    /** A btcf machine that is not a Create block (the mill stone) runs on a Create shaft that points at it. */
    @GameTest(template = ROOM, timeoutTicks = 200, batch = BATCH)
    public static void createShaftDrivesAPlainBtwMachine(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos mill = new BlockPos(4, 2, 4);
        h.setBlock(mill, MachineRegistry.MILLSTONE.get());
        h.startSequence()
                .thenIdle(5)
                .thenExecute(() -> h.setBlock(mill.below(), motor(Direction.UP)))
                .thenWaitUntil(() -> h.assertTrue(PoweredEntityBlock.isOn(h.getBlockState(mill)), "the mill stone runs"))
                .thenExecute(() -> h.setBlock(mill.below(), Blocks.STONE))
                .thenWaitUntil(() -> h.assertTrue(!PoweredEntityBlock.isOn(h.getBlockState(mill)), "and stops again"))
                .thenSucceed();
    }

    /** A number of Create's saved stress network data ("Stress" or "Capacity"), -1 when the block has none. */
    private static float network(GameTestHelper h, BlockPos pos, String key) {
        BlockEntity be = h.getBlockEntity(pos);
        if (be == null || !be.saveWithoutMetadata().contains("Network")) {
            return -1F;
        }
        return be.saveWithoutMetadata().getCompound("Network").getFloat(key);
    }

    /** The plain BTW machines count toward the Create limit: a stone crank carries the mill stone, not a bellows on top. */
    @GameTest(template = ROOM, timeoutTicks = 200, batch = "realcreate_stress")
    public static void btwMachinesUseCreateStress(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos gearbox = new BlockPos(4, 2, 4);
        BlockPos crank = gearbox.south();
        BlockPos mill = gearbox.above();
        BlockPos bellows = gearbox.north();
        h.setBlock(gearbox, block("create:gearbox").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        h.setBlock(crank, block("btcf:stone_hand_crank").setValue(BlockStateProperties.FACING, Direction.SOUTH));
        h.setBlock(mill, MachineRegistry.MILLSTONE.get());
        var player = h.makeMockSurvivalPlayer();
        BlockPos abs = h.absolutePos(crank);
        h.onEachTick(() -> {
            if (!h.getBlockState(crank).isAir()) {
                h.getBlockState(crank).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false));
            }
        });
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertTrue(PoweredEntityBlock.isOn(h.getBlockState(mill)), "the mill stone runs, speed " + speed(h, gearbox));
                    h.assertTrue(network(h, gearbox, "Stress") == 64F, "mill stone alone: 4 x 16 RPM, got " + network(h, gearbox, "Stress"));
                })
                .thenExecute(() -> h.setBlock(bellows, block("btcf:bellows").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)))
                .thenWaitUntil(() -> {
                    h.assertTrue(network(h, gearbox, "Stress") == 96F, "plus a bellows: 96, got " + network(h, gearbox, "Stress"));
                    h.assertTrue(!PoweredEntityBlock.isOn(h.getBlockState(mill)), "the overloaded network stops the mill stone");
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    h.assertTrue(!PoweredEntityBlock.isOn(h.getBlockState(mill)), "and it stays stopped");
                    h.setBlock(bellows, Blocks.AIR);
                })
                .thenWaitUntil(() -> {
                    h.assertTrue(network(h, gearbox, "Stress") == 64F, "bellows gone: 64 again, got " + network(h, gearbox, "Stress"));
                    h.assertTrue(PoweredEntityBlock.isOn(h.getBlockState(mill)), "the mill stone runs again");
                })
                .thenExecute(() -> {
                    h.setBlock(mill, Blocks.AIR);
                    h.setBlock(crank, Blocks.AIR);
                })
                .thenSucceed();
    }

    /** A belt segment answers Create's stress question itself; placing one proves the belt mixin applies. */
    @GameTest(template = ROOM, batch = "realcreate_belt")
    public static void createBeltStillLoads(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos belt = new BlockPos(4, 2, 4);
        h.setBlock(belt, block("create:belt"));
        h.assertTrue(h.getBlockEntity(belt) != null, "belt block entity");
        h.setBlock(belt, Blocks.AIR);
        h.succeed();
    }

    /** The hosted hopper's save holds the BTW hopper's contents, so a world keeps them with and without Create. */
    @GameTest(template = ROOM, batch = BATCH)
    public static void createHopperSaveKeepsContents(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, MachineRegistry.HOPPER.get());
        BlockEntity host = h.getBlockEntity(pos);
        var inner = BlockEntityHost.unwrap(host, MechanicalHopperBlockEntity.class);
        inner.setItem(3, new ItemStack(Items.APPLE, 7));
        var tag = host.saveWithFullMetadata();
        BlockEntity reloaded = BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), tag);
        var again = BlockEntityHost.unwrap(reloaded, MechanicalHopperBlockEntity.class);
        h.assertTrue(again != null && again.getItem(3).is(Items.APPLE) && again.getItem(3).getCount() == 7, "with Create: " + tag);
        var plain = new MechanicalHopperBlockEntity(h.absolutePos(pos), MachineRegistry.HOPPER.get().defaultBlockState());
        plain.load(tag);
        h.assertTrue(plain.getItem(3).getCount() == 7, "without Create the plain hopper reads the same save: " + tag);
        h.succeed();
    }

    /** Turning the stone hand crank makes its shaft spin at 16 RPM. */
    @GameTest(template = ROOM, timeoutTicks = 100, batch = BATCH)
    public static void createHandCrankTurns(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos crank = new BlockPos(4, 1, 4);
        h.setBlock(crank, block("btcf:stone_hand_crank").setValue(BlockStateProperties.FACING, Direction.UP));
        var player = h.makeMockSurvivalPlayer();
        BlockPos abs = h.absolutePos(crank);
        h.succeedWhen(() -> {
            h.getBlockState(crank).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            float rpm = speed(h, crank);
            h.assertTrue(rpm == 16F, "crank speed " + rpm);
        });
    }

    /** The dynamo turns motor stress into Forge Energy, and feeds a Mekanism machine when Mekanism is there. */
    @GameTest(template = ROOM, timeoutTicks = 200, batch = BATCH)
    public static void createDynamoMakesEnergy(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        MachineTestSupport.floor(h);
        BlockPos dynamo = new BlockPos(4, 2, 4);
        BlockPos sink = dynamo.south();
        boolean mekanism = ModList.get().isLoaded("mekanism");
        if (mekanism) {
            h.setBlock(sink, block("mekanism:enrichment_chamber"));
        }
        h.setBlock(dynamo, block("btcf:kinetic_dynamo").setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        h.setBlock(dynamo.west(), motor(Direction.EAST));
        h.succeedWhen(() -> {
            BlockEntity target = h.getBlockEntity(mekanism ? sink : dynamo);
            int stored = target.getCapability(ForgeCapabilities.ENERGY, mekanism ? Direction.NORTH : Direction.UP)
                    .map(e -> e.getEnergyStored()).orElse(-1);
            h.assertTrue(stored > 0, "energy in " + (mekanism ? "the enrichment chamber" : "the dynamo") + ": " + stored
                    + ", dynamo speed " + speed(h, dynamo));
        });
    }
}
