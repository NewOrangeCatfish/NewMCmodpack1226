package io.github.neworangecatfish.btcf.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW battle axe. (read) Soulforged steel axe with damage 3 + material bonus, cobwebs break at speed 15 and always drop,
 * a hit costs 1 durability instead of 2, weapon enchantments apply, and it blocks like a sword.
 */
public class BattleAxeItem extends SteelTools.Axe {
    public BattleAxeItem(Properties p, float damageMod, float speedMod) {
        super(p, damageMod, speedMod);
    }

    private static boolean web(BlockState s) {
        return s.is(Blocks.COBWEB);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return web(state) ? 15.0F : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return web(state) || super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, e -> e.broadcastBreakEvent(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.category == EnchantmentCategory.WEAPON || super.canApplyAtEnchantingTable(stack, enchantment);
    }
}
