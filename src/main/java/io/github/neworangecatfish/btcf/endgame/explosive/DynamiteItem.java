package io.github.neworangecatfish.btcf.endgame.explosive;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Dynamite (BTW DynamiteItem): thrown on use; if the thrower carries a flint and steel it takes 1 damage and the stick is thrown lit. */
public class DynamiteItem extends Item {
    public DynamiteItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            boolean lit = false;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(Items.FLINT_AND_STEEL)) {
                    lit = true;
                    s.hurtAndBreak(1, player, p -> {});
                    break;
                }
            }
            DynamiteEntity d = DynamiteEntity.thrownBy(level, player, lit);
            level.addFreshEntity(d);
            if (lit) level.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 1.0F, 1.0F);
            else level.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
