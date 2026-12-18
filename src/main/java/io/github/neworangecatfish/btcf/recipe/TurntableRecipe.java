package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A block the turntable turns into another block (or removes) after a number of rotations, dropping some items. */
public final class TurntableRecipe extends BtcfRecipe {
    private final BlockRef input;
    private final ResourceLocation outputBlock; // null: the block is removed
    private final int rotations;
    private final List<ItemRef> ejected;

    public TurntableRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.input = BlockRef.fromJson(GsonHelper.getAsJsonObject(json, "input"));
        this.outputBlock = json.has("output_block") ? new ResourceLocation(GsonHelper.getAsString(json, "output_block")) : null;
        this.rotations = GsonHelper.getAsInt(json, "rotations");
        this.ejected = ItemRef.listFromJson(json, "ejected_items");
    }

    public BlockRef input() {
        return input;
    }

    public int rotations() {
        return rotations;
    }

    public boolean removesBlock() {
        return outputBlock == null;
    }

    public ResourceLocation outputBlockId() {
        return outputBlock;
    }

    /** The result block, empty when the block is removed or not registered yet. */
    public Optional<Block> outputBlock() {
        return outputBlock == null ? Optional.empty() : BuiltInRegistries.BLOCK.getOptional(outputBlock);
    }

    public boolean matches(BlockState state) {
        return input.matches(state);
    }

    @Override
    public List<ItemStack> outputs() {
        List<ItemStack> out = new java.util.ArrayList<>();
        outputBlock().ifPresent(b -> {
            ItemStack s = new ItemStack(b);
            if (!s.isEmpty()) {
                out.add(s);
            }
        });
        out.addAll(KilnRecipe.resolve(ejected));
        return out;
    }

    public List<ItemStack> ejectedItems() {
        return KilnRecipe.resolve(ejected);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.TURNTABLE;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.TURNTABLE;
    }
}
