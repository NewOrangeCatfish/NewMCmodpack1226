package io.github.neworangecatfish.oat.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class StateLayoutTest {
    private static final Map<String, List<Object>> VALUES =
            Map.of("facing", List.of("n", "s", "w"), "lit", List.of(true, false), "age", List.of(0, 1, 2, 3, 4));
    private static final List<String> KEYS = List.of("age", "facing", "lit");

    private static Map<Map<String, Object>, String> all() {
        Map<Map<String, Object>, String> all = new LinkedHashMap<>();
        for (Object age : VALUES.get("age")) {
            for (Object facing : VALUES.get("facing")) {
                for (Object lit : VALUES.get("lit")) {
                    all.put(Map.of("age", age, "facing", facing, "lit", lit), age + " " + facing + " " + lit);
                }
            }
        }
        return all;
    }

    @Test
    void everyChangeOfOnePropertyFindsTheRightVariant() {
        Map<Map<String, Object>, String> all = all();
        StateLayout layout = StateLayout.of(all, KEYS, VALUES::get);
        all.forEach((state, name) -> {
            int at = layout.indexOf(state);
            for (String key : KEYS) {
                for (Object value : VALUES.get(key)) {
                    Map<String, Object> changed = new java.util.HashMap<>(state);
                    changed.put(key, value);
                    if (value.equals(state.get(key))) {
                        assertNull(layout.neighbour(at, key, value));
                    } else {
                        assertSame(all.get(changed), layout.neighbour(at, new String(key), value));
                    }
                }
            }
            assertNull(layout.neighbour(at, "other", 1));
            assertNull(layout.neighbour(at, "age", 99));
            assertNull(layout.neighbour(at, "age", null));
        });
    }

    @Test
    void aPartialSetOfVariantsIsLeftToVanilla() {
        Map<Map<String, Object>, String> all = all();
        all.remove(all.keySet().iterator().next());
        assertNull(StateLayout.of(all, KEYS, VALUES::get));
    }

    @Test
    void aBlockWithoutPropertiesHasOneVariant() {
        StateLayout layout = StateLayout.of(Map.of(Map.<String, Object>of(), "stone"), List.<String>of(), VALUES::get);
        assertEquals(0, layout.indexOf(Map.of()));
        assertNull(layout.neighbour(0, "age", 1));
    }
}
