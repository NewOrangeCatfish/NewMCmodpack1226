package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import io.github.neworangecatfish.btcf.recipe.logic.BulkMatching;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Cauldron, stoked cauldron, crucible, stoked crucible, mill stone and loom recipes. All inputs must be present together
 * (extra items do not matter), a tag input needs the count of ONE member, the outputs are produced together.
 */
public final class BulkRecipe extends BtcfRecipe {
    private final BulkSystem system;
    private final List<ItemRef> inputs;
    private final List<ItemRef> outputs;

    public BulkRecipe(BulkSystem system, ResourceLocation id, JsonObject json) {
        super(id, json);
        this.system = system;
        this.inputs = ItemRef.listFromJson(json, "inputs");
        this.outputs = ItemRef.listFromJson(json, "outputs");
        if (inputs.isEmpty() || outputs.isEmpty()) {
            throw new com.google.gson.JsonSyntaxException("bulk recipe needs inputs and outputs: " + id);
        }
    }

    public BulkSystem system() {
        return system;
    }

    public List<ItemRef> inputs() {
        return inputs;
    }

    public List<ItemRef> outputRefs() {
        return outputs;
    }

    @Override
    public List<ItemStack> outputs() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemRef r : outputs) {
            ItemStack s = r.toStack();
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }

    /** Count what the stacks hold, by item kind. */
    public static Map<ItemKey, Integer> tally(List<ItemStack> stacks) {
        Map<ItemKey, Integer> have = new LinkedHashMap<>();
        for (ItemStack s : stacks) {
            if (!s.isEmpty()) {
                have.merge(ItemKey.of(s), s.getCount(), Integer::sum);
            }
        }
        return have;
    }

    /** The picks that satisfy this recipe from these stacks, or null. */
    public List<BulkMatching.Pick<ItemKey>> assign(List<ItemStack> stacks) {
        return BulkMatching.assign(inputs, tally(stacks));
    }

    public boolean matches(List<ItemStack> stacks) {
        return assign(stacks) != null;
    }

    /** Removes the inputs from the stacks (shrinks them). Returns false and changes nothing if the recipe does not match. */
    public boolean consume(List<ItemStack> stacks) {
        List<BulkMatching.Pick<ItemKey>> picks = assign(stacks);
        if (picks == null) {
            return false;
        }
        for (BulkMatching.Pick<ItemKey> p : picks) {
            int left = p.count();
            for (ItemStack s : stacks) {
                if (left == 0) {
                    break;
                }
                if (!s.isEmpty() && ItemKey.of(s).equals(p.kind())) {
                    int take = Math.min(left, s.getCount());
                    s.shrink(take);
                    left -= take;
                }
            }
        }
        return true;
    }

    @Override
    public boolean matches(Container container, Level level) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            l.add(container.getItem(i));
        }
        return matches(l);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.BULK.get(system);
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.BULK.get(system);
    }
}
