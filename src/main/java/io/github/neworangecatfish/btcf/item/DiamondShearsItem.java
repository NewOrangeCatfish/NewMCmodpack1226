package io.github.neworangecatfish.btcf.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;

/** BTW diamond shears: 500 uses, diamond enchantability, 1.33 x the shears speed where shears are effective. */
public class DiamondShearsItem extends ShearsItem {
    public DiamondShearsItem(Properties p) {
        super(p);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float base = super.getDestroySpeed(stack, state);
        return base > 1.0F ? base * 1.33F : base;
    }

    @Override
    public int getEnchantmentValue() {
        return Tiers.DIAMOND.getEnchantmentValue();
    }
}
