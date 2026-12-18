package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.function.BiFunction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Reads btcf recipes from JSON. The network form is the same JSON text, so client and server parse the same code. */
public final class BtcfSerializer<T extends BtcfRecipe> implements RecipeSerializer<T> {
    private static final int MAX = 1 << 20;
    private final BiFunction<ResourceLocation, JsonObject, T> factory;

    public BtcfSerializer(BiFunction<ResourceLocation, JsonObject, T> factory) {
        this.factory = factory;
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
