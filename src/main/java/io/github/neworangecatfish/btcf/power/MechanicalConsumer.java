package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The interface every machine that takes mechanical power implements (on its Block class).
 * A machine is simply on or off (BTW has no speed or torque). Implement this and ask {@link MechPower#isPowered}
 * from your scheduled tick, or extend {@link MechanicalConsumerBlock} which does that for you.
 */
public interface MechanicalConsumer {
    /**
     * Does this machine take power from an axle that sits on {@code side} of it and points at it?
     * {@code side} is the face of the machine, so an axle at {@code pos.above()} is {@link Direction#UP}.
     */
    boolean acceptsAxleFrom(BlockState state, Direction side);

    /** Does this machine take power from a switched-on hand crank standing on {@code side}? Never DOWN in BTW. */
    default boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return false;
    }

    /** Called when a thunderstorm mill overpowers the axle line that ends at this machine. Default: it breaks. */
    default void onOverpower(Level level, BlockPos pos, BlockState state) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MECHANICAL_DEVICE_EXPLODE, pos, 0); // BTW effect 2235
        level.destroyBlock(pos, true);
    }

    /** Scheduled tick rate (ticks) the machine re-reads its power at. */
    default int powerTickRate(BlockState state) {
        return 10;
    }
}
