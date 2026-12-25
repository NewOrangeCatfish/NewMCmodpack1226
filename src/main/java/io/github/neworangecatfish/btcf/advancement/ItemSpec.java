package io.github.neworangecatfish.btcf.advancement;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Item condition of a btcf criterion: the stack's registry id is in {@code items}, or it is in one of the item
 * {@code tags}. Ids are plain strings on purpose: an advancement can name a btcf item that is not registered yet
 * (vanilla's own item predicate refuses unknown ids and the whole advancement would fail to load).
 * {@code allow_empty} lets an empty hand match. A spec with no items and no tags matches any stack. {@code min_tier} (a
 * tool tier id such as {@code minecraft:iron}) also asks a tool that carries its own tier (Tinkers) to be at least that
 * good; {@link BtcfTriggers} checks it, since it needs the stack.
 * Pure logic, no Minecraft classes.
 */
public final class ItemSpec {
    public static final ItemSpec ANY = new ItemSpec(Set.of(), Set.of(), false);

    private final Set<String> items;
    private final Set<String> tags;
    private final boolean allowEmpty;

    private String minTier;

    public ItemSpec(Set<String> items, Set<String> tags, boolean allowEmpty) {
        this.items = items;
        this.tags = tags;
        this.allowEmpty = allowEmpty;
    }

    public static ItemSpec fromJson(JsonObject o) {
        if (o == null) {
            return ANY;
        }
        ItemSpec spec = new ItemSpec(strings(o, "items"), strings(o, "tags"),
                o.has("allow_empty") && o.get("allow_empty").getAsBoolean());
        spec.minTier = o.has("min_tier") ? o.get("min_tier").getAsString() : null;
        return spec;
    }

    public String minTier() {
        return minTier;
    }

    private static Set<String> strings(JsonObject o, String key) {
        Set<String> s = new LinkedHashSet<>();
        if (o.has(key)) {
            for (JsonElement e : o.getAsJsonArray(key)) {
                s.add(e.getAsString());
            }
        }
        return s;
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        if (!items.isEmpty()) o.add("items", array(items));
        if (!tags.isEmpty()) o.add("tags", array(tags));
        if (allowEmpty) o.addProperty("allow_empty", true);
        if (minTier != null) o.addProperty("min_tier", minTier);
        return o;
    }

    private static JsonArray array(Set<String> s) {
        JsonArray a = new JsonArray();
        s.forEach(a::add);
        return a;
    }

    /** @param itemId registry id of the stack's item, or null for an empty stack */
    public boolean matches(String itemId, Predicate<String> hasTag) {
        if (itemId == null) {
            return allowEmpty || (items.isEmpty() && tags.isEmpty());
        }
        if (items.isEmpty() && tags.isEmpty()) {
            return true;
        }
        if (items.contains(itemId)) {
            return true;
        }
        for (String t : tags) {
            if (hasTag.test(t)) {
                return true;
            }
        }
        return false;
    }

    public boolean isAny() {
        return items.isEmpty() && tags.isEmpty() && !allowEmpty;
    }
}
