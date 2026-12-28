package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Wraps a vanilla shaped or shapeless recipe and narrows when it matches. The wrapped recipe sits in the "recipe" field of
 * the JSON.
 * <ul>
 *   <li>{@code condition} + {@code must_be}: only while a BTW difficulty parameter has that value (BTW's ConditionalRecipe).</li>
 *   <li>{@code unless_only}: not when all the wood in the grid is one of these items. BTW's oak fence gate, trapdoor and boat
 *       take any planks; 1.20 has its own for spruce, birch and jungle, and one grid can only give one of the two.</li>
 * </ul>
 */
public final class ConditionalRecipe implements CraftingRecipe {
    private static final int MAX = 1 << 20;
    private static final TagKey<Item> PLANKS = tag("planks");
    private static final TagKey<Item> SIDINGS = tag("wooden_sidings");
    private final ResourceLocation id;
    private final JsonObject json;
    private final CraftingRecipe inner;
    private final String parameter;
    private final boolean mustBe;
    private final Set<ResourceLocation> unlessOnly = new HashSet<>();

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation(BtcfInfo.MOD_ID, path));
    }

    public ConditionalRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        this.parameter = GsonHelper.getAsString(json, "condition", null);
        this.mustBe = parameter != null && GsonHelper.getAsBoolean(json, "must_be");
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "unless_only", new JsonArray())) {
            unlessOnly.add(new ResourceLocation(GsonHelper.convertToString(e, "unless_only entry")));
        }
        if (parameter == null && unlessOnly.isEmpty()) {
            throw new JsonSyntaxException("conditional recipe needs condition or unless_only: " + id);
        }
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

    /** The difficulty parameter, or null for a recipe that does not depend on one. */
    public String parameter() {
        return parameter;
    }

    public boolean mustBe() {
        return mustBe;
    }

    /** The woods that keep their own vanilla recipe (see the class comment), for recipe viewers. */
    public Set<ResourceLocation> unlessOnly() {
        return unlessOnly;
    }

    /** True unless a difficulty condition is set and not met in this world. */
    public boolean active(Level level) {
        return parameter == null || RecipeConditions.test(parameter, mustBe, level);
    }

    /** True when the wood in the grid is all one item of {@code unless_only}. */
    private boolean leftToAnother(CraftingContainer c) {
        if (unlessOnly.isEmpty()) {
            return false;
        }
        Item only = null;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty() || !s.is(PLANKS) && !s.is(SIDINGS)) {
                continue;
            }
            if (only != null && only != s.getItem()) {
                return false;
            }
            only = s.getItem();
        }
        return only != null && unlessOnly.contains(ForgeRegistries.ITEMS.getKey(only));
    }

    public CraftingRecipe inner() {
        return inner;
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        return active(level) && !leftToAnother(c) && inner.matches(c, level);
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
