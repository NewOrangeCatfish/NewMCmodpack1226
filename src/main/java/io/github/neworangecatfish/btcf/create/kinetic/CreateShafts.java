package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Lets a running Create shaft power the BTW machines that are not hosted Create blocks (bellows, vessel, loom, screw pump,
 * arcane vessel and the leftovers). The machine asks {@code MechPower.isPoweredByAxle}; this is the Create answer. Create
 * does not tell a neighbour when its speed changes, so a machine that found a Create shaft next to it is put on a watch list
 * and nudged (a neighbour update, which makes it re-read its power) when the answer changes.
 * These machines add stress to the block that drives them ({@link ShaftLoad}), through our mixin on Create's block entity.
 */
public final class CreateShafts {
    private CreateShafts() {}

    /** How often the watch list is checked (ticks). */
    static final int WATCH_INTERVAL = 10;

    private static final Map<ResourceKey<Level>, Long2BooleanOpenHashMap> WATCHED = new HashMap<>();

    /** Create blocks that carry, or may carry, the stress of a BTW machine. Their network is told when that changes. */
    private static final Map<ResourceKey<Level>, LongOpenHashSet> LOADED = new HashMap<>();

    /** What the mixin answers: the block's own impact plus the machines on it. */
    public static float withMachines(KineticBlockEntity shaft, float own) {
        float extra = ShaftLoad.loadOn(shaft);
        if (extra <= 0) {
            return own;
        }
        track(shaft.getLevel(), shaft.getBlockPos());
        return own + extra;
    }

    private static void track(LevelAccessor level, BlockPos shaft) {
        if (level instanceof ServerLevel server) {
            LOADED.computeIfAbsent(server.dimension(), k -> new LongOpenHashSet()).add(shaft.asLong());
        }
    }

    /** Puts the current stress of every tracked block into its network; a machine placed or broken next to it changed it. */
    private static void updateLoads(ServerLevel level) {
        LongOpenHashSet loaded = LOADED.get(level.dimension());
        if (loaded == null || loaded.isEmpty()) {
            return;
        }
        for (long key : loaded.toLongArray()) {
            BlockPos pos = BlockPos.of(key);
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic)) {
                loaded.remove(key);
                continue;
            }
            if (kinetic.hasNetwork()) {
                KineticNetwork network = kinetic.getOrCreateNetwork();
                Float had = network.members.get(kinetic);
                float now = kinetic.calculateStressApplied();
                if (had != null && had != now) {
                    network.updateStressFor(kinetic, now);
                }
            }
            if (ShaftLoad.loadOn(kinetic) == 0) {
                loaded.remove(key);
            }
        }
    }

    /** The installed {@code MechPower.ShaftSource}. */
    public static boolean powers(LevelAccessor level, BlockPos machine, Direction side) {
        BlockPos np = machine.relative(side);
        BlockState ns = level.getBlockState(np);
        if (!(ns.getBlock() instanceof IRotate rotate) || !rotate.hasShaftTowards(level, np, ns, side.getOpposite())) return false;
        BlockEntity be = level.getBlockEntity(np);
        if (!(be instanceof KineticBlockEntity kinetic)) return false;
        boolean runs = CreateNumbers.machineRuns(kinetic.getSpeed());
        if (level instanceof Level l && !l.isClientSide) {
            WATCHED.computeIfAbsent(l.dimension(), k -> new Long2BooleanOpenHashMap()).put(machine.asLong(), runs);
            track(l, np);
        }
        return runs;
    }

    /** Server tick: re-check watched machines. */
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % WATCH_INTERVAL != 0) return;
        updateLoads(level); // before the machines re-read their power
        Long2BooleanOpenHashMap watched = WATCHED.get(level.dimension());
        if (watched == null || watched.isEmpty()) return;
        long[] keys = watched.keySet().toLongArray();
        for (long key : keys) {
            BlockPos pos = BlockPos.of(key);
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            boolean now = false;
            boolean sawShaft = false;
            if (state.getBlock() instanceof io.github.neworangecatfish.btcf.power.MechanicalConsumer c) {
                for (Direction d : Direction.values()) {
                    if (!c.acceptsAxleFrom(state, d)) continue;
                    BlockPos np = pos.relative(d);
                    BlockState ns = level.getBlockState(np);
                    if (ns.getBlock() instanceof IRotate rot && rot.hasShaftTowards(level, np, ns, d.getOpposite())
                            && level.getBlockEntity(np) instanceof KineticBlockEntity k) {
                        sawShaft = true;
                        if (CreateNumbers.machineRuns(k.getSpeed())) now = true;
                    }
                }
            }
            if (!sawShaft) { // the shaft or the machine is gone: drop it from the list
                watched.remove(key);
                continue;
            }
            if (watched.get(key) != now) {
                watched.put(key, now);
                state.neighborChanged(level, pos, state.getBlock(), pos, false);
            }
        }
    }

    /** A server stopped (or a test): forget everything. */
    public static void clear() {
        WATCHED.clear();
        LOADED.clear();
    }
}
