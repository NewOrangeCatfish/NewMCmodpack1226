package io.github.neworangecatfish.btcf.fluid;

import io.github.neworangecatfish.btcf.food.FoodRules;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW chocolate milk bucket (BucketItemMilkChocolate, read): used on a block it pours a chocolate milk puddle there, used in the
 * air it is drunk (hunger 9 and 0.25 saturation like BTW's constructor, which clears all status effects) and leaves an
 * empty bucket. Drinking is refused while the Hunger effect is active (food rule, {@link FoodRules#refusesToConsume}).
 */
public class ChocolateMilkBucketItem extends Item {
    public ChocolateMilkBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState clicked = level.getBlockState(pos);
        BlockPos target = clicked.canBeReplaced() && !clicked.liquid() ? pos : pos.relative(ctx.getClickedFace());
        BlockState at = level.getBlockState(target);
        if (!at.isAir() && !at.canBeReplaced()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlock(target, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("chocolate_milk_fluid").defaultBlockState(), 11);
            level.playSound(null, target, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            Player player = ctx.getPlayer();
            if (player != null && !player.getAbilities().instabuild) {
                player.setItemInHand(ctx.getHand(), new ItemStack(Items.BUCKET));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (FoodRules.refusesToConsume(player, stack) || !player.canEat(false)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.removeAllEffects();
            if (entity instanceof Player p) p.getFoodData().eat(9, 0.25F);
        }
        if (entity instanceof Player p && p.getAbilities().instabuild) return stack;
        return new ItemStack(Items.BUCKET);
    }
}
