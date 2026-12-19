package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW charred stump (hardness 3, harvest level 1000, drops nothing, not flammable). Every break with any tool takes one damage
 * step (0 to 3) instead of breaking; at damage 3 the next break removes it, see {@link LogChewing}. Narrow at the top: the
 * bottom has the caps and rings, the column reaches the top face.
 */
public class CharredStumpBlock extends Block {
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, 3);

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (int d = 0; d < 4; d++) SHAPES[d] = ChewedLogShapes.shape(Direction.Axis.Y, ChewedLogShapes.boxes(d, false, true));
    }

    public CharredStumpBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DAMAGE);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return SHAPES[s.getValue(DAMAGE)];
    }
}
