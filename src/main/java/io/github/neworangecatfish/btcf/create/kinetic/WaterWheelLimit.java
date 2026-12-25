package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.kinetics.base.IRotate;
import io.github.neworangecatfish.btcf.create.CreateConfig;
import io.github.neworangecatfish.btcf.create.DelayedChecks;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;

/**
 * Water wheel cap (owner 2026-12-20, like BTW's three axles before a gear box): at most
 * {@link CreateConfig#maxWaterWheelsPerNetwork()} water wheels (small and large count one each) on one chain of connected Create
 * kinetic blocks. The check runs once, two ticks after a Create kinetic block is placed: it walks the connected blocks
 * (at most {@link CreateNumbers#WATER_WHEEL_SEARCH_LIMIT} of them) from the new block and, when the count is over the cap, breaks
 * the block that was just placed (it drops as an item). Nothing is scanned per tick. A chain that gets too big by merging
 * two chains is caught by the block that joins them, because that block is a placed kinetic block too.
 */
public final class WaterWheelLimit {
    private static final DelayedChecks<ServerLevel, Pending> PENDING = new DelayedChecks<>();
    static final int DELAY_TICKS = 2;

    private record Pending(ServerLevel level, BlockPos pos, ServerPlayer player) {}

    private WaterWheelLimit() {}

    /** Forge bus: a block was placed. */
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockState state = event.getPlacedBlock();
        if (!(state.getBlock() instanceof IRotate)) return;
        ServerPlayer player = event.getEntity() instanceof ServerPlayer p ? p : null;
        PENDING.add(level, level.getGameTime() + DELAY_TICKS, new Pending(level, event.getPos().immutable(), player));
    }

    /** Forge bus: a level unloads, so nothing may wait for it any more (the queue would keep the whole level alive). */
    public static void onLevelUnload(net.minecraftforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PENDING.dropOwner(level);
        }
    }

    /** Forge bus: run the due checks. */
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.size() == 0 || !(event.level instanceof ServerLevel level)) return;
        for (Pending p : PENDING.takeDue(level, level.getGameTime())) {
            check(p);
        }
    }

    private static void check(Pending p) {
        ServerLevel level = p.level;
        if (!level.isLoaded(p.pos)) return;
        BlockState state = level.getBlockState(p.pos);
        if (!(state.getBlock() instanceof IRotate) || !(level.getBlockEntity(p.pos) instanceof KineticBlockEntity start)) return;
        int max = CreateConfig.maxWaterWheelsPerNetwork();
        int wheels = countWheels(start, max);
        if (CreateNumbers.waterWheelsOverLimit(wheels, max)) {
            level.destroyBlock(p.pos, true);
            if (p.player != null) {
                p.player.displayClientMessage(Component.translatable("message.btcf.water_wheel_limit", max), true);
            }
        }
    }

    /** Water wheels in the chain of connected kinetic blocks around {@code start}; stops counting once it passes {@code max}. */
    static int countWheels(KineticBlockEntity start, int max) {
        Level level = start.getLevel();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<KineticBlockEntity> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.getBlockPos());
        int wheels = 0;
        while (!queue.isEmpty() && seen.size() <= CreateNumbers.WATER_WHEEL_SEARCH_LIMIT) {
            KineticBlockEntity be = queue.poll();
            if (be instanceof WaterWheelBlockEntity) {
                wheels++;
                if (wheels > max) return wheels;
            }
            for (BlockPos np : neighbourPositions(be)) {
                if (!level.isLoaded(np) || !seen.add(np)) continue;
                BlockEntity other = level.getBlockEntity(np);
                if (other instanceof KineticBlockEntity k && k.getBlockState().getBlock() instanceof IRotate
                        && (RotationPropagator.isConnected(be, k) || RotationPropagator.isConnected(k, be))) {
                    queue.add(k);
                }
            }
        }
        return wheels;
    }

    private static List<BlockPos> neighbourPositions(KineticBlockEntity be) {
        List<BlockPos> list = new ArrayList<>();
        for (Direction d : Direction.values()) list.add(be.getBlockPos().relative(d));
        BlockState state = be.getBlockState();
        if (state.getBlock() instanceof IRotate rot) {
            be.addPropagationLocations(rot, state, list);
        }
        return list;
    }

    /** Test seam: forget everything. */
    public static void clear() {
        PENDING.clear();
    }
}
