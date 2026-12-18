package io.github.neworangecatfish.btcf.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The {@code facts} condition of a {@code btcf:event} criterion. Pure logic (no Minecraft classes) so JUnit can test it.
 * A fact is a string. A condition is either an exact value ({@code "entity": "minecraft:wolf"}) or a number range
 * ({@code "level": {"min": 5}}). The matcher accepts when every condition has a fact and it passes. Extra facts are ignored.
 */
public final class FactMatcher {
    public static final FactMatcher ANY = new FactMatcher(Map.of());

    private record Cond(String exact, Double min, Double max) {
        boolean test(String fact) {
            if (exact != null) {
                return exact.equals(fact);
            }
            double v;
            try {
                v = Double.parseDouble(fact);
            } catch (NumberFormatException e) {
                return false;
            }
            return (min == null || v >= min) && (max == null || v <= max);
        }
    }

    private final Map<String, Cond> conds;

    private FactMatcher(Map<String, Cond> conds) {
        this.conds = conds;
    }

    public static FactMatcher fromJson(JsonObject facts) {
        if (facts == null || facts.size() == 0) {
            return ANY;
        }
        Map<String, Cond> m = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : facts.entrySet()) {
            JsonElement v = e.getValue();
            if (v.isJsonObject()) {
                JsonObject o = v.getAsJsonObject();
                Double min = o.has("min") ? o.get("min").getAsDouble() : null;
                Double max = o.has("max") ? o.get("max").getAsDouble() : null;
                if (min == null && max == null) {
                    throw new JsonParseException("fact '" + e.getKey() + "' needs min or max");
                }
                m.put(e.getKey(), new Cond(null, min, max));
            } else if (v.isJsonPrimitive()) {
                m.put(e.getKey(), new Cond(v.getAsString(), null, null));
            } else {
                throw new JsonParseException("fact '" + e.getKey() + "' must be a value or a min/max object");
            }
        }
        return new FactMatcher(m);
    }

    public JsonObject toJson() {
        JsonObject out = new JsonObject();
        conds.forEach((k, c) -> {
            if (c.exact != null) {
                out.addProperty(k, c.exact);
            } else {
                JsonObject r = new JsonObject();
                if (c.min != null) r.addProperty("min", c.min);
                if (c.max != null) r.addProperty("max", c.max);
                out.add(k, r);
            }
        });
        return out;
    }

    public boolean matches(Map<String, String> facts) {
        for (Map.Entry<String, Cond> e : conds.entrySet()) {
            String f = facts.get(e.getKey());
            if (f == null || !e.getValue().test(f)) {
                return false;
            }
        }
        return true;
    }

    public int size() {
        return conds.size();
    }
}
