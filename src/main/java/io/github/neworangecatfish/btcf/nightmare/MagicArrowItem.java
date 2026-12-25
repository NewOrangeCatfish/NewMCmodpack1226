package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Nightmare Mode's Magic Arrow: passes through everything it hits, lands even on a mob that was just hurt, and may come back. */
public final class MagicArrowItem extends ArrowItem {
    public static final String TAG = "btcf_magic_arrow";

    public MagicArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        Arrow arrow = new Arrow(level, shooter);
        arrow.addTag(TAG);
        arrow.setPierceLevel((byte) 127);
        return arrow;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
