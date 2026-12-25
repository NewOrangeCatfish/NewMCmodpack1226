package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Nightmare Mode's Assault Rifle (ItemAR, MIT): each use shoots a fast arrow that cannot be picked up (damage 10 per unit
 * of speed, speed 4.5), with endless ammunition. It does not fire in the No Hit challenge.
 */
public class RifleItem extends Item {
    public static final float SPEED = 4.5F;
    public static final double DAMAGE = 10.0;

    public RifleItem(Item.Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (NightmareState.noHit()) {
            return InteractionResultHolder.pass(stack);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F,
                2.1F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide) {
            Arrow bullet = new Arrow(level, player);
            bullet.setBaseDamage(DAMAGE);
            bullet.pickup = AbstractArrow.Pickup.DISALLOWED;
            bullet.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, SPEED, 1.0F);
            level.addFreshEntity(bullet);
        }
        return InteractionResultHolder.consume(stack);
    }
}
