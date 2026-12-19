package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.registry.BtcfTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW chisel: effective on blocks in {@code btcf:mineable/chisel}. {@code harvestLevel} is the BTW tool level
 * (0 wood, 1 stone, 2 iron, 3 diamond). Stone-cutting rules (what a chisel yields) are the tools thread's job.
 */
public class ChiselItem extends Item {
    private final int harvestLevel;
    private final float speed;

    public ChiselItem(Properties properties, int harvestLevel, float speed) {
        super(properties);
        this.harvestLevel = harvestLevel;
        this.speed = speed;
    }

    /** BTW {@code ChiselItem.onEntityHit} returns false: hitting a mob neither hurts the chisel nor counts. */
    @Override
    public boolean hurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
        return false;
    }

    public int harvestLevel() {
        return harvestLevel;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BtcfTags.MINEABLE_WITH_CHISEL) ? speed : 1.0F;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (!state.is(BtcfTags.MINEABLE_WITH_CHISEL)) return false;
        if (state.is(BtcfTags.NEEDS_SOULFORGED_STEEL_TOOL) || state.is(BtcfTags.NEEDS_TOOL_LEVEL_1000)) return false;
        if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) return harvestLevel >= 3;
        if (state.is(BlockTags.NEEDS_IRON_TOOL)) return harvestLevel >= 2;
        if (state.is(BlockTags.NEEDS_STONE_TOOL)) return harvestLevel >= 1;
        return true;
    }
}
