package io.github.neworangecatfish.btcf.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * BTW dung (DungItem, read): used on a sheep it startles it (a hit of 0 damage, so the sheep flinches) and is not
 * used up; used on anything else it does nothing. The crucible incinerates it and it floats, which is data.
 */
public class DungItem extends Item {
    public DungItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Sheep)) return InteractionResult.PASS;
        if (!player.level().isClientSide) {
            target.hurt(player.damageSources().generic(), 0.0F);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
