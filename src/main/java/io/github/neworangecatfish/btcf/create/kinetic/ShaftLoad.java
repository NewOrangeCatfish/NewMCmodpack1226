package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlock;
import io.github.neworangecatfish.btcf.automation.LoomBlock;
import io.github.neworangecatfish.btcf.automation.ScrewPumpBlock;
import io.github.neworangecatfish.btcf.heat.block.BellowsBlock;
import io.github.neworangecatfish.btcf.heat.block.VesselBlock;
import io.github.neworangecatfish.btcf.machine.block.MillstoneBlock;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.power.ExternalPowered;
import io.github.neworangecatfish.btcf.power.GearBoxBlock;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The stress of the BTW machines that are not Create blocks. Each one counts on the one Create block whose shaft it takes
 * its power from, as if that block had a higher impact. Worked out from the blocks around the shaft every time Create asks,
 * so it is the same after a reload. The hosted hopper, turntable and pulley are Create blocks with their own impact.
 */
public final class ShaftLoad {
    private ShaftLoad() {}

    /** Stress impact (per RPM) of the BTW machines drawing from this Create block. */
    public static float loadOn(KineticBlockEntity shaft) {
        Level level = shaft.getLevel();
        if (level == null) {
            return 0;
        }
        BlockPos pos = shaft.getBlockPos();
        BlockState state = shaft.getBlockState();
        if (!(state.getBlock() instanceof IRotate rotate)) {
            return 0;
        }
        double total = 0;
        for (Direction d : Direction.values()) {
            BlockPos machine = pos.relative(d);
            if (!level.isLoaded(machine)) {
                continue;
            }
            BlockState machineState = level.getBlockState(machine);
            Block block = machineState.getBlock();
            if (draws(block) && ((MechanicalConsumer) block).acceptsAxleFrom(machineState, d.getOpposite())
                    && rotate.hasShaftTowards(level, pos, state, d) && pos.equals(supplier(level, machine, machineState))) {
                total += impactOf(block);
            }
        }
        return (float) total;
    }

    /** A plain BTW machine: the gear box and clutch only listen to BTW axles, the hosted machines are Create blocks. */
    private static boolean draws(Block block) {
        return block instanceof MechanicalConsumer && !(block instanceof ExternalPowered) && !(block instanceof GearBoxBlock);
    }

    /**
     * The one shaft a machine is charged on: the first that turns fast enough to run it, else the first at all. A machine
     * between two shafts pays once.
     */
    static BlockPos supplier(Level level, BlockPos machine, BlockState state) {
        MechanicalConsumer consumer = (MechanicalConsumer) state.getBlock();
        BlockPos first = null;
        for (Direction side : Direction.values()) {
            if (!consumer.acceptsAxleFrom(state, side)) {
                continue;
            }
            BlockPos at = machine.relative(side);
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState there = level.getBlockState(at);
            if (there.getBlock() instanceof IRotate rotate && rotate.hasShaftTowards(level, at, there, side.getOpposite())
                    && level.getBlockEntity(at) instanceof KineticBlockEntity kinetic) {
                // the theoretical speed stays when the network is overstressed, so the charge does not jump about
                if (CreateNumbers.machineRuns(kinetic.getTheoreticalSpeed())) {
                    return at;
                }
                if (first == null) {
                    first = at;
                }
            }
        }
        return first;
    }

    static double impactOf(Block block) {
        if (block instanceof BellowsBlock) {
            return CreateNumbers.BELLOWS_IMPACT;
        }
        if (block instanceof MillstoneBlock) {
            return CreateNumbers.MILLSTONE_IMPACT;
        }
        if (block instanceof SawBlock) {
            return CreateNumbers.SAW_IMPACT;
        }
        if (block instanceof VesselBlock) {
            return CreateNumbers.TIPPED_VESSEL_IMPACT;
        }
        if (block instanceof LoomBlock) {
            return CreateNumbers.LOOM_IMPACT;
        }
        if (block instanceof ScrewPumpBlock) {
            return CreateNumbers.SCREW_PUMP_IMPACT;
        }
        if (block instanceof ArcaneVesselBlock) {
            return CreateNumbers.ARCANE_VESSEL_IMPACT;
        }
        return CreateNumbers.OTHER_MACHINE_IMPACT;
    }
}
