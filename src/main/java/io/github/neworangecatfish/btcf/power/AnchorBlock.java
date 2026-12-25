package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The weight under the rope. It and the platform blocks linked to it become a {@link MovingPlatformEntity} when the pulley moves. */
public class AnchorBlock extends Block {
    public AnchorBlock(Properties props) {
        super(props);
    }

    /** BTW AnchorBlock.retractRope: an empty hand takes back the lowest block of the rope hanging under the anchor. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()
                || !(level.getBlockState(pos.below()).getBlock() instanceof RopeBlock)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            BlockPos end = pos.below();
            while (level.getBlockState(end.below()).getBlock() instanceof RopeBlock) end = end.below();
            level.levelEvent(2001, end, Block.getId(level.getBlockState(end)));
            level.setBlock(end, Blocks.AIR.defaultBlockState(), 3);
            ItemStack rope = new ItemStack(PowerRegistry.ROPE_ITEM.get());
            if (!player.getInventory().add(rope)) player.drop(rope, false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isLadder(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level,
                            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
        return true;
    }
}
