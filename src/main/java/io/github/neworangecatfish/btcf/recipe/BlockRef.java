package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A block requirement of a btcf recipe: {"blocks": [ids], "tags": [ids]}, any of them matches. Looked up lazily. */
public final class BlockRef {
    private final List<ResourceLocation> blocks;
    private final List<ResourceLocation> tags;

    private BlockRef(List<ResourceLocation> blocks, List<ResourceLocation> tags) {
        this.blocks = blocks;
        this.tags = tags;
    }

    public static BlockRef fromJson(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new JsonSyntaxException("block reference must be an object: " + element);
        }
        JsonObject o = element.getAsJsonObject();
        List<ResourceLocation> blocks = new ArrayList<>();
        List<ResourceLocation> tags = new ArrayList<>();
        if (o.has("blocks")) {
            GsonHelper.getAsJsonArray(o, "blocks").forEach(e -> blocks.add(new ResourceLocation(GsonHelper.convertToString(e, "block"))));
        }
        if (o.has("tags")) {
            GsonHelper.getAsJsonArray(o, "tags").forEach(e -> tags.add(new ResourceLocation(GsonHelper.convertToString(e, "tag"))));
        }
        if (blocks.isEmpty() && tags.isEmpty()) {
            throw new JsonSyntaxException("block reference is empty: " + o);
        }
        return new BlockRef(blocks, tags);
    }

    public boolean matches(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (blocks.contains(key)) {
            return true;
        }
        for (ResourceLocation t : tags) {
            if (state.is(TagKey.create(Registries.BLOCK, t))) {
                return true;
            }
        }
        return false;
    }

    /** Block items that stand for this reference (for display). Unregistered ids and blocks without an item are left out. */
    public List<ItemStack> displayStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (ResourceLocation id : blocks) {
            BuiltInRegistries.BLOCK.getOptional(id).ifPresent(b -> addItem(out, b));
        }
        for (ResourceLocation t : tags) {
            BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, t))
                    .ifPresent(named -> named.forEach(h -> addItem(out, h.value())));
        }
        return out;
    }

    private static void addItem(List<ItemStack> out, Block b) {
        ItemStack s = new ItemStack(b);
        if (!s.isEmpty()) {
            out.add(s);
        }
    }

    public List<ResourceLocation> blockIds() {
        return blocks;
    }

    public List<ResourceLocation> tagIds() {
        return tags;
    }

    @Override
    public String toString() {
        return "blocks=" + blocks + " tags=" + tags;
    }
}
