package io.github.neworangecatfish.btcf.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FactMatcherTest {
    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    @Test
    void emptyConditionMatchesAnything() {
        assertTrue(FactMatcher.fromJson(null).matches(Map.of()));
        assertTrue(FactMatcher.fromJson(json("{}")).matches(Map.of("a", "b")));
    }

    @Test
    void exactValueMustBeEqual() {
        FactMatcher m = FactMatcher.fromJson(json("{\"entity\":\"minecraft:wolf\"}"));
        assertTrue(m.matches(Map.of("entity", "minecraft:wolf", "extra", "x")));
        assertFalse(m.matches(Map.of("entity", "minecraft:pig")));
        assertFalse(m.matches(Map.of()));
    }

    @Test
    void numberRange() {
        FactMatcher m = FactMatcher.fromJson(json("{\"level\":{\"min\":5}}"));
        assertTrue(m.matches(Map.of("level", "5")));
        assertTrue(m.matches(Map.of("level", "9.0")));
        assertFalse(m.matches(Map.of("level", "4")));
        assertFalse(m.matches(Map.of("level", "abc")));
        FactMatcher both = FactMatcher.fromJson(json("{\"x\":{\"min\":1,\"max\":3}}"));
        assertTrue(both.matches(Map.of("x", "3")));
        assertFalse(both.matches(Map.of("x", "4")));
    }

    @Test
    void jsonRoundTrip() {
        JsonObject in = json("{\"entity\":\"minecraft:sheep\",\"level\":{\"min\":5.0}}");
        FactMatcher m = FactMatcher.fromJson(in);
        assertEquals(2, m.size());
        assertEquals(in, m.toJson());
    }

    @Test
    void itemSpecRules() {
        ItemSpec s = new ItemSpec(Set.of("minecraft:lead"), Set.of("btcf:cooked_meats"), true);
        assertTrue(s.matches("minecraft:lead", t -> false));
        assertTrue(s.matches("minecraft:beef", t -> t.equals("btcf:cooked_meats")));
        assertFalse(s.matches("minecraft:beef", t -> false));
        assertTrue(s.matches(null, t -> false), "allow_empty lets an empty hand match");
        assertFalse(new ItemSpec(Set.of("minecraft:lead"), Set.of(), false).matches(null, t -> false));
        assertTrue(ItemSpec.ANY.matches("anything", t -> false));
        assertTrue(ItemSpec.ANY.matches(null, t -> false));
        assertTrue(ItemSpec.ANY.isAny());
    }

    @Test
    void itemSpecJsonRoundTrip() {
        JsonObject in = json("{\"items\":[\"a:b\"],\"tags\":[\"c:d\"],\"allow_empty\":true}");
        assertEquals(in, ItemSpec.fromJson(in).toJson());
    }
}
