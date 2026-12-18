package io.github.neworangecatfish.btcf.heat.recipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * One bulk recipe of a cauldron, stoked cauldron or stoked crucible (BTW "bulk crafting"): every input is consumed
 * together. An input is satisfied when the vessel holds at least {@code count} items matching the ingredient;
 * for a tag ingredient the count must come from one single member item. First matching recipe wins (order matters).
 */
public final class VesselRecipe implements VesselMatch {
    public record Input(Ingredient ingredient, int count) {}

    private final List<Input> inputs;
    private final List<ItemStack> outputs;

    public VesselRecipe(List<Input> inputs, List<ItemStack> outputs) {
        this.inputs = List.copyOf(inputs);
        this.outputs = outputs.stream().map(ItemStack::copy).toList();
    }

    public List<Input> inputs() { return inputs; }

    @Override
    public List<ItemStack> outputs() { return outputs.stream().map(ItemStack::copy).toList(); }

    public boolean matches(List<ItemStack> contents) {
        return plan(contents) != null;
    }

    /** Removes the inputs from the given slot list. Returns false (and changes nothing) when it does not match. */
    @Override
    public boolean consume(List<ItemStack> contents) {
        Map<Integer, Integer> plan = plan(contents);
        if (plan == null) return false;
        plan.forEach((slot, n) -> contents.get(slot).shrink(n));
        return true;
    }

    /** slot index to count to remove, or null if an input cannot be met. Inputs are planned on a scratch copy. */
    private Map<Integer, Integer> plan(List<ItemStack> contents) {
        Map<Integer, Integer> take = new HashMap<>();
        for (Input in : inputs) {
            // group the matching, not yet reserved stacks by item
            Map<Item, List<Integer>> byItem = new HashMap<>();
            for (int i = 0; i < contents.size(); i++) {
                ItemStack s = contents.get(i);
                if (s.isEmpty() || !in.ingredient().test(s)) continue;
                if (s.getCount() - take.getOrDefault(i, 0) <= 0) continue;
                byItem.computeIfAbsent(s.getItem(), k -> new ArrayList<>()).add(i);
            }
            boolean met = false;
            for (List<Integer> slots : byItem.values()) {
                int have = 0;
                for (int i : slots) have += contents.get(i).getCount() - take.getOrDefault(i, 0);
                if (have < in.count()) continue;
                int need = in.count();
                for (int i : slots) {
                    int avail = contents.get(i).getCount() - take.getOrDefault(i, 0);
                    int n = Math.min(avail, need);
                    take.merge(i, n, Integer::sum);
                    need -= n;
                    if (need == 0) break;
                }
                met = true;
                break;
            }
            if (!met) return null;
        }
        return take;
    }
}
