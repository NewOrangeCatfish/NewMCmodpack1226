package io.github.neworangecatfish.btcf.gametest;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The other Mekanism multiblocks (boiler, turbine, reactors, SPS, evaporation plant) form, do their work, break and come
 * back, also across a chunk unload. Companion of {@link MekanismMultiblockGameTests}: compare the MEKTRACE lines of a run
 * with OAT ({@code WITH_OAT=1 REAL_MODS=mekanism}) with one without. Mekanism is not on the compile path, so its insides
 * are reached by name. Without Mekanism the tests pass at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MekanismBigMultiblockGameTests {
    private static final String ROOM = "machine_room";
    private static final Logger LOG = LogManager.getLogger("btcf");

    /** A shape to build: where every block goes, and which of them are its outer shell. */
    private static final class Shape {
        final List<BlockPos> shell = new ArrayList<>();
        final List<Runnable> blocks = new ArrayList<>();
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_boiler")
    public static void boilerStillBoils(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos valve = new BlockPos(1, 2, 3);
        BlockPos steamValve = new BlockPos(5, 5, 3);
        BlockPos wall = new BlockPos(3, 6, 3);
        Shape shape = box(h, 1, 1, 1, 5, 6, 5, (p, faces) -> p.equals(valve) || p.equals(steamValve) ? "boiler_valve" : "boiler_casing");
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 4, z), block("pressure_disperser"));
            }
        }
        h.setBlock(new BlockPos(3, 2, 3), block("superheating_element"));
        h.setBlock(new BlockPos(2, 2, 3), block("superheating_element"));
        cycle(h, "boiler", shape, valve, wall, data -> {
            fillFluid(data, "waterTank", 20_000);
            heat(data, 200_000_000);
        }, data -> {
            trace("boiler water", amount(data, "waterTank"));
            trace("boiler steam", amount(data, "steamTank"));
            trace("boiler temperature", temperature(data));
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_turbine")
    public static void turbineStillSpins(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos valve = new BlockPos(1, 2, 3);
        BlockPos wall = new BlockPos(3, 5, 2);
        Shape shape = box(h, 1, 1, 1, 5, 5, 5, (p, faces) -> p.equals(valve) ? "turbine_valve"
                : p.getY() == 4 && p.getX() == 5 && p.getZ() == 3 ? "turbine_vent" : "turbine_casing");
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 3, z), block(x == 3 && z == 3 ? "rotational_complex" : "pressure_disperser"));
            }
        }
        BlockPos rotor = new BlockPos(3, 2, 3);
        h.setBlock(rotor, block("turbine_rotor"));
        h.setBlock(new BlockPos(3, 4, 3), block("electromagnetic_coil"));
        h.setBlock(new BlockPos(2, 4, 2), block("saturating_condenser"));
        call(entity(h, rotor), "addBlade", true);
        call(entity(h, rotor), "addBlade", true);
        cycle(h, "turbine", shape, valve, wall, data -> fillGas(data, "gasTank", "STEAM", 100_000), data -> {
            trace("turbine steam left", amount(data, "gasTank"));
            trace("turbine energy", number(data, "energyContainer", "getEnergy"));
            trace("turbine vent water", amount(data, "ventTank"));
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_fission")
    public static void fissionReactorStillBurns(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos port = new BlockPos(1, 2, 3);
        BlockPos out = new BlockPos(5, 4, 3);
        BlockPos wall = new BlockPos(3, 5, 2);
        Shape shape = box(h, 1, 1, 1, 5, 5, 5, (p, faces) -> p.equals(port) || p.equals(out) ? "fission_reactor_port"
                : faces == 1 && p.getZ() == 1 ? "reactor_glass" : "fission_reactor_casing");
        h.setBlock(new BlockPos(3, 2, 3), block("fission_fuel_assembly"));
        h.setBlock(new BlockPos(3, 3, 3), block("fission_fuel_assembly"));
        h.setBlock(new BlockPos(3, 4, 3), block("control_rod_assembly"));
        cycle(h, "fission", shape, port, wall, data -> {
            fillFluid(data, "fluidCoolantTank", 50_000);
            fillGas(data, "fuelTank", "FISSILE_FUEL", 1000);
            call(data, "setRateLimit", 1.0);
            call(data, "setActive", true);
        }, data -> {
            trace("fission fuel", amount(data, "fuelTank"));
            trace("fission waste", amount(data, "wasteTank"));
            trace("fission water", amount(data, "fluidCoolantTank"));
            trace("fission steam", amount(data, "heatedCoolantTank"));
            trace("fission temperature", temperature(data));
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_fusion")
    public static void fusionReactorStillHeats(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        // 5x5x5 with the corners and the edges beside them left out, a controller on top.
        BlockPos controller = new BlockPos(3, 5, 3);
        BlockPos port = new BlockPos(1, 3, 3);
        BlockPos wall = new BlockPos(3, 1, 2);
        Shape shape = new Shape();
        for (BlockPos at : BlockPos.betweenClosed(1, 1, 1, 5, 5, 5)) {
            int need = fusionNeeds(at.getX() - 1, at.getY() - 1, at.getZ() - 1);
            if (need == 0) {
                continue;
            }
            BlockPos p = at.immutable();
            String name = p.equals(controller) ? "fusion_reactor_controller" : p.equals(port) ? "fusion_reactor_port"
                    : need == 2 ? "reactor_glass" : "fusion_reactor_frame";
            h.setBlock(p, block(name));
            if (name.equals("fusion_reactor_frame") || name.equals("reactor_glass")) {
                shape.shell.add(p);
            }
        }
        cycle(h, "fusion", shape, port, wall, data -> {
            fillFluid(data, "waterTank", 50_000);
            call(data, "setPlasmaTemp", 5.0e8);
            heat(data, 5.0e10);
        }, data -> {
            trace("fusion water", amount(data, "waterTank"));
            trace("fusion steam", amount(data, "steamTank"));
            trace("fusion temperature", temperature(data));
        });
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_sps")
    public static void spsStillProcesses(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        // 7x7x7 sphere-like shape; an input port, and a power port with a supercharged coil behind it.
        BlockPos input = new BlockPos(4, 4, 7);
        BlockPos power = new BlockPos(1, 4, 4);
        BlockPos wall = new BlockPos(4, 7, 4);
        Shape shape = new Shape();
        for (BlockPos at : BlockPos.betweenClosed(1, 1, 1, 7, 7, 7)) {
            if (spsNeeds(at.getX() - 1, at.getY() - 1, at.getZ() - 1) == 0) {
                continue;
            }
            BlockPos p = at.immutable();
            String name = p.equals(input) || p.equals(power) ? "sps_port" : "sps_casing";
            h.setBlock(p, block(name));
            if (name.equals("sps_casing")) {
                shape.shell.add(p);
            }
        }
        h.setBlock(power.east(), block("supercharged_coil"));
        cycle(h, "sps", shape, input, wall, data -> fillGas(data, "inputTank", "POLONIUM", 1000), data -> {
            trace("sps polonium left", amount(data, "inputTank"));
            trace("sps antimatter", amount(data, "outputTank"));
        }, () -> entity(h, power).getCapability(ForgeCapabilities.ENERGY, Direction.WEST)
                .ifPresent(e -> e.receiveEnergy(400_000, false)));
    }

    @GameTest(template = ROOM, timeoutTicks = 800, batch = "mekanism_evaporation")
    public static void evaporationPlantStillEvaporates(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos controller = new BlockPos(2, 2, 1);
        BlockPos valve = new BlockPos(1, 2, 2);
        BlockPos wall = new BlockPos(4, 3, 2);
        Shape shape = new Shape();
        for (BlockPos at : BlockPos.betweenClosed(1, 1, 1, 4, 5, 4)) {
            BlockPos p = at.immutable();
            boolean x = p.getX() == 1 || p.getX() == 4;
            boolean z = p.getZ() == 1 || p.getZ() == 4;
            boolean top = p.getY() == 5;
            if (top ? x == z : !(x || z || p.getY() == 1)) {
                continue;
            }
            String name = p.equals(controller) ? "thermal_evaporation_controller"
                    : p.equals(valve) ? "thermal_evaporation_valve" : "thermal_evaporation_block";
            h.setBlock(p, block(name));
            if (name.equals("thermal_evaporation_block")) {
                shape.shell.add(p);
            }
        }
        cycle(h, "evaporation", shape, controller, wall, data -> {
            fillFluid(data, "inputTank", 8000);
            heat(data, 100_000_000);
        }, data -> {
            trace("evaporation water", amount(data, "inputTank"));
            trace("evaporation brine", amount(data, "outputTank"));
            trace("evaporation temperature", temperature(data));
        });
    }

    /** A dynamic tank far away: its chunk unloads while its walls sleep, comes back, and it still notices a change. */
    @GameTest(template = ROOM, timeoutTicks = 1200, batch = "mekanism_unload")
    public static void tankSurvivesChunkUnload(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        ServerLevel level = h.getLevel();
        int cx = 600;
        int cz = 600;
        BlockPos base = new BlockPos(cx * 16 + 5, 100, cz * 16 + 5);
        List<BlockPos> walls = new ArrayList<>();
        BlockPos valve = base.offset(4, 2, 2);
        BlockPos wall = base.offset(2, 4, 2);
        level.setChunkForced(cx, cz, true);
        h.startSequence()
                .thenIdle(5).thenExecute(() -> {
                    for (BlockPos at : BlockPos.betweenClosed(base, base.offset(4, 4, 4))) {
                        BlockPos p = at.immutable();
                        BlockPos r = p.subtract(base);
                        boolean inside = r.getX() > 0 && r.getX() < 4 && r.getY() > 0 && r.getY() < 4 && r.getZ() > 0 && r.getZ() < 4;
                        if (inside) {
                            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                            continue;
                        }
                        level.setBlockAndUpdate(p, block(p.equals(valve) ? "dynamic_valve" : "dynamic_tank").defaultBlockState());
                        if (!p.equals(valve)) {
                            walls.add(p);
                        }
                    }
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, level, walls, true, "built");
                    call(call(dataOfAny(level, walls), "getFluidTank"), "setStack", new FluidStack(Fluids.WATER, 8000));
                })
                .thenIdle(60).thenExecute(() -> level.setChunkForced(cx, cz, false))
                .thenWaitUntil(() -> h.assertTrue(level.getChunkSource().getChunkNow(cx, cz) == null, "the chunk has not unloaded"))
                .thenIdle(20).thenExecute(() -> level.setChunkForced(cx, cz, true))
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, level, walls, true, "loaded again");
                    trace("water after reload", ((net.minecraftforge.fluids.IFluidTank) call(dataOfAny(level, walls), "getFluidTank")).getFluidAmount());
                    level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
                })
                .thenIdle(20).thenExecute(() -> {
                    List<BlockPos> rest = new ArrayList<>(walls);
                    rest.remove(wall);
                    expectFormed(h, level, rest, false, "broken after reload");
                    level.setBlockAndUpdate(wall, block("dynamic_tank").defaultBlockState());
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, level, walls, true, "repaired after reload");
                    trace("water after repair", ((net.minecraftforge.fluids.IFluidTank) call(dataOfAny(level, walls), "getFluidTank")).getFluidAmount());
                    level.setChunkForced(cx, cz, false);
                })
                .thenSucceed();
    }

    /** Forms, gets fed, works, breaks, is repaired and works on; {@code report} writes the numbers to compare. */
    private static void cycle(GameTestHelper h, String name, Shape shape, BlockPos dataAt, BlockPos wall, Consumer<Object> feed,
            Consumer<Object> report, Runnable... everyTick) {
        Block broken = h.getBlockState(wall).getBlock();
        GameTestSequence steps = h.startSequence()
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, shape.shell, true, name + " built");
                    LOG.info("MEKASLEEP {} formed: {} of {} shell blocks", name, MekanismMultiblockGameTests.asleep(h), shape.shell.size());
                    feed.accept(data(entity(h, dataAt)));
                });
        for (int i = 0; i < 100; i++) {
            steps = steps.thenIdle(1).thenExecute(() -> {
                for (Runnable r : everyTick) {
                    r.run();
                }
            });
        }
        steps.thenExecute(() -> {
                    report.accept(data(entity(h, dataAt)));
                    if (ModList.get().isLoaded("oat")) {
                        h.assertTrue(MekanismMultiblockGameTests.asleep(h) > 0, name + ": nothing sleeps");
                    }
                    h.setBlock(wall, Blocks.AIR);
                })
                .thenIdle(20).thenExecute(() -> {
                    List<BlockPos> rest = new ArrayList<>(shape.shell);
                    rest.remove(wall);
                    expectFormed(h, rest, false, name + " with a block gone");
                    h.setBlock(wall, broken);
                })
                .thenIdle(100).thenExecute(() -> {
                    expectFormed(h, shape.shell, true, name + " repaired");
                    LOG.info("MEKASLEEP {} repaired: {}", name, MekanismMultiblockGameTests.asleep(h));
                    trace(name + " after repair", 1);
                    report.accept(data(entity(h, dataAt)));
                })
                .thenSucceed();
    }

    private interface Pick {
        String name(BlockPos at, int faces);
    }

    /** A hollow box. The valve and port blocks are not counted as shell: they never say "hasStructure" differently. */
    private static Shape box(GameTestHelper h, int x0, int y0, int z0, int x1, int y1, int z1, Pick pick) {
        Shape shape = new Shape();
        for (BlockPos at : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
            int faces = (at.getX() == x0 || at.getX() == x1 ? 1 : 0) + (at.getY() == y0 || at.getY() == y1 ? 1 : 0)
                    + (at.getZ() == z0 || at.getZ() == z1 ? 1 : 0);
            if (faces == 0) {
                continue;
            }
            BlockPos p = at.immutable();
            String name = pick.name(p, faces);
            h.setBlock(p, block(name));
            if (name.endsWith("casing")) {
                shape.shell.add(p);
            }
        }
        return shape;
    }

    private static int fusionNeeds(int x, int y, int z) {
        int[][] grid = {{0, 0, 1, 0, 0}, {0, 1, 2, 1, 0}, {1, 2, 2, 2, 1}, {0, 1, 2, 1, 0}, {0, 0, 1, 0, 0}};
        return needs(grid, 4, x, y, z);
    }

    private static int spsNeeds(int x, int y, int z) {
        int[][] grid = {{0, 0, 1, 1, 1, 0, 0}, {0, 1, 2, 2, 2, 1, 0}, {1, 2, 2, 2, 2, 2, 1}, {1, 2, 2, 2, 2, 2, 1},
                {1, 2, 2, 2, 2, 2, 1}, {0, 1, 2, 2, 2, 1, 0}, {0, 0, 1, 1, 1, 0, 0}};
        return needs(grid, 6, x, y, z);
    }

    /** What Mekanism wants at a spot of a rounded shape: 0 nothing, 1 frame, 2 any wall block. */
    private static int needs(int[][] grid, int last, int x, int y, int z) {
        int need = 0;
        if (x == 0 || x == last) {
            need = Math.max(need, grid[y][z]);
        }
        if (y == 0 || y == last) {
            need = Math.max(need, grid[x][z]);
        }
        if (z == 0 || z == last) {
            need = Math.max(need, grid[x][y]);
        }
        return need;
    }

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("mekanism") && ModList.get().isLoaded("mekanismgenerators")) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static void trace(String what, long value) {
        LOG.info("MEKTRACE {}: {}", what, value);
    }

    private static Block block(String path) {
        for (String mod : new String[] {"mekanism", "mekanismgenerators"}) {
            ResourceLocation id = new ResourceLocation(mod, path);
            if (ForgeRegistries.BLOCKS.containsKey(id)) {
                return ForgeRegistries.BLOCKS.getValue(id);
            }
        }
        throw new IllegalStateException("Mekanism has no block " + path);
    }

    private static BlockEntity entity(GameTestHelper h, BlockPos at) {
        BlockEntity be = h.getBlockEntity(at);
        if (be == null) {
            h.fail("no block entity at " + at);
        }
        return be;
    }

    private static void expectFormed(GameTestHelper h, List<BlockPos> walls, boolean formed, String when) {
        expectFormed(h, h.getLevel(), walls.stream().map(h::absolutePos).toList(), formed, when);
    }

    private static void expectFormed(GameTestHelper h, ServerLevel level, List<BlockPos> walls, boolean formed, String when) {
        for (BlockPos at : walls) {
            BlockEntity be = level.getBlockEntity(at);
            h.assertTrue(be != null, when + ": no block entity at " + at);
            // Glass says which kind of shape it is part of, a casing whether it is formed.
            boolean says = be.getUpdateTag().contains("hasStructure") ? be.getUpdateTag().getBoolean("hasStructure")
                    : be.getUpdateTag().contains("activeState");
            h.assertTrue(says == formed, when + ": the " + be.getBlockState().getBlock().getDescriptionId() + " at " + at
                    + (formed ? " does not know the shape formed" : " still thinks it is formed"));
        }
    }

    /** The data of the formed shape that the block at a port or controller belongs to. */
    private static Object data(BlockEntity be) {
        return call(be, "getMultiblock");
    }

    private static Object dataOfAny(ServerLevel level, List<BlockPos> walls) {
        return data(level.getBlockEntity(walls.get(0)));
    }

    private static Object call(Object on, String method, Object... args) {
        try {
            for (Method m : on.getClass().getMethods()) {
                if (m.getName().equals(method) && m.getParameterCount() == args.length && fits(m.getParameterTypes(), args)) {
                    return m.invoke(on, args);
                }
            }
            throw new IllegalStateException("no method " + method + " on " + on.getClass());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(method + " on " + on.getClass(), e);
        }
    }

    private static boolean fits(Class<?>[] types, Object[] args) {
        for (int i = 0; i < types.length; i++) {
            Class<?> t = types[i] == double.class ? Double.class : types[i] == boolean.class ? Boolean.class
                    : types[i] == long.class ? Long.class : types[i];
            if (!t.isInstance(args[i])) {
                return false;
            }
        }
        return true;
    }

    private static Object field(Object on, String name) {
        try {
            return on.getClass().getField(name).get(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("no field " + name + " on " + on.getClass(), e);
        }
    }

    private static void fillFluid(Object data, String tank, int amount) {
        call(field(data, tank), "setStack", new FluidStack(Fluids.WATER, amount));
    }

    private static void fillGas(Object data, String tank, String gas, long amount) {
        try {
            Object chemical = Class.forName("mekanism.common.registries.MekanismGases").getField(gas).get(null);
            call(field(data, tank), "setStack", call(chemical, "getStack", amount));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("no gas " + gas, e);
        }
    }

    private static void heat(Object data, double joules) {
        call(field(data, "heatCapacitor"), "handleHeat", joules);
    }

    private static long temperature(Object data) {
        return Math.round((Double) call(field(data, "heatCapacitor"), "getTemperature"));
    }

    private static long amount(Object data, String tank) {
        Object t = field(data, tank);
        return t instanceof net.minecraftforge.fluids.IFluidTank fluid ? fluid.getFluidAmount() : ((Number) call(t, "getStored")).longValue();
    }

    private static long number(Object data, String holder, String getter) {
        return ((Number) call(field(data, holder), getter)).longValue();
    }
}
