package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import io.github.neworangecatfish.btcf.recipe.logic.BulkMatching;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;

/** A piston squeezes loose items or blocks into one block. The first matching recipe (lowest order) wins. */
public final class PistonPackingRecipe extends BtcfRecipe {
    private final List<ItemRef> inputs;
    private final ResourceLocation outputBlock;
    private final List<ItemRef> secondary;

    public PistonPackingRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.inputs = ItemRef.listFromJson(json, "inputs");
        this.outputBlock = new ResourceLocation(GsonHelper.getAsString(json, "output_block"));
        this.secondary = ItemRef.listFromJson(json, "secondary_outputs");
    }

    public List<ItemRef> inputs() {
        return inputs;
    }

    public Optional<Block> outputBlock() {
        return BuiltInRegistries.BLOCK.getOptional(outputBlock);
    }

    public ResourceLocation outputBlockId() {
        return outputBlock;
    }

    /** Items handed back (for example an empty bucket). */
    public List<ItemStack> secondaryOutputs() {
        return KilnRecipe.resolve(secondary);
    }

    public boolean matches(List<ItemStack> stacks) {
        return BulkMatching.assign(inputs, BulkRecipe.tally(stacks)) != null;
    }

    @Override
    public List<ItemStack> outputs() {
        List<ItemStack> out = new ArrayList<>();
        outputBlock().ifPresent(b -> {
            ItemStack s = new ItemStack(b);
            if (!s.isEmpty()) {
                out.add(s);
            }
        });
        out.addAll(secondaryOutputs());
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.PISTON_PACKING;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.PISTON_PACKING;
    }
}
