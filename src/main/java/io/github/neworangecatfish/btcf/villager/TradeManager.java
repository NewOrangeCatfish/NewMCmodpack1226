package io.github.neworangecatfish.btcf.villager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Loads the BTW trade tables from data packs (folder btcf_trades), so packs can override them. */
public final class TradeManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().create();
    public static final TradeManager INSTANCE = new TradeManager();

    private volatile Map<String, TradeData.Profession> professions = Collections.emptyMap();

    private TradeManager() {
        super(GSON, "btcf_trades");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, TradeData.Profession> out = new HashMap<>();
        int top = 0, leaves = 0, playable = 0;
        for (Map.Entry<ResourceLocation, JsonElement> e : files.entrySet()) {
            try {
                TradeData.Profession p = TradeData.parseProfession(e.getValue().getAsJsonObject());
                out.put(p.name, p);
                top += p.trades.size();
                leaves += p.leafCount();
                playable += p.trades.stream().mapToInt(t -> t.playableLeaves().size()).sum();
            } catch (RuntimeException ex) {
                LOGGER.error("bad trade file {}", e.getKey(), ex);
            }
        }
        professions = out;
        LOGGER.info("btcf trades: {} professions, {} trades, {} concrete offers, {} playable now (the rest wait for their BTW items to be registered)",
                out.size(), top, leaves, playable);
    }

    public TradeData.Profession profession(String name) {
        return professions.get(name);
    }

    public Map<String, TradeData.Profession> all() {
        return professions;
    }
}
