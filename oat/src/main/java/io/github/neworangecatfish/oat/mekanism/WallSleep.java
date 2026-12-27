package io.github.neworangecatfish.oat.mekanism;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import io.github.neworangecatfish.oat.mixin.mekanism.sleepwalls.LevelChunkTickerAccessor;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.lib.multiblock.MultiblockManager;
import mekanism.common.lib.multiblock.Structure;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityMultiblock;
import mekanism.common.tile.prefab.TileEntityStructuralMultiblock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * A formed Mekanism multiblock ticks every one of its blocks, twenty times a second, and for a wall block, a pane of its
 * glass or an induction cell inside it that tick finds nothing to do. Such a block is taken off the level's list of ticking
 * blocks, and put back the moment its shape, its glass or its comparator reading changes. Ports, valves, the block that
 * runs the shape and everything that is not part of a formed multiblock tick as before.
 */
public final class WallSleep {
    private static final String CORE = "mekanism.common.tile.";
    private static final String GEN = "mekanism.generators.common.tile.";

    /** Outside walls of a shape. */
    private static final Set<String> WALLS = Set.of(CORE + "multiblock.TileEntityDynamicTank",
            CORE + "multiblock.TileEntityInductionCasing", CORE + "multiblock.TileEntityBoilerCasing",
            CORE + "multiblock.TileEntityThermalEvaporationBlock", GEN + "turbine.TileEntityTurbineCasing",
            GEN + "fusion.TileEntityFusionReactorBlock");
    /** Walls of which a few make the noise of the running machine; those few stay awake. */
    private static final Set<String> HUMMING_WALLS = Set.of(CORE + "multiblock.TileEntitySPSCasing",
            GEN + "fission.TileEntityFissionReactorCasing");
    private static final Set<String> GLASS = Set.of(CORE + "multiblock.TileEntityStructuralGlass",
            GEN + "TileEntityReactorGlass");
    /** Parts inside a shape whose tick does nothing at all. */
    private static final Set<String> INSIDE = Set.of(CORE + "multiblock.TileEntityInductionCell",
            CORE + "multiblock.TileEntityInductionProvider", CORE + "TileEntityPressureDisperser",
            CORE + "multiblock.TileEntitySuperchargedCoil", GEN + "turbine.TileEntityElectromagneticCoil",
            GEN + "turbine.TileEntityRotationalComplex", GEN + "turbine.TileEntitySaturatingCondenser",
            GEN + "turbine.TileEntityTurbineRotor", GEN + "fission.TileEntityFissionAssembly",
            GEN + "fission.TileEntityControlRodAssembly", GEN + "fission.TileEntityFissionFuelAssembly");

    private static int asleep;

    private WallSleep() {}

    /** Blocks asleep right now, for tests and the curious. Blocks whose chunk unloaded stay counted. */
    public static int asleep() {
        return asleep;
    }

    /** Whether this block's tick would change nothing, now and until one of the wake calls. */
    public static boolean atRest(TileEntityMekanism tile, boolean comparatorDue) {
        if (comparatorDue || tile.supportsUpgrades() || tile.supportsRedstone() || tile.canHandleHeat()) {
            return false;
        }
        String kind = tile.getClass().getName();
        if (INSIDE.contains(kind)) {
            return true;
        }
        if (WALLS.contains(kind)) {
            return wallAtRest((TileEntityMultiblock<?>) tile);
        }
        if (HUMMING_WALLS.contains(kind)) {
            return wallAtRest((TileEntityMultiblock<?>) tile) && !hums((TileEntityMultiblock<?>) tile);
        }
        return GLASS.contains(kind) && glassAtRest((TileEntityStructuralMultiblock) tile);
    }

    private static boolean settled(Structure shape, long now) {
        return shape.isValid() && !((Updating) shape).oat$pending(now);
    }

    private static boolean wallAtRest(TileEntityMultiblock<?> tile) {
        if (tile.isMaster() || !((ToldFormed) tile).oat$toldFormed() || !settled(tile.getStructure(), tile.getLevel().getGameTime())) {
            return false;
        }
        MultiblockData shape = tile.getMultiblock();
        return shape.isFormed() && Objects.equals(shape.inventoryID, tile.getCacheID());
    }

    private static boolean glassAtRest(TileEntityStructuralMultiblock tile) {
        String shows = null;
        for (Map.Entry<MultiblockManager<?>, Structure> entry : tile.getStructureMap().entrySet()) {
            Structure shape = entry.getValue();
            if (!settled(shape, tile.getLevel().getGameTime())) {
                return false;
            }
            if (shows == null && shape.getController() != null && shape.getMultiblockData() != null
                    && shape.getMultiblockData().isFormed()) {
                shows = entry.getKey().getNameLower();
            }
        }
        return shows != null && shows.equals(((ToldFormed) tile).oat$shownAs());
    }

    private static boolean hums(TileEntityMultiblock<?> tile) {
        try {
            MultiblockData shape = tile.getMultiblock();
            Method handlesSound = shape.getClass().getMethod("handlesSound", tile.getClass());
            return (Boolean) handlesSound.invoke(shape, tile);
        } catch (ReflectiveOperationException e) {
            return true; // unknown version: stay awake
        }
    }

    public static void sleep(TileEntityMekanism tile) {
        Level level = tile.getLevel();
        LevelChunk chunk = level.getChunkSource().getChunkNow(tile.getBlockPos().getX() >> 4, tile.getBlockPos().getZ() >> 4);
        if (chunk == null || chunk.getBlockEntities().get(tile.getBlockPos()) != tile) {
            return;
        }
        ((Sleeper) tile).oat$setBed(chunk);
        asleep++;
        ((LevelChunkTickerAccessor) chunk).oat$removeTicker(tile.getBlockPos());
    }

    /** Puts a sleeping block back among the ticking ones. Safe to call on one that is awake. */
    public static void wake(Object block) {
        if (block instanceof Sleeper sleeper && sleeper.oat$bed() != null) {
            LevelChunk chunk = sleeper.oat$bed();
            sleeper.oat$setBed(null);
            asleep--;
            TileEntityMekanism tile = (TileEntityMekanism) block;
            if (!tile.isRemoved()) {
                ((LevelChunkTickerAccessor) chunk).oat$updateTicker(tile);
            }
        }
    }
}
