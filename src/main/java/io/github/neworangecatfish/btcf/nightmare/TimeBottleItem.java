package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Nightmare Mode's Bottle of Time (1.1.6, MIT; new code): drunk four times slower than food, it grants two achievements. */
public class TimeBottleItem extends Item {
    public static final int DRINK_TICKS = 128;

    public TimeBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return DRINK_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            BtcfAdvancementApi.fire(player, "nm_greed");
            BtcfAdvancementApi.fire(player, "nm_craft_oven_fast");
        }
        return super.finishUsingItem(stack, level, user);
    }
}
