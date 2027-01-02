package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** A shapeless recipe that hands back the glass bottle of a potion it uses up. Same JSON as {@code crafting_shapeless}. */
public final class BottleReturnRecipe extends ShapelessRecipe {
    public BottleReturnRecipe(ShapelessRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
        NonNullList<ItemStack> left = super.getRemainingItems(grid);
        for (int i = 0; i < left.size(); i++) {
            if (grid.getItem(i).getItem() instanceof PotionItem) left.set(i, new ItemStack(Items.GLASS_BOTTLE));
        }
        return left;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.BOTTLE_RETURN;
    }

    public static final class Serializer implements RecipeSerializer<BottleReturnRecipe> {
        @Override
        public BottleReturnRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new BottleReturnRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public BottleReturnRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new BottleReturnRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, BottleReturnRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
        }
    }
}
