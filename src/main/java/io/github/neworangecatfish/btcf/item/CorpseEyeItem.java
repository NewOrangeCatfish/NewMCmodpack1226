package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.mixin.EyeOfEnderAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * BTW corpse eye (CorpseEyeItem and CorpseEyeEntity). (read) Right click throws it toward the place where you last died
 * (in this dimension), or toward where you stand if you have not died here. It flies for 80 ticks and then drops again
 * with one more point of damage; the eye with damage 9 breaks instead of dropping. Ported on the vanilla eye of ender
 * entity (same flight and 80 tick life); BTW's blood and bubble trail particles are not ported.
 */
public class CorpseEyeItem extends Item {
    public static final int LAST_USE_DAMAGE = 9;

    public CorpseEyeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        BlockPos target = target(level, player);
        int damage = stack.getDamageValue();
        boolean drops = damage < LAST_USE_DAMAGE;
        EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5), player.getZ());
        ItemStack back = stack.copyWithCount(1);
        back.setDamageValue(Math.min(damage + 1, LAST_USE_DAMAGE));
        eye.setItem(back);
        eye.signalTo(target);
        ((EyeOfEnderAccessor) eye).btcf$setSurviveAfterDeath(drops);
        level.addFreshEntity(eye);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    /** The last death place in the player's dimension, otherwise the player's own block. */
    public static BlockPos target(Level level, Player player) {
        return player.getLastDeathLocation().filter(g -> g.dimension() == level.dimension()).map(GlobalPos::pos)
                .orElse(player.blockPosition());
    }
}
