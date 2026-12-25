package io.github.neworangecatfish.btcf.automation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The string between two stakes (BTW StakeStringBlock): up to three axis flags (a cell can carry a string along x, y and z
 * at once). No collision, a thin selection box per axis, one string dropped per axis. A flag stays only while both ends
 * of its axis are a stake or another cell of the same string; a right click plays a bass note whose pitch follows the
 * length of the string.
 */
public class StakeStringBlock extends Block {
    public static final BooleanProperty X = BooleanProperty.create("x");
    public static final BooleanProperty Y = BooleanProperty.create("y");
    public static final BooleanProperty Z = BooleanProperty.create("z");

    private static final VoxelShape SHAPE_X = Block.box(0, 7.5, 7.5, 16, 8.5, 8.5);
    private static final VoxelShape SHAPE_Y = Block.box(7.5, 0, 7.5, 8.5, 16, 8.5);
    private static final VoxelShape SHAPE_Z = Block.box(7.5, 7.5, 0, 8.5, 8.5, 16);

    public StakeStringBlock(Properties p) {
        super(p.noOcclusion().noCollission());
        registerDefaultState(stateDefinition.any().setValue(X, false).setValue(Y, false).setValue(Z, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(X, Y, Z);
    }

    public static BooleanProperty axisProp(Axis a) {
        return switch (a) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    public static boolean hasAnyAxis(BlockState s) {
        return s.getValue(X) || s.getValue(Y) || s.getValue(Z);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        VoxelShape shape = Shapes.empty();
        if (s.getValue(X)) shape = Shapes.or(shape, SHAPE_X);
        if (s.getValue(Y)) shape = Shapes.or(shape, SHAPE_Y);
        if (s.getValue(Z)) shape = Shapes.or(shape, SHAPE_Z);
        return shape.isEmpty() ? SHAPE_Y : shape;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    /** One string per axis the cell carries. */
    @Override
    public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
        List<ItemStack> out = new ArrayList<>();
        for (Axis a : Axis.values()) {
            if (s.getValue(axisProp(a))) out.add(new ItemStack(Items.STRING));
        }
        return out;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter g, BlockPos pos, BlockState s) {
        return new ItemStack(Items.STRING);
    }

    @Override
    public void neighborChanged(BlockState s, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide) validate(level, pos);
    }

    /** Drops the strings whose ends are gone and removes the cell when none are left. */
    public void validate(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() != this) return;
        boolean any = false;
        for (Axis a : Axis.values()) {
            if (!s.getValue(axisProp(a))) continue;
            if (validEnd(level, pos, Direction.get(Direction.AxisDirection.NEGATIVE, a))
                    && validEnd(level, pos, Direction.get(Direction.AxisDirection.POSITIVE, a))) {
                any = true;
            } else {
                s = s.setValue(axisProp(a), false);
                popResource(level, pos, new ItemStack(Items.STRING));
            }
        }
        level.setBlock(pos, any ? s : Blocks.AIR.defaultBlockState(), 3);
    }

    private boolean validEnd(Level level, BlockPos pos, Direction d) {
        BlockState n = level.getBlockState(pos.relative(d));
        if (n.getBlock() == this) return n.getValue(axisProp(d.getAxis()));
        return n.getBlock() instanceof StakeBlock;
    }

    /** Length in cells of the longest string through this cell (BTW computeStringLength). */
    public int stringLength(Level level, BlockPos pos) {
        int best = 0;
        BlockState s = level.getBlockState(pos);
        for (Axis a : Axis.values()) {
            if (!s.getValue(axisProp(a))) continue;
            int len = 1 + run(level, pos, Direction.get(Direction.AxisDirection.NEGATIVE, a))
                    + run(level, pos, Direction.get(Direction.AxisDirection.POSITIVE, a));
            best = Math.max(best, len);
        }
        return best;
    }

    private int run(Level level, BlockPos pos, Direction d) {
        int n = 0;
        BlockPos p = pos.relative(d);
        while (level.isLoaded(p) && level.getBlockState(p).getBlock() == this) {
            n++;
            p = p.relative(d);
        }
        return n;
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int length = stringLength(level, pos);
        if (!level.isClientSide) {
            double inverted = 64.0 - length;
            float pitch = (float) Math.pow(2.0, (inverted - 32.0) / 32.0);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.get(), SoundSource.BLOCKS, 3.0F, Math.max(0.5F, Math.min(2.0F, pitch)));
            player.displayClientMessage(Component.translatable("btcf.stake_string.length", length + 1), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
