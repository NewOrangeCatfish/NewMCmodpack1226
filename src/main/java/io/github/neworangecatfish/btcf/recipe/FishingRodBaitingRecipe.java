package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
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
 * One fishing rod plus exactly one bait item, nothing else in the grid, give a baited fishing rod that keeps the rod's
 * damage and tag (BTW's FishingRodBaitingRecipe). JSON: {@code rod}, {@code bait}, {@code result} (item references).
 */
public final class FishingRodBaitingRecipe implements CraftingRecipe, JsonGridSerializer.HasJson {
    private final ResourceLocation id;
    private final JsonObject json;
    private final ItemRef rod;
    private final ItemRef bait;
    private final ItemRef result;

    public FishingRodBaitingRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        this.rod = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "rod"));
        this.bait = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "bait"));
        this.result = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "result"));
    }

    public ItemRef rod() {
        return rod;
    }

    public ItemRef bait() {
        return bait;
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        int rods = 0;
        int baits = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (rod.accepts(s)) {
                rods++;
            } else if (bait.accepts(s)) {
                baits++;
            } else {
                return false;
            }
        }
        return rods == 1 && baits == 1;
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        ItemStack base = result.toStack();
        if (base.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (rod.accepts(s)) {
                ItemStack out = new ItemStack(base.getItem(), 1);
                if (s.hasTag()) {
                    out.setTag(s.getTag().copy());
                }
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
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
        return BtcfRecipeSerializers.FISHING_ROD_BAITING;
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }
}
