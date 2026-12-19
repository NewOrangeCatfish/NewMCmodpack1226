package io.github.neworangecatfish.btcf.cement;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** BTW cement bucket (BucketItemCement, read): pours a cement source on the clicked face and leaves an empty bucket. */
public class CementBucketItem extends Item {
    public CementBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState clicked = level.getBlockState(pos);
        BlockPos target = clicked.canBeReplaced() ? pos : pos.relative(ctx.getClickedFace());
        BlockState at = level.getBlockState(target);
        if (!at.isAir() && !at.canBeReplaced()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlock(target, ((CementBlock) BtcfBlocks.get("cement")).source(), 11);
            level.playSound(null, target, SoundEvents.GHAST_AMBIENT, SoundSource.BLOCKS, 0.5F, 2.0F);
            Player player = ctx.getPlayer();
            if (player != null && !player.getAbilities().instabuild) {
                player.setItemInHand(ctx.getHand(), new ItemStack(Items.BUCKET));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
