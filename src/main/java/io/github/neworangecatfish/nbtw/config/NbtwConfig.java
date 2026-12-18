package io.github.neworangecatfish.nbtw.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Common config. Keys follow BTW CE's option names where one exists (E7 data "config_options"). */
public final class NbtwConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> DEFAULT_DIFFICULTY;
    public static final ForgeConfigSpec.BooleanValue INCREASE_LARGE_BIOME_HCS;
    public static final ForgeConfigSpec.BooleanValue INITIAL_SPAWN_IS_HARDCORE;
    public static final ForgeConfigSpec.BooleanValue ALWAYS_SPAWN_TOGETHER;
    public static final ForgeConfigSpec.IntValue MAX_PLAYERS_PER_HC_SPAWN;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LOCAL_CHAT;
    public static final ForgeConfigSpec.IntValue LOCAL_CHAT_RANGE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("general");
        DEFAULT_DIFFICULTY = b.comment("Difficulty mode id for newly created worlds (btw:standard, btw:relaxed, btw:hostile, btw:classic, btw:hostile_locked).")
                .define("default-difficulty", "btw:standard");
        INCREASE_LARGE_BIOME_HCS = b.comment("Multiply the hardcore spawn radius by 4 in large-biomes worlds.")
                .define("increase-large-biome-HCS", true);
        b.pop();
        b.push("server");
        INITIAL_SPAWN_IS_HARDCORE = b.comment("Give a new player a hardcore spawn on first join.")
                .define("initial-spawn-is-hardcore", false);
        ALWAYS_SPAWN_TOGETHER = b.comment("Players respawn near each other even after the Nether was reached.")
                .define("always-spawn-together", false);
        MAX_PLAYERS_PER_HC_SPAWN = b.comment("Most players that share one hardcore spawn location.")
                .defineInRange("max-players-per-hardcore-spawn-location", 4, 1, 1000);
        ENABLE_LOCAL_CHAT = b.comment("Normal chat only reaches players in range; /g and /global reach everyone.")
                .define("enable-local-chat", false);
        LOCAL_CHAT_RANGE = b.comment("Local chat range in blocks.")
                .defineInRange("local-chat-range", 128, 1, 30000000);
        b.pop();
        SPEC = b.build();
    }

    private NbtwConfig() {}
}
