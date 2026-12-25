package io.github.neworangecatfish.btcf.mob;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Loads the mob drop rules (data pack folder btcf_mob_drops). A rule replaces the listed vanilla drops of one entity type. */
public final class MobDropManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().create();
    public static final MobDropManager INSTANCE = new MobDropManager();

    public record Entry(String item, int base, int[][] dice, String cooked, String burned, String hunger,
                        int chanceBound, int chanceMult, boolean orLootingRoll, boolean playerKillOnly, boolean alwaysInNether) {}

    public record Rule(ResourceLocation entity, Set<ResourceLocation> removeVanilla, List<Entry> drops, int scrollOneIn, String scrollEnchantment) {}

    private volatile Map<ResourceLocation, Rule> rules = Collections.emptyMap();

    private MobDropManager() {
        super(GSON, "btcf_mob_drops");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Rule> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> e : files.entrySet()) {
            try {
                Rule r = parse(e.getValue().getAsJsonObject());
                out.put(r.entity(), r);
            } catch (RuntimeException ex) {
                LOGGER.error("bad mob drop file {}", e.getKey(), ex);
            }
        }
        rules = out;
        LOGGER.info("btcf mob drops: {} entity rules", out.size());
    }

    static Rule parse(JsonObject o) {
        Set<ResourceLocation> remove = new HashSet<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(o, "remove_vanilla_items")) {
            remove.add(new ResourceLocation(e.getAsString()));
        }
        List<Entry> drops = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(o, "drops")) {
            JsonObject d = e.getAsJsonObject();
            JsonArray diceJson = GsonHelper.getAsJsonArray(d, "dice");
            int[][] dice = new int[diceJson.size()][];
            for (int i = 0; i < dice.length; i++) {
                JsonArray a = diceJson.get(i).getAsJsonArray();
                dice[i] = new int[] {a.get(0).getAsInt(), a.get(1).getAsInt()};
            }
            JsonObject ch = d.has("chance") ? d.getAsJsonObject("chance") : null;
            drops.add(new Entry(GsonHelper.getAsString(d, "item"), GsonHelper.getAsInt(d, "base", 0), dice,
                    GsonHelper.getAsString(d, "cooked", null), GsonHelper.getAsString(d, "burned", null),
                    GsonHelper.getAsString(d, "hunger", null),
                    ch == null ? 0 : ch.get("bound").getAsInt(), ch == null ? 0 : ch.get("looting_mult").getAsInt(),
                    GsonHelper.getAsBoolean(d, "or_looting_roll", false), GsonHelper.getAsBoolean(d, "player_kill_only", false),
                    GsonHelper.getAsBoolean(d, "always_in_nether", false)));
        }
        JsonObject scroll = o.has("arcane_scroll") ? o.getAsJsonObject("arcane_scroll") : null;
        return new Rule(new ResourceLocation(GsonHelper.getAsString(o, "entity")), remove, drops,
                scroll == null ? 0 : scroll.get("one_in").getAsInt(), scroll == null ? null : scroll.get("enchantment").getAsString());
    }

    public Rule rule(ResourceLocation entityType) {
        return rules.get(entityType);
    }

    public int ruleCount() {
        return rules.size();
    }
}
