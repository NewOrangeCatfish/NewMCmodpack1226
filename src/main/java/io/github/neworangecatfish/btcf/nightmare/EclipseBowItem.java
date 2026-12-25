package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.item.CompositeBowItem;
import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Nightmare Mode's Eclipse Bow: a composite bow that draws twice as fast and is the only bow that shoots the Magic Arrow,
 * three at a time (one straight, one to each side) as far as the arrows in the stack reach. Other arrows leave it as from a
 * composite bow.
 */
public class EclipseBowItem extends CompositeBowItem {
    public static final int ECLIPSE_DURABILITY = 1000;
    /** Speed of a magic arrow at full draw (the source: pull strength times 4). */
    public static final float MAGIC_SPEED = 4.0F;

    public EclipseBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> stack.is(ItemTags.ARROWS) || stack.getItem() instanceof MagicArrowItem;
    }

    @Override
    public void releaseUsing(ItemStack bow, Level level, LivingEntity shooter, int timeLeft) {
        if (!(shooter instanceof Player player)) {
            return;
        }
        int charge = (getUseDuration(bow) - timeLeft) * 2; // draws twice as fast
        ItemStack arrows = player.getProjectile(bow);
        if (!(arrows.getItem() instanceof MagicArrowItem magic)) {
            super.releaseUsing(bow, level, shooter, getUseDuration(bow) - charge);
            return;
        }
        boolean free = player.getAbilities().instabuild
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bow) > 0;
        charge = ForgeEventFactory.onArrowLoose(bow, level, player, charge, true);
        if (charge < 0) {
            return;
        }
        float pull = getPowerForTime(charge);
        if (pull < 0.1F) {
            return;
        }
        int count = free ? 3 : Math.min(3, arrows.getCount());
        if (!level.isClientSide) {
            float yaw = level.random.nextFloat() * 3.0F + 2.0F;
            float pitch = level.random.nextFloat() * 3.0F + 1.0F;
            for (int i = 0; i < count; i++) {
                float side = i == 0 ? 0.0F : i == 1 ? -1.0F : 1.0F;
                float up = i == 0 ? 0.0F : level.random.nextBoolean() ? 1.0F : -1.0F;
                AbstractArrow arrow = customArrow(magic.createArrow(level, arrows, player));
                arrow.shootFromRotation(player, player.getXRot() + up * pitch, player.getYRot() + side * yaw, 0.0F, pull * MAGIC_SPEED, 1.0F);
                if (pull == 1.0F) {
                    arrow.setCritArrow(true);
                }
                int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
                if (power > 0) {
                    arrow.setBaseDamage(arrow.getBaseDamage() + power * 0.5 + 0.5);
                }
                int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bow);
                if (punch > 0) {
                    arrow.setKnockback(punch);
                }
                if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow) > 0) {
                    arrow.setSecondsOnFire(100);
                }
                if (free) {
                    arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
                }
                level.addFreshEntity(arrow);
            }
            bow.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + pull * 0.5F);
        if (!free) {
            arrows.shrink(count);
            if (arrows.isEmpty()) {
                player.getInventory().removeItem(arrows);
            }
        }
    }
}
