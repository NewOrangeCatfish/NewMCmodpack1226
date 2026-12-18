package io.github.neworangecatfish.btcf.core.difficulty;

import java.util.Map;

/**
 * One BTW difficulty mode: an id plus its effective parameter table (defaults already merged in).
 * Pure Java, no Minecraft classes. Values come from data/btcf/rules/difficulty_modes.json.
 */
public final class DifficultyMode {
    private final String id;
    private final Map<String, Object> params;

    public DifficultyMode(String id, Map<String, Object> params) {
        this.id = id;
        this.params = Map.copyOf(params);
    }

    public String id() {
        return id;
    }

    /** "btw:relaxed" gives "relaxed". */
    public String path() {
        int i = id.indexOf(':');
        return i < 0 ? id : id.substring(i + 1);
    }

    public boolean has(String name) {
        return params.containsKey(name);
    }

    private Object raw(String name) {
        Object v = params.get(name);
        if (v == null) {
            throw new IllegalArgumentException("unknown difficulty parameter " + name);
        }
        return v;
    }

    public boolean getBool(String name) {
        return (Boolean) raw(name);
    }

    public int getInt(String name) {
        return ((Number) raw(name)).intValue();
    }

    public double getDouble(String name) {
        return ((Number) raw(name)).doubleValue();
    }

    public float getFloat(String name) {
        return ((Number) raw(name)).floatValue();
    }

    /** Names of all boolean parameters, sorted. */
    public java.util.List<String> booleanParamNames() {
        return params.entrySet().stream().filter(e -> e.getValue() instanceof Boolean)
                .map(Map.Entry::getKey).sorted().toList();
    }

    public int paramCount() {
        return params.size();
    }

    // Parameter names used by M1 code (names as in BTW's DifficultyParam classes).
    public static final String STATUS_EFFECT_OFFSET = "StatusEffectOffset";
    public static final String STATUS_EFFECT_GAP = "StatusEffectGap";
    public static final String HEALTH_REGEN_DELAY_MULTIPLIER = "HealthRegenDelayMultiplier";
    public static final String HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER = "HungerIntensiveActionCostMultiplier";
    public static final String SHOULD_NETHER_HAVE_GLOOM = "ShouldNetherHaveGloom";
    public static final String IS_RESTRICTED = "IsRestricted";
    public static final String CAN_DIFFICULTY_BE_CHANGED = "CanDifficultyBeChanged";
    public static final String SHOULD_PLAYERS_HARDCORE_SPAWN = "ShouldPlayersHardcoreSpawn";
    public static final String SHOULD_HC_RADIUS_INCREASE = "ShouldHardcoreSpawnRadiusIncreaseWithProgress";
    public static final String CAN_PLAYERS_SPAWN_TOGETHER = "CanPlayersSpawnTogether";
    public static final String SHOULD_STRUCTURES_BE_ABANDONED = "ShouldStructuresBeAbandoned";
    public static final String ABANDONED_STRUCTURE_RANGE_MULTIPLIER = "AbandonedStructureRangeMultiplier";
}
