package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;

/** A block the kiln bakes into items. cookTimeMultiplier multiplies the kiln's base time (clay 4, ore chunks 8, default 1). */
public final class KilnRecipe extends BtcfRecipe {
    private final BlockRef input;
    private final List<ItemRef> outputs;
    private final int cookTimeMultiplier;

    public KilnRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.input = BlockRef.fromJson(GsonHelper.getAsJsonObject(json, "input"));
        this.outputs = ItemRef.listFromJson(json, "outputs");
        this.cookTimeMultiplier = GsonHelper.getAsInt(json, "cook_time_multiplier", 1);
    }

    public BlockRef input() {
        return input;
    }

    public int cookTimeMultiplier() {
        return cookTimeMultiplier;
    }

    public boolean matches(BlockState state) {
        return input.matches(state);
    }

    @Override
    public List<ItemStack> outputs() {
        return resolve(outputs);
    }

    static List<ItemStack> resolve(List<ItemRef> refs) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemRef r : refs) {
            ItemStack s = r.toStack();
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.KILN;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.KILN;
    }
}
