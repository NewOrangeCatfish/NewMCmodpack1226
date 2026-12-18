package io.github.neworangecatfish.btcf.machine.recipe;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Lookups used by the machines. Everything is read from the level's recipe manager, so datapacks can change it. */
public final class MachineRecipes {
    private MachineRecipes() {
    }

    private static List<MachineRecipe> all(Level level, MachineRecipeKind kind) {
        return level.getRecipeManager().getAllRecipesFor(MachineRegistry.recipeType(kind));
    }

    public static Optional<MachineRecipe> millstone(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return all(level, MachineRecipeKind.MILLSTONE).stream().filter(r -> r.inputMatches(0, stack)).findFirst();
    }

    public static Optional<MachineRecipe> saw(Level level, BlockState state) {
        return all(level, MachineRecipeKind.SAW).stream().filter(r -> r.matchesBlock(state)).findFirst();
    }

    public static Optional<MachineRecipe> turntable(Level level, BlockState state) {
        return all(level, MachineRecipeKind.TURNTABLE).stream().filter(r -> r.matchesBlock(state)).findFirst();
    }

    /** {@code filter} is the stack in the hopper's filter slot. Empty filter never matches. */
    public static Optional<MachineRecipe> hopperFilter(Level level, ItemStack input, ItemStack filter) {
        if (input.isEmpty() || filter.isEmpty()) {
            return Optional.empty();
        }
        return all(level, MachineRecipeKind.HOPPER_FILTER).stream()
                .filter(r -> r.inputMatches(0, input) && r.filter.test(filter)).findFirst();
    }

    /** True if some hopper recipe uses this item as its filter. */
    public static boolean isFilter(Level level, ItemStack filter) {
        return !filter.isEmpty() && all(level, MachineRecipeKind.HOPPER_FILTER).stream().anyMatch(r -> r.filter.test(filter));
    }

    /** First packing recipe whose inputs are all covered by the loose items. */
    public static Optional<MachineRecipe> packing(Level level, List<ItemEntity> items) {
        return all(level, MachineRecipeKind.PISTON_PACKING).stream().filter(r -> coversInputs(r, items)).findFirst();
    }

    public static boolean coversInputs(MachineRecipe r, List<ItemEntity> items) {
        for (int i = 0; i < r.inputs.size(); i++) {
            int have = 0;
            for (ItemEntity e : items) {
                if (!e.isRemoved() && r.inputs.get(i).test(e.getItem())) {
                    have += e.getItem().getCount();
                }
            }
            if (have < r.inputCounts.get(i)) {
                return false;
            }
        }
        return true;
    }

    /** Removes the recipe's inputs from the loose items. Call only after {@link #coversInputs}. */
    public static void consumeInputs(MachineRecipe r, List<ItemEntity> items) {
        for (int i = 0; i < r.inputs.size(); i++) {
            int need = r.inputCounts.get(i);
            for (ItemEntity e : items) {
                if (need <= 0) {
                    break;
                }
                if (e.isRemoved() || !r.inputs.get(i).test(e.getItem())) {
                    continue;
                }
                int take = Math.min(need, e.getItem().getCount());
                ItemStack rest = e.getItem().copy();
                rest.shrink(take);
                need -= take;
                if (rest.isEmpty()) {
                    e.discard();
                } else {
                    e.setItem(rest);
                }
            }
        }
    }
}
