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
 * {@code allow_empty} lets an empty hand match. A spec with no items and no tags matches any stack.
 * Pure logic, no Minecraft classes.
 */
public final class ItemSpec {
    public static final ItemSpec ANY = new ItemSpec(Set.of(), Set.of(), false);

    private final Set<String> items;
    private final Set<String> tags;
    private final boolean allowEmpty;

    public ItemSpec(Set<String> items, Set<String> tags, boolean allowEmpty) {
        this.items = items;
        this.tags = tags;
        this.allowEmpty = allowEmpty;
    }

    public static ItemSpec fromJson(JsonObject o) {
        if (o == null) {
            return ANY;
        }
        return new ItemSpec(strings(o, "items"), strings(o, "tags"),
                o.has("allow_empty") && o.get("allow_empty").getAsBoolean());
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
