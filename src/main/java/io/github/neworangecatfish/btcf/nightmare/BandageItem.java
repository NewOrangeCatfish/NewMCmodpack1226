package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Nightmare Mode Bandage (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): usable at any food level,
 * takes 140 ticks, heals half a heart and gives Regeneration II for 2 seconds, then the player must wait 10 seconds.
 */
public class BandageItem extends Item {
    public BandageItem(Properties properties) {
        super(properties.stacksTo(NightmareRules.BANDAGE_STACK));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return NightmareRules.BANDAGE_USE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.heal(NightmareRules.BANDAGE_HEAL);
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, NightmareRules.BANDAGE_REGEN_TICKS, 1));
        }
        if (entity instanceof Player player) {
            player.getCooldowns().addCooldown(this, NightmareRules.BANDAGE_COOLDOWN_TICKS);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }
}
