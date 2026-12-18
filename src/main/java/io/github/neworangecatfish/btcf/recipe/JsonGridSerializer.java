package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.function.BiFunction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Serializer for crafting-grid recipes that keep their JSON. The network form is the JSON text, as for the machine recipes. */
public final class JsonGridSerializer<T extends CraftingRecipe & JsonGridSerializer.HasJson> implements RecipeSerializer<T> {
    private static final int MAX = 1 << 20;
    private final BiFunction<ResourceLocation, JsonObject, T> factory;

    public JsonGridSerializer(BiFunction<ResourceLocation, JsonObject, T> factory) {
        this.factory = factory;
    }

    /** A recipe that can give back the JSON it was read from. */
    public interface HasJson {
        JsonObject json();
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json) {
        return factory.apply(id, json);
    }

    @Override
    public T fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return factory.apply(id, GsonHelper.parse(buf.readUtf(MAX)));
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, T recipe) {
        buf.writeUtf(recipe.json().toString(), MAX);
    }
}
