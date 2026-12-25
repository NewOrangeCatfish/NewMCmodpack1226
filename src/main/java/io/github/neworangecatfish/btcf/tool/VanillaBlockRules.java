package io.github.neworangecatfish.btcf.tool;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * BTW changes to vanilla blocks, read from {@code btcf_data/vanilla_blocks.json} (written by
 * {@code tools/gen_vanilla_block_rules.py}). The mixins ask this class for hardness and blast resistance; harvest levels
 * are block tags and drops are loot tables, so they need no code. Looked up by block identity, built on first use.
 */
public final class VanillaBlockRules {
    private VanillaBlockRules() {}

    /** @param hardness null = vanilla; @param wrongToolDrops the block has a loot table that decides by tool correctness */
    public record Rule(Float hardness, Float resistance, Integer level, boolean wrongToolDrops) {}

    private static volatile Map<Block, Rule> rules;

    /** Called for every block break speed and drop check, so the built map is read without taking a lock. */
    private static Map<Block, Rule> rules() {
        Map<Block, Rule> built = rules;
        return built != null ? built : build();
    }

    private static synchronized Map<Block, Rule> build() {
        if (rules == null) {
            Map<Block, Rule> m = new IdentityHashMap<>();
            try (Reader r = new InputStreamReader(VanillaBlockRules.class.getResourceAsStream("/btcf_data/vanilla_blocks.json"), StandardCharsets.UTF_8)) {
                JsonObject blocks = new Gson().fromJson(r, JsonObject.class).getAsJsonObject("blocks");
                for (var e : blocks.entrySet()) {
                    JsonObject o = e.getValue().getAsJsonObject();
                    var key = new net.minecraft.resources.ResourceLocation(e.getKey());
                    if (!BuiltInRegistries.BLOCK.containsKey(key)) continue;
                    m.put(BuiltInRegistries.BLOCK.get(key), new Rule(
                            o.get("hardness").isJsonNull() ? null : o.get("hardness").getAsFloat(),
                            o.get("resistance").isJsonNull() ? null : o.get("resistance").getAsFloat(),
                            o.get("level").isJsonNull() ? null : o.get("level").getAsInt(),
                            o.get("wrongToolDrops").getAsBoolean()));
                }
            } catch (Exception ex) {
                throw new IllegalStateException("cannot read btcf_data/vanilla_blocks.json", ex);
            }
            rules = m;
        }
        return rules;
    }

    /** @return the rule for a vanilla block, or null */
    public static Rule of(Block block) {
        return rules().get(block);
    }
}
