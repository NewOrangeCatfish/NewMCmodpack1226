package io.github.neworangecatfish.nbtw.core.difficulty;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The set of difficulty modes, loaded once from the JSON resource. Pure Java. */
public final class DifficultyModes {
    public static final String RESOURCE = "/data/nbtw/rules/difficulty_modes.json";

    private final Map<String, DifficultyMode> byId;
    private final String defaultId;

    private DifficultyModes(Map<String, DifficultyMode> byId, String defaultId) {
        this.byId = byId;
        this.defaultId = defaultId;
    }

    private static DifficultyModes cached;

    /** Loads the bundled table (cached). */
    public static synchronized DifficultyModes get() {
        if (cached == null) {
            try (InputStream in = DifficultyModes.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("missing resource " + RESOURCE);
                }
                cached = parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return cached;
    }

    public static DifficultyModes parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        Map<String, DifficultyMode> map = new LinkedHashMap<>();
        for (JsonElement el : root.getAsJsonArray("modes")) {
            JsonObject m = el.getAsJsonObject();
            String id = m.get("id").getAsString();
            Map<String, Object> params = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> e : m.getAsJsonObject("params").entrySet()) {
                var prim = e.getValue().getAsJsonPrimitive();
                params.put(e.getKey(), prim.isBoolean() ? (Object) prim.getAsBoolean() : (Object) prim.getAsDouble());
            }
            map.put(id, new DifficultyMode(id, params));
        }
        String def = root.get("default").getAsString();
        if (!map.containsKey(def)) {
            throw new IllegalStateException("default mode " + def + " not in table");
        }
        return new DifficultyModes(Collections.unmodifiableMap(map), def);
    }

    public DifficultyMode defaultMode() {
        return byId.get(defaultId);
    }

    public List<DifficultyMode> all() {
        return new ArrayList<>(byId.values());
    }

    public DifficultyMode byId(String id) {
        return byId.get(id);
    }

    /**
     * Command lookup: exact id, else the first mode whose path equals or starts with the text
     * ("relaxed", "btw:rel"). Null if none matches. BTW allows partial path matches.
     */
    public DifficultyMode find(String text) {
        String t = text.toLowerCase(java.util.Locale.ROOT);
        DifficultyMode exact = byId.get(t);
        if (exact != null) {
            return exact;
        }
        for (DifficultyMode m : byId.values()) {
            if (m.path().equals(t)) {
                return m;
            }
        }
        for (DifficultyMode m : byId.values()) {
            if (m.id().startsWith(t) || m.path().startsWith(t)) {
                return m;
            }
        }
        return null;
    }

    /** Saved id to mode, falling back to the default mode for an unknown id. */
    public DifficultyMode byIdOrDefault(String id) {
        DifficultyMode m = id == null ? null : byId.get(id);
        return m != null ? m : defaultMode();
    }
}
