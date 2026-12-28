package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A shaped recipe whose result takes its colour from the wool in the grid (BTW's WoolArmorRecipe and WoolBlockRecipe).
 * The shape is read by vanilla's shaped serializer. {@code "colour_mode"} says what to do with the average colour:
 * <ul>
 *   <li>{@code armor}: the result gets the average colour as {@code display.color} (the dyed-armour tag).</li>
 *   <li>{@code block}: the result becomes the vanilla wool block of the closest wool colour.</li>
 * </ul>
 * Wool pieces, knitted wool and vanilla wool blocks count, by item name ({@link WoolColors#indexOfWoolItemPath}).
 */
public final class WoolShapedRecipe implements CraftingRecipe, JsonGridSerializer.HasJson {
    /** What to do with the average colour. */
    public enum Mode { ARMOR, BLOCK }

    private final ResourceLocation id;
    private final JsonObject json;
    private final CraftingRecipe inner;
    private final Mode mode;

    public WoolShapedRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        String m = GsonHelper.getAsString(json, "colour_mode");
        this.mode = switch (m) {
            case "armor" -> Mode.ARMOR;
            case "block" -> Mode.BLOCK;
            default -> throw new JsonSyntaxException("colour_mode must be armor or block, not " + m);
        };
        this.inner = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
    }

    /** The vanilla shaped recipe this one wraps (shape, ingredients, result), for recipe viewers. */
    public CraftingRecipe inner() {
        return inner;
    }

    public Mode mode() {
        return mode;
    }

    /** Colour indices (dye order) of the btcf wool in a grid, in slot order. */
    public static int[] woolIndices(CraftingContainer c) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(s.getItem());
            int idx = WoolColors.indexOfWoolItemPath(key.getPath());
            if (idx >= 0) {
                l.add(idx);
            }
        }
        return l.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        return inner.matches(c, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        return coloured(inner.assemble(c, access), woolIndices(c));
    }

    /** The plain result dyed by the wool in the grid (colour indices in dye order). */
    public ItemStack coloured(ItemStack result, int[] woolIndices) {
        int average = WoolColors.average(woolIndices);
        if (mode == Mode.ARMOR) {
            result.getOrCreateTagElement("display").putInt("color", average);
            return result;
        }
        Item wool = BuiltInRegistries.ITEM.get(
                new ResourceLocation("minecraft", WoolColors.NAMES[WoolColors.closestIndex(average)] + "_wool"));
        return new ItemStack(wool, result.getCount());
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return inner.canCraftInDimensions(w, h);
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return inner.getResultItem(access);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return inner.getIngredients();
    }

    @Override
    public CraftingBookCategory category() {
        return inner.category();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public JsonObject json() {
        return json;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.WOOL_SHAPED;
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }
}
