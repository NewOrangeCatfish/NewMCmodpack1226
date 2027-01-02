package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW RopeItem: used on an anchor or on a hanging rope it lengthens the rope by one block, at the bottom. This is how a
 * rope ladder is let down a shaft. (read: BTW CE RopeItem, specification)
 */
public class RopeItem extends Item {
    public RopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockState clicked = level.getBlockState(ctx.getClickedPos());
        boolean turnedAnchor = clicked.getBlock() instanceof AnchorBlock
                && clicked.getValue(AnchorBlock.FACING) != net.minecraft.core.Direction.UP;
        if (!turnedAnchor && !(clicked.getBlock() instanceof RopeBlock)) {
            return InteractionResult.PASS;
        }
        BlockPos pos = ctx.getClickedPos().below();
        while (level.getBlockState(pos).getBlock() instanceof RopeBlock) pos = pos.below();
        if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, PowerRegistry.ROPE.get().defaultBlockState(), 3);
            level.playSound(null, pos, SoundType.WOOL.getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            Player player = ctx.getPlayer();
            if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
