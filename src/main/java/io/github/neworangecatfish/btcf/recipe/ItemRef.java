package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.neworangecatfish.btcf.recipe.logic.BulkMatching;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An item requirement or an item result of a btcf recipe, read from JSON:
 * {"item": id} or {"tag": id} or {"any": [ids]}, plus optional "count" and "nbt" (SNBT).
 * Ids are looked up lazily, so a recipe that names an item nobody registered yet still parses; it just never matches.
 */
public final class ItemRef implements BulkMatching.Req<ItemKey> {
    @Nullable private final ResourceLocation item;
    @Nullable private final ResourceLocation tag;
    private final List<ResourceLocation> any;
    private final int count;
    @Nullable private final CompoundTag nbt;

    private ItemRef(@Nullable ResourceLocation item, @Nullable ResourceLocation tag, List<ResourceLocation> any, int count,
                    @Nullable CompoundTag nbt) {
        this.item = item;
        this.tag = tag;
        this.any = any;
        this.count = count;
        this.nbt = nbt;
    }

    public static ItemRef fromJson(JsonElement element) {
        if (!element.isJsonObject()) {
            throw new JsonSyntaxException("item reference must be an object: " + element);
        }
        JsonObject o = element.getAsJsonObject();
        ResourceLocation item = o.has("item") ? new ResourceLocation(GsonHelper.getAsString(o, "item")) : null;
        ResourceLocation tag = o.has("tag") ? new ResourceLocation(GsonHelper.getAsString(o, "tag")) : null;
        List<ResourceLocation> any = new ArrayList<>();
        if (o.has("any")) {
            for (JsonElement e : GsonHelper.getAsJsonArray(o, "any")) {
                any.add(new ResourceLocation(GsonHelper.convertToString(e, "any entry")));
            }
        }
        if ((item == null ? 0 : 1) + (tag == null ? 0 : 1) + (any.isEmpty() ? 0 : 1) != 1) {
            throw new JsonSyntaxException("item reference needs exactly one of item, tag, any: " + o);
        }
        int count = GsonHelper.getAsInt(o, "count", 1);
        if (count < 1 || count > 64 * 64) {
            throw new JsonSyntaxException("bad count " + count);
        }
        CompoundTag nbt = null;
        if (o.has("nbt")) {
            try {
                nbt = TagParser.parseTag(GsonHelper.getAsString(o, "nbt"));
            } catch (CommandSyntaxException ex) {
                throw new JsonSyntaxException("bad nbt: " + ex.getMessage());
            }
        }
        return new ItemRef(item, tag, any, count, nbt);
    }

    public static List<ItemRef> listFromJson(JsonObject o, String key) {
        JsonArray arr = GsonHelper.getAsJsonArray(o, key);
        List<ItemRef> out = new ArrayList<>();
        for (JsonElement e : arr) {
            out.add(fromJson(e));
        }
        return out;
    }

    @Override
    public int count() {
        return count;
    }

    public boolean isTag() {
        return tag != null;
    }

    @Override
    public boolean accepts(ItemKey kind) {
        if (nbt != null && !NbtUtils.compareNbt(nbt, kind.tag(), true)) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(kind.item());
        if (item != null) {
            return item.equals(key);
        }
        if (!any.isEmpty()) {
            return any.contains(key);
        }
        return kind.item().builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tag));
    }

    public boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && accepts(ItemKey.of(stack));
    }

    /** Every concrete item this reference can be, as stacks of the required count (for display). Unregistered ids are left out. */
    public List<ItemStack> displayStacks() {
        List<ItemStack> out = new ArrayList<>();
        if (item != null) {
            add(out, item);
        } else if (!any.isEmpty()) {
            any.forEach(id -> add(out, id));
        } else {
            BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag))
                    .ifPresent(named -> named.forEach(h -> out.add(stackOf(h.value()))));
        }
        return out;
    }

    private void add(List<ItemStack> out, ResourceLocation id) {
        BuiltInRegistries.ITEM.getOptional(id).ifPresent(i -> out.add(stackOf(i)));
    }

    private ItemStack stackOf(Item i) {
        ItemStack s = new ItemStack(i, count);
        if (nbt != null) {
            s.setTag(nbt.copy());
        }
        return s;
    }

    /** The result stack. Empty when the item is not registered (yet). A tag or any-list gives its first member. */
    public ItemStack toStack() {
        List<ItemStack> l = displayStacks();
        return l.isEmpty() ? ItemStack.EMPTY : l.get(0);
    }

    @Nullable
    public ResourceLocation itemId() {
        return item;
    }

    @Override
    public String toString() {
        return count + "x " + (item != null ? item : tag != null ? "#" + tag : any.toString());
    }
}
