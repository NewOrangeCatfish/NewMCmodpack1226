package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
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
 * Wraps a vanilla shaped or shapeless recipe and lets it match only while a BTW difficulty parameter has a given value
 * (BTW's ConditionalRecipe). The wrapped recipe sits in the "recipe" field of the JSON.
 */
public final class ConditionalRecipe implements CraftingRecipe {
    private static final int MAX = 1 << 20;
    private final ResourceLocation id;
    private final JsonObject json;
    private final CraftingRecipe inner;
    private final String parameter;
    private final boolean mustBe;

    public ConditionalRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        this.parameter = GsonHelper.getAsString(json, "condition");
        this.mustBe = GsonHelper.getAsBoolean(json, "must_be");
        JsonObject in = GsonHelper.getAsJsonObject(json, "recipe");
        String type = GsonHelper.getAsString(in, "type");
        if (type.equals("minecraft:crafting_shaped")) {
            this.inner = RecipeSerializer.SHAPED_RECIPE.fromJson(id, in);
        } else if (type.equals("minecraft:crafting_shapeless")) {
            this.inner = RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, in);
        } else {
            throw new JsonSyntaxException("conditional recipe wraps only shaped or shapeless recipes, not " + type);
        }
    }

    public String parameter() {
        return parameter;
    }

    public boolean mustBe() {
        return mustBe;
    }

    public CraftingRecipe inner() {
        return inner;
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        return RecipeConditions.test(parameter, mustBe, level) && inner.matches(c, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        return inner.assemble(c, access);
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
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.CONDITIONAL;
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    /** Server and client both parse the same JSON text. */
    public static final class Serializer implements RecipeSerializer<ConditionalRecipe> {
        @Override
        public ConditionalRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new ConditionalRecipe(id, json);
        }

        @Override
        public ConditionalRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new ConditionalRecipe(id, GsonHelper.parse(buf.readUtf(MAX)));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ConditionalRecipe r) {
            buf.writeUtf(r.json.toString(), MAX);
        }
    }

}
