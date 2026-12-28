package io.github.neworangecatfish.btcf.gametest;

import java.util.ArrayList;
import java.util.List;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Mekanism's multiblocks form, break, come back and keep their contents. OAT's {@code mekanism.sleepwalls} takes their wall,
 * glass and filler blocks off the ticking list while nothing changes; a run with OAT ({@code WITH_OAT=1 REAL_MODS=mekanism})
 * shows that they still notice every change, and that they did sleep. Without Mekanism the tests pass at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MekanismMultiblockGameTests {
    private static final String ROOM = "machine_room";
    private static final Logger LOG = LogManager.getLogger("btcf");

    @GameTest(template = ROOM, timeoutTicks = 600, batch = "mekanism_tank")
    public static void dynamicTankNoticesEveryChange(GameTestHelper h) {
        if (!ModList.get().isLoaded("mekanism")) {
            h.succeed();
            return;
        }
        // 5x5x5, a window of structural glass in the front, a valve in the side.
        List<BlockPos> walls = new ArrayList<>();
        List<BlockPos> glass = new ArrayList<>();
        BlockPos valve = new BlockPos(5, 3, 3);
        for (BlockPos p : BlockPos.betweenClosed(1, 1, 1, 5, 5, 5)) {
            if (p.getX() > 1 && p.getX() < 5 && p.getY() > 1 && p.getY() < 5 && p.getZ() > 1 && p.getZ() < 5) {
                continue;
            }
            boolean window = p.getZ() == 1 && p.getX() > 1 && p.getX() < 5 && p.getY() > 1 && p.getY() < 5;
            if (window) {
                glass.add(p.immutable());
                h.setBlock(p, block("structural_glass"));
            } else if (!p.equals(valve)) {
                walls.add(p.immutable());
                h.setBlock(p, block("dynamic_tank"));
            }
        }
        h.setBlock(valve, block("dynamic_valve"));
        BlockPos wall = new BlockPos(3, 5, 3);
        BlockPos pane = glass.get(4);
        h.startSequence()
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "built");
                    h.assertTrue(fill(h, valve, 8000) == 8000, "the valve did not take the water");
                    expectAsleep(h, walls.size() + glass.size() - 1, "a formed tank");
                    h.setBlock(wall, Blocks.AIR);
                })
                .thenIdle(20).thenExecute(() -> {
                    expectFormed(h, without(walls, wall), false, "a wall block gone");
                    trace("tank broken", water(h, valve));
                    h.assertTrue(asleep(h) == 0, "blocks of a broken tank are still asleep: " + asleep(h));
                    h.setBlock(wall, block("dynamic_tank"));
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "repaired");
                    trace("tank repaired", water(h, valve));
                    expectAsleep(h, walls.size() + glass.size() - 1, "a repaired tank");
                    h.setBlock(pane, Blocks.AIR);
                })
                .thenIdle(20).thenExecute(() -> {
                    expectFormed(h, walls, false, "a pane of glass gone");
                    h.setBlock(pane, block("structural_glass"));
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "glass put back");
                    trace("glass put back", water(h, valve));
                    expectAsleep(h, walls.size() + glass.size() - 1, "with the glass back");
                    // Something inside also breaks the shape, and only the wall beside it is told.
                    h.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
                })
                .thenIdle(20).thenExecute(() -> {
                    expectFormed(h, walls, false, "a stone inside");
                    trace("stone inside", water(h, valve));
                    h.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
                })
                .thenIdle(100).thenExecute(() -> trace("stone taken out, walls that know a shape",
                        walls.stream().filter(at -> entity(h, at).getUpdateTag().getBoolean("hasStructure")).count()))
                .thenSucceed();
    }

    @GameTest(template = ROOM, timeoutTicks = 500, batch = "mekanism_matrix")
    public static void inductionMatrixNoticesEveryChange(GameTestHelper h) {
        if (!ModList.get().isLoaded("mekanism")) {
            h.succeed();
            return;
        }
        // 4x4x4 with two cells and two providers inside, a port in the front.
        List<BlockPos> walls = new ArrayList<>();
        BlockPos port = new BlockPos(2, 2, 1);
        BlockPos cell = new BlockPos(2, 2, 2);
        for (BlockPos p : BlockPos.betweenClosed(1, 1, 1, 4, 4, 4)) {
            boolean inside = p.getX() > 1 && p.getX() < 4 && p.getY() > 1 && p.getY() < 4 && p.getZ() > 1 && p.getZ() < 4;
            if (!inside && !p.equals(port)) {
                walls.add(p.immutable());
                h.setBlock(p, block("induction_casing"));
            }
        }
        h.setBlock(port, block("induction_port"));
        h.setBlock(cell, block("basic_induction_cell"));
        h.setBlock(new BlockPos(3, 2, 2), block("basic_induction_cell"));
        h.setBlock(new BlockPos(2, 3, 2), block("basic_induction_provider"));
        h.setBlock(new BlockPos(3, 3, 3), block("basic_induction_provider"));
        // Two comparators read the matrix: one off a wall block, one off the port.
        BlockPos offWall = new BlockPos(0, 2, 3);
        BlockPos offPort = new BlockPos(2, 2, 0);
        for (BlockPos at : new BlockPos[] {offWall, offPort}) {
            h.setBlock(at.below(), Blocks.STONE);
        }
        h.setBlock(offWall, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.EAST));
        h.setBlock(offPort, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.SOUTH));
        int[] charged = new int[1];
        h.startSequence()
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "built");
                    trace("comparator off a wall, empty", signal(h, offWall));
                    trace("comparator off the port, empty", signal(h, offPort));
                    energy(h, port).receiveEnergy(1_000_000, false);
                })
                .thenIdle(40).thenExecute(() -> {
                    charged[0] = energy(h, port).getEnergyStored();
                    trace("matrix charged", charged[0]);
                    trace("comparator off a wall, charged", signal(h, offWall));
                    trace("comparator off the port, charged", signal(h, offPort));
                    h.assertTrue(charged[0] > 0, "the matrix took no power");
                    expectAsleep(h, walls.size() + 4 - 1, "a formed matrix");
                    h.setBlock(cell, Blocks.AIR);
                })
                .thenIdle(40).thenExecute(() -> {
                    // Still a matrix, one cell smaller.
                    expectFormed(h, walls, true, "one cell taken out");
                    h.setBlock(cell, block("basic_induction_cell"));
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "the cell put back");
                    expectAsleep(h, walls.size() + 4 - 1, "with the cell back");
                    h.setBlock(new BlockPos(1, 4, 4), Blocks.AIR);
                })
                .thenIdle(20).thenExecute(() -> {
                    expectFormed(h, without(walls, new BlockPos(1, 4, 4)), false, "a corner gone");
                    trace("comparator off a wall, broken", signal(h, offWall));
                    trace("comparator off the port, broken", signal(h, offPort));
                    h.setBlock(new BlockPos(1, 4, 4), block("induction_casing"));
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, walls, true, "the corner put back");
                    trace("corner put back", energy(h, port).getEnergyStored());
                    energy(h, port).receiveEnergy(1_000_000, false);
                })
                .thenIdle(40).thenExecute(() -> {
                    trace("comparator off a wall, charged again", signal(h, offWall));
                    trace("comparator off the port, charged again", signal(h, offPort));
                })
                .thenSucceed();
    }

    /** Numbers to compare between a run with OAT and one without: they must be the same. */
    private static void trace(String what, long value) {
        LOG.info("MEKTRACE {}: {}", what, value);
    }

    private static int signal(GameTestHelper h, BlockPos comparator) {
        return ((ComparatorBlockEntity) entity(h, comparator)).getOutputSignal();
    }

    private static Block block(String path) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("mekanism", path));
    }

    private static List<BlockPos> without(List<BlockPos> all, BlockPos one) {
        List<BlockPos> out = new ArrayList<>(all);
        out.remove(one);
        return out;
    }

    private static BlockEntity entity(GameTestHelper h, BlockPos at) {
        BlockEntity be = h.getBlockEntity(at);
        if (be == null) {
            h.fail("no block entity at " + at);
        }
        return be;
    }

    /** What every wall block would tell a player about the shape. */
    private static void expectFormed(GameTestHelper h, List<BlockPos> walls, boolean formed, String when) {
        for (BlockPos at : walls) {
            h.assertTrue(entity(h, at).getUpdateTag().getBoolean("hasStructure") == formed,
                    when + ": the block at " + at + (formed ? " does not know the shape formed" : " still thinks it is formed"));
        }
    }

    private static int fill(GameTestHelper h, BlockPos at, int amount) {
        return entity(h, at).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
                .map(tank -> tank.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE)).orElse(0);
    }

    private static int water(GameTestHelper h, BlockPos at) {
        return entity(h, at).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
                .map(tank -> tank.getTanks() == 0 ? 0 : tank.getFluidInTank(0).getAmount()).orElse(0);
    }

    private static net.minecraftforge.energy.IEnergyStorage energy(GameTestHelper h, BlockPos at) {
        return entity(h, at).getCapability(ForgeCapabilities.ENERGY, Direction.NORTH)
                .orElseThrow(() -> new IllegalStateException("the port offers no energy"));
    }

    /**
     * How many of the blocks in this test's room OAT has asleep, 0 without OAT. Counted block by block: OAT's own total
     * also moves when an earlier test's chunks unload, which happens between two looks.
     */
    static int asleep(GameTestHelper h) {
        return asleep(h.getLevel(), h.absolutePos(new BlockPos(0, 0, 0)), h.absolutePos(new BlockPos(8, 8, 8)));
    }

    /** The same for any box of the world, corners included. */
    static int asleep(Level level, BlockPos from, BlockPos to) {
        if (!ModList.get().isLoaded("oat")) {
            return 0;
        }
        int count = 0;
        for (BlockPos at : BlockPos.betweenClosed(from, to)) {
            BlockEntity be = level.getBlockEntity(at);
            if (be != null && be.getClass().getName().startsWith("mekanism.")) {
                try {
                    count += be.getClass().getMethod("oat$bed").invoke(be) == null ? 0 : 1;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("cannot ask OAT whether a block sleeps", e);
                }
            }
        }
        return count;
    }

    /** At least this many blocks of the test asleep; nothing to check without OAT. */
    private static void expectAsleep(GameTestHelper h, int atLeast, String what) {
        if (ModList.get().isLoaded("oat")) {
            h.assertTrue(asleep(h) >= atLeast, what + ": only " + asleep(h) + " blocks asleep, expected " + atLeast);
        }
    }
}
