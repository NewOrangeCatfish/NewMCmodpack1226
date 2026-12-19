package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Knitting needles plus exactly two wool pieces (any colours) make a knitting item. Its colour is the wool colour
 * closest to the average of the two pieces, stored as {@code display.color}. The knitting item starts at the given
 * damage value (BTW: 599). BTW's KnittingRecipe.
 * JSON: {@code needles}, {@code wool}, {@code result} (item references) and optional {@code damage}.
 */
public final class KnittingRecipe implements CraftingRecipe, JsonGridSerializer.HasJson {
    private final ResourceLocation id;
    private final JsonObject json;
    private final ItemRef needles;
    private final ItemRef wool;
    private final ItemRef result;
    private final int damage;

    public KnittingRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        this.needles = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "needles"));
        this.wool = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "wool"));
        this.result = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "result"));
        this.damage = GsonHelper.getAsInt(json, "damage", 0);
    }

    public ItemRef needles() {
        return needles;
    }

    public ItemRef wool() {
        return wool;
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        int needleCount = 0;
        int woolCount = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (needles.accepts(s)) {
                needleCount++;
            } else if (wool.accepts(s)) {
                woolCount++;
            } else {
                return false;
            }
        }
        return needleCount == 1 && woolCount == 2;
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        ItemStack out = result.toStack().copy();
        if (out.isEmpty()) {
            return out;
        }
        out.setDamageValue(damage);
        int colour = WoolColors.RGB[WoolColors.closestIndex(WoolColors.average(WoolShapedRecipe.woolIndices(c)))];
        out.getOrCreateTagElement("display").putInt("color", colour);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 3;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return result.toStack();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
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
        return BtcfRecipeSerializers.KNITTING;
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }
}
