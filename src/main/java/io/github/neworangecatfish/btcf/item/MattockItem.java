package io.github.neworangecatfish.btcf.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.TierSortingRegistry;

/** BTW mattock: a soulforged steel pickaxe that also mines and harvests whatever a steel shovel does. */
public class MattockItem extends SteelTools.Pickaxe {
    public MattockItem(Properties p, int damageMod, float speedMod) {
        super(p, damageMod, speedMod);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float pick = super.getDestroySpeed(stack, state);
        float shovel = state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? getTier().getSpeed() : 1.0F;
        return Math.max(pick, shovel);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return super.isCorrectToolForDrops(stack, state)
                || (state.is(BlockTags.MINEABLE_WITH_SHOVEL) && TierSortingRegistry.isCorrectTierForDrops(getTier(), state));
    }
}
