package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A machine block that takes its power from somewhere else than BTW axles (today: Create's rotation, see
 * {@code create.kinetic}). {@link MechPower#isPowered} asks this first and then does not look at axles or hand cranks.
 */
public interface ExternalPowered {
    boolean isExternallyPowered(LevelAccessor level, BlockPos pos, BlockState state);
}
