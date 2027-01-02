package io.github.neworangecatfish.btcf.storage;

import io.github.neworangecatfish.btcf.power.PowerBreaks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hamper: nine slots, opened with a right click like a chest. It refuses to open while the block above is a solid
 * support (BTW checks the face above; the lid needs the room). Source: BTW CE HamperBlock (read). The shape is a
 * hamper-sized box without the lid animation (needs-playtest).
 */
public class HamperBlock extends BasketBlock {
    public HamperBlock(Properties props) {
        super(props.noOcclusion());
    }

    @Override
    protected void dropParts(Level level, BlockPos pos) {
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("hemp_fibers"), 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("wicker_pane"), 4);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 2);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HamperBlockEntity(StorageRegistry.HAMPER_BE.get(), pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!canOpen(level, pos)) return InteractionResult.CONSUME;
        if (level.getBlockEntity(pos) instanceof HamperBlockEntity be) player.openMenu(be);
        return InteractionResult.CONSUME;
    }

    /** BTW: the lid needs room, so a solid face above keeps the hamper shut. */
    public static boolean canOpen(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return !level.getBlockState(above).isFaceSturdy(level, above, net.minecraft.core.Direction.DOWN);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (level.getBlockEntity(pos) instanceof HamperBlockEntity be) be.recheckOpen();
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p,
            net.minecraft.world.phys.shapes.CollisionContext c) {
        return net.minecraft.world.level.block.Block.box(1, 0, 1, 15, 16, 15);
    }
}
