package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.advancement.AdvancementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.ItemStack;

/**
 * The few things Create's {@code KineticBlock} does that a BTW machine block (which has to keep its own base class) must
 * repeat. Copied in behaviour from Create 6.0.6's KineticBlock (MIT licensed, https://github.com/Creators-of-Create/Create).
 */
final class KineticSupport {
    private KineticSupport() {}

    /** Block placed or its state changed: a change that keeps the kinetic connections must not re-propagate the network. */
    static void onPlace(BlockState state, Level level, BlockPos pos, BlockState old) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof KineticBlockEntity kinetic) {
            kinetic.preventSpeedUpdate = 0;
            if (old.getBlock() != state.getBlock() || state.hasBlockEntity() != old.hasBlockEntity()) {
                return;
            }
            if (axisOf(old) != axisOf(state)) {
                return;
            }
            kinetic.preventSpeedUpdate = 2;
        }
    }

    static void updateIndirectNeighbourShapes(LevelAccessor level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) || kinetic.preventSpeedUpdate > 0) {
            return;
        }
        kinetic.warnOfMovement();
        kinetic.clearKineticInformation();
        kinetic.updateSpeed = true;
    }

    static void setPlacedBy(Level level, BlockPos pos, LivingEntity placer, ItemStack stack) {
        AdvancementBehaviour.setPlacedBy(level, pos, placer); // the rotation particles of Create's own blocks are left out
    }

    private static Direction.Axis axisOf(BlockState state) {
        return state.getBlock() instanceof IRotate rotate ? rotate.getRotationAxis(state) : null;
    }

    /** Horizontal axis of a machine placed by a player: the clicked side when it is horizontal, else the way the player looks. */
    static Direction.Axis horizontalAxis(Direction clickedFace, Direction horizontalLook) {
        return clickedFace.getAxis().isHorizontal() ? clickedFace.getAxis() : horizontalLook.getAxis();
    }

    static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> HORIZONTAL_AXIS = BlockStateProperties.HORIZONTAL_AXIS;
}
