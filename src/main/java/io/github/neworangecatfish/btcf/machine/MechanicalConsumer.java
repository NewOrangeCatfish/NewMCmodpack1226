package io.github.neworangecatfish.btcf.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Contract between the powered machines of this package and the mechanical power network.
 *
 * <p>Push model: the power network decides whether a machine gets power (axle line pointing at an accepted face, see
 * {@code data/power.json}) and calls {@link #setMechOn}. A machine never looks for axles itself; it only reads its own
 * {@link #MECH_ON} block state property. Hand cranks, gear boxes and the like are therefore outside this package.
 *
 * <p>Written against an interface because the power-network thread owns the network. When it lands on dev, it should
 * call {@link #setMechOn} when a line turns on or off and {@link #overpower} for the thunderstorm wind mill event.
 */
public interface MechanicalConsumer {
    /** True while the machine gets mechanical power. Replaces the BTW metadata "on" bit. */
    BooleanProperty MECH_ON = BooleanProperty.create("mech_on");

    /** True if an axle (or hand crank) touching this machine on {@code face} may feed it. Faces are of the machine. */
    boolean canInputAxlePowerFrom(BlockState state, Direction face);

    /** Called after {@link #MECH_ON} changed. Default: nothing. */
    default void onMechChanged(Level level, BlockPos pos, BlockState newState) {
    }

    /** What the machine does when the network overpowers it. BTW: the machine breaks. */
    default void overpower(Level level, BlockPos pos, BlockState state) {
        level.destroyBlock(pos, true);
    }

    static boolean isMechOn(BlockState state) {
        return state.hasProperty(MECH_ON) && state.getValue(MECH_ON);
    }

    /** Turn a machine on or off. Does nothing for blocks that are not consumers. */
    static void setMechOn(Level level, BlockPos pos, boolean on) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MechanicalConsumer consumer) || !state.hasProperty(MECH_ON)) {
            return;
        }
        if (state.getValue(MECH_ON) != on) {
            BlockState next = state.setValue(MECH_ON, on);
            level.setBlock(pos, next, 3);
            consumer.onMechChanged(level, pos, next);
        }
    }
}
