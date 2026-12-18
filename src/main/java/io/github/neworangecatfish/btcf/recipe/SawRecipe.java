package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

/** A block the saw cuts up into items. */
public final class SawRecipe extends BtcfRecipe {
    private final BlockRef input;
    private final List<ItemRef> outputs;

    public SawRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.input = BlockRef.fromJson(GsonHelper.getAsJsonObject(json, "input"));
        this.outputs = ItemRef.listFromJson(json, "outputs");
    }

    public BlockRef input() {
        return input;
    }

    public List<ItemRef> outputRefs() {
        return outputs;
    }

    public boolean matches(BlockState state) {
        return input.matches(state);
    }

    @Override
    public List<ItemStack> outputs() {
        return KilnRecipe.resolve(outputs);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.SAW;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.SAW;
    }
}
