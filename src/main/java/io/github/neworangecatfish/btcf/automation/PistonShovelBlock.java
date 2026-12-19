package io.github.neworangecatfish.btcf.automation;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Piston shovel (BTW CE PistonShovelBlock, read; the digging itself is in {@link PistonShovel}). FACING is the side the blade
 * points to, TILT_UP says whether the scoop leads up or down (BTW "vertical orientation" 1 or 0). The block only stores the
 * two values; {@link #ejectDirection} tells which way dug up items are thrown for a given push direction.
 */
public class PistonShovelBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty TILT_UP = BooleanProperty.create("tilt_up");

    public PistonShovelBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TILT_UP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, TILT_UP);
    }

    /**
     * BTW: the facing follows the player, and the scoop tilts down when a side face is clicked in its upper half (or the
     * bottom face is clicked), otherwise up.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        boolean up = true;
        if (face == Direction.DOWN) {
            up = false;
        } else if (face != Direction.UP) {
            double fraction = ctx.getClickLocation().y - ctx.getClickedPos().getY();
            up = !(fraction > 0.5);
        }
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection()).setValue(TILT_UP, up);
    }

    /**
     * The direction dug up items are thrown when a piston pushes this shovel toward {@code push}, or null if this push does
     * not dig (BTW getPistonShovelEjectDirection): pushed along the blade it ejects up or down by the tilt, pushed along its
     * tilt (up or down) it ejects along the blade.
     */
    @Nullable
    public static Direction ejectDirection(Direction facing, boolean tiltUp, Direction push) {
        if (push.getAxis().isHorizontal()) {
            return push == facing ? (tiltUp ? Direction.UP : Direction.DOWN) : null;
        }
        return push == (tiltUp ? Direction.UP : Direction.DOWN) ? facing : null;
    }

    @Nullable
    public Direction ejectDirection(BlockState state, Direction push) {
        return ejectDirection(state.getValue(FACING), state.getValue(TILT_UP), push);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
