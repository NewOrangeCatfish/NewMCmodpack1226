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

/**
 * A hopper with a filter block splits an item: hopperOutput stays in the hopper, filteredOutput falls through.
 * Soul recipes use soul sand as the filter and have no hopper output.
 */
public final class HopperFilteringRecipe extends BtcfRecipe {
    private final ItemRef input;
    private final BlockRef filter;
    private final ItemRef hopperOutput;   // may be null
    private final ItemRef filteredOutput; // may be null
    private final boolean soul;

    public HopperFilteringRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.input = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "input"));
        this.filter = BlockRef.fromJson(GsonHelper.getAsJsonObject(json, "filter"));
        this.hopperOutput = json.has("hopper_output") ? ItemRef.fromJson(json.get("hopper_output")) : null;
        this.filteredOutput = json.has("filtered_output") ? ItemRef.fromJson(json.get("filtered_output")) : null;
        this.soul = GsonHelper.getAsBoolean(json, "soul_recipe", false);
        if (hopperOutput == null && filteredOutput == null) {
            throw new com.google.gson.JsonSyntaxException("hopper filtering recipe without output: " + id);
        }
    }

    public ItemRef input() {
        return input;
    }

    public BlockRef filter() {
        return filter;
    }

    public boolean isSoulRecipe() {
        return soul;
    }

    public boolean matches(ItemStack stack, BlockState filterBlock) {
        return input.accepts(stack) && filter.matches(filterBlock);
    }

    /** What stays in the hopper, empty if nothing. */
    public ItemStack hopperOutput() {
        return hopperOutput == null ? ItemStack.EMPTY : hopperOutput.toStack();
    }

    /** What falls through the filter, empty if nothing. */
    public ItemStack filteredOutput() {
        return filteredOutput == null ? ItemStack.EMPTY : filteredOutput.toStack();
    }

    @Override
    public List<ItemStack> outputs() {
        List<ItemStack> out = new ArrayList<>();
        if (!filteredOutput().isEmpty()) {
            out.add(filteredOutput());
        }
        if (!hopperOutput().isEmpty()) {
            out.add(hopperOutput());
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.HOPPER_FILTERING;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.HOPPER_FILTERING;
    }
}
