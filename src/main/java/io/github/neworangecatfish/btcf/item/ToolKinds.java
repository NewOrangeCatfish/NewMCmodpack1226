package io.github.neworangecatfish.btcf.item;

import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.common.ToolActions;

/**
 * "Is this a pickaxe, and how good is it" for any mod's tools. Vanilla tool classes are asked first; other tools
 * (Tinkers' Construct, which is the only tool line in the modpack) answer through Forge tool actions and their tier.
 * The real tier of a Tinkers tool is in the stack ({@code tic_stats}), whatever its item class says.
 */
public final class ToolKinds {
    private ToolKinds() {}

    public static boolean isPickaxe(ItemStack stack) {
        return stack.getItem() instanceof PickaxeItem || stack.canPerformAction(ToolActions.PICKAXE_DIG);
    }

    public static boolean isShovel(ItemStack stack) {
        return stack.getItem() instanceof ShovelItem || stack.canPerformAction(ToolActions.SHOVEL_DIG);
    }

    public static boolean isSword(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.canPerformAction(ToolActions.SWORD_DIG);
    }

    /** The tier a stack carries itself (Tinkers tools), or null. */
    public static Tier stackTier(ItemStack stack) {
        if (stack.getTag() == null || !stack.getTag().contains("tic_stats", Tag.TAG_COMPOUND)) {
            return null;
        }
        String name = stack.getTag().getCompound("tic_stats").getString("tconstruct:harvest_tier");
        ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        return id == null ? null : TierSortingRegistry.byName(id);
    }

    /** Vanilla harvest level: 0 wood and gold, 1 stone, 2 iron, 3 diamond, 4 netherite. */
    public static int level(ItemStack stack) {
        Tier own = stackTier(stack); // first: a Tinkers tool is also a TieredItem, with a placeholder tier
        if (own != null) {
            return own.getLevel();
        }
        if (stack.getItem() instanceof TieredItem t) {
            return t.getTier().getLevel();
        }
        // another mod's pickaxe: ask what it can harvest
        if (stack.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState())) {
            return 3;
        }
        if (stack.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState())) {
            return 2;
        }
        return stack.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()) ? 1 : 0;
    }

    /**
     * True when the stack has no tier of its own, or its tier is {@code minimum} or better (vanilla items named in an
     * advancement pass by their id; a Tinkers tool has to be made of good enough material).
     */
    public static boolean atLeast(ItemStack stack, ResourceLocation minimum) {
        Tier own = stackTier(stack);
        Tier min = TierSortingRegistry.byName(minimum);
        if (own == null || min == null) {
            return stack.getTag() == null || !stack.getTag().contains("tic_stats", Tag.TAG_COMPOUND);
        }
        var order = TierSortingRegistry.getSortedTiers();
        return order.indexOf(own) >= order.indexOf(min);
    }
}
