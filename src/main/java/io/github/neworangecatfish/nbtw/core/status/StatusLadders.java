package io.github.neworangecatfish.nbtw.core.status;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The status ladders: level tables from data/nbtw/rules/status_effects.json and the evaluators.
 * Pure Java. Evaluator rules were read from BTWPlayerStatuses (BTW CE 3.1.1), written here new.
 */
public final class StatusLadders {
    public static final int MAX_LEVEL_HUNGER = 5;
    public static final int MAX_LEVEL_HEALTH = 5;
    public static final int MAX_LEVEL_FAT = 4;
    public static final int MAX_LEVEL_GLOOM = 3;

    private static final String RESOURCE = "/data/nbtw/rules/status_effects.json";
    private static List<StatusEffectDef> defs;

    public static synchronized List<StatusEffectDef> defs() {
        if (defs == null) {
            try (InputStream in = StatusLadders.class.getResourceAsStream(RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("missing resource " + RESOURCE);
                }
                JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                List<StatusEffectDef> list = new ArrayList<>();
                for (JsonElement el : root.getAsJsonArray("effects")) {
                    JsonObject o = el.getAsJsonObject();
                    list.add(new StatusEffectDef(StatusCategory.byKey(o.get("category").getAsString()),
                            o.get("level").getAsInt(), o.get("name").getAsString(), o.get("lang_key").getAsString(),
                            o.get("multiplier").getAsFloat(), o.get("multiplicative").getAsBoolean(),
                            o.get("movement").getAsBoolean(), o.get("mining").getAsBoolean(),
                            o.get("attack").getAsBoolean(), o.get("no_sprint").getAsBoolean(),
                            o.get("no_jump").getAsBoolean(),
                            o.get("potion").isJsonNull() ? null : o.get("potion").getAsString()));
                }
                defs = List.copyOf(list);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return defs;
    }

    /** The definition for a category and level, or null for level 0 (no effect). */
    public static StatusEffectDef def(StatusCategory category, int level) {
        if (level <= 0) {
            return null;
        }
        for (StatusEffectDef d : defs()) {
            if (d.category() == category && d.level() == level) {
                return d;
            }
        }
        throw new IllegalArgumentException(category + " level " + level);
    }

    /**
     * Hunger level from the food level (0 to 60). Level L holds when
     * {@code food <= start - gap*6*(L-1)} and {@code food > start - gap*6*L}, with
     * {@code start = 24 - offset*6}. Returns 0 when no level holds. Creative players get 0.
     */
    public static int hungerLevel(int food, int offset, int gap, boolean creative) {
        if (creative) {
            return 0;
        }
        int start = 24 - offset * 6;
        for (int level = MAX_LEVEL_HUNGER; level >= 1; level--) {
            int max = start - gap * 6 * (level - 1);
            int min = start - gap * 6 * level;
            if (max >= food && min < food) {
                return level;
            }
        }
        return 0;
    }

    /** Health level from health in half hearts (start 10, scale 2). */
    public static int healthLevel(float health, int offset, int gap, boolean creative) {
        if (creative) {
            return 0;
        }
        int start = 10 - offset * 2;
        for (int level = MAX_LEVEL_HEALTH; level >= 1; level--) {
            float max = start - gap * 2 * (level - 1);
            float min = start - gap * 2 * level;
            if (max >= health && min < health) {
                return level;
            }
        }
        return 0;
    }

    /** Fat level from the saturation level (0 to 20): start 12 + offset*6, steps of gap*2. */
    public static int fatLevel(float saturation, int offset, int gap, boolean creative) {
        if (creative) {
            return 0;
        }
        float start = 12 + offset * 6;
        for (int level = MAX_LEVEL_FAT; level >= 1; level--) {
            float min = start + gap * 2 * (level - 1);
            float max = start + gap * 2 * level;
            if (max >= saturation && min < saturation) {
                return level;
            }
        }
        return 0;
    }

    private StatusLadders() {}
}
