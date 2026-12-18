package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import io.github.neworangecatfish.btcf.recipe.logic.GridMatching;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Soulforge recipe on a 4x4 grid, shaped (pattern at any offset, mirrored allowed) or shapeless. One item per slot. */
public final class SoulforgeRecipe extends BtcfRecipe {
    public static final int SIZE = 4;
    private final boolean shaped;
    private final List<String> pattern;
    private final Map<Character, ItemRef> key;
    private final List<ItemRef> ingredients;
    private final ItemRef result;

    public SoulforgeRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.shaped = GsonHelper.getAsBoolean(json, "shaped");
        this.result = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "result"));
        this.pattern = new ArrayList<>();
        this.key = new HashMap<>();
        this.ingredients = new ArrayList<>();
        if (shaped) {
            for (JsonElement e : GsonHelper.getAsJsonArray(json, "pattern")) {
                pattern.add(GsonHelper.convertToString(e, "pattern row"));
            }
            if (pattern.isEmpty() || pattern.size() > SIZE) {
                throw new JsonSyntaxException("soulforge pattern height must be 1 to 4: " + id);
            }
            for (String row : pattern) {
                if (row.length() > SIZE) {
                    throw new JsonSyntaxException("soulforge pattern width must be 1 to 4: " + id);
                }
            }
            for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
                if (e.getKey().length() != 1) {
                    throw new JsonSyntaxException("pattern key must be one character: " + e.getKey());
                }
                key.put(e.getKey().charAt(0), ItemRef.fromJson(e.getValue()));
            }
            for (String row : pattern) {
                for (char c : row.toCharArray()) {
                    if (c != ' ' && !key.containsKey(c)) {
                        throw new JsonSyntaxException("pattern uses '" + c + "' with no key: " + id);
                    }
                }
            }
        } else {
            ingredients.addAll(ItemRef.listFromJson(json, "ingredients"));
            if (ingredients.isEmpty() || ingredients.size() > SIZE * SIZE) {
                throw new JsonSyntaxException("soulforge shapeless needs 1 to 16 ingredients: " + id);
            }
        }
    }

    public boolean isShaped() {
        return shaped;
    }

    public List<String> pattern() {
        return pattern;
    }

    public Map<Character, ItemRef> key() {
        return key;
    }

    public List<ItemRef> ingredients() {
        return ingredients;
    }

    /** @param cells 16 slots row by row, empty stacks count as empty */
    public boolean matches(List<ItemStack> cells) {
        if (cells.size() != SIZE * SIZE) {
            return false;
        }
        List<ItemStack> grid = new ArrayList<>();
        for (ItemStack s : cells) {
            grid.add(s.isEmpty() ? null : s);
        }
        if (shaped) {
            Map<Character, Predicate<ItemStack>> k = new HashMap<>();
            key.forEach((c, ref) -> k.put(c, ref::accepts));
            return GridMatching.shaped(pattern, k, grid, SIZE, SIZE);
        }
        List<Predicate<ItemStack>> ings = new ArrayList<>();
        for (ItemRef r : ingredients) {
            ings.add(r::accepts);
        }
        return GridMatching.shapeless(ings, grid);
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
    public List<ItemStack> outputs() {
        ItemStack s = result.toStack();
        return s.isEmpty() ? List.of() : List.of(s);
    }

    public ItemRef result() {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.SOULFORGE;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.SOULFORGE;
    }
}
