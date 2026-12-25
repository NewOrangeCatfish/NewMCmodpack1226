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
 * BTW chocolate milk bucket (BucketItemMilkChocolate, read): used on a block it is placed as a bucket block (tilted on a
 * wall it spills a chocolate milk puddle), used in the air it is drunk (hunger 9 and 0.25 saturation like BTW's constructor, which clears all status effects) and leaves an
 * empty bucket. Drinking is refused while the Hunger effect is active (food rule, {@link FoodRules#refusesToConsume}).
 */
public class ChocolateMilkBucketItem extends Item {
    public ChocolateMilkBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.placeFromItem(ctx,
                io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.Content.CHOCOLATE)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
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
            if (entity instanceof Player p) FoodRules.drink(p, FoodRules.CHOCOLATE_MILK_POINTS, FoodRules.DRINK_SATURATION);
        }
        if (entity instanceof Player p && p.getAbilities().instabuild) return stack;
        return new ItemStack(Items.BUCKET);
    }
}
