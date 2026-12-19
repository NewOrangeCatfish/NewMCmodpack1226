package io.github.neworangecatfish.btcf.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Config {@code general.hardcore-buoy} (BTW CE: item entities get hardcore-buoy rules, items carry a buoyancy of buoyant,
 * neutral or non-buoyant; read from data/items.json and data/blocks.json, list in {@code btcf_data/item_buoyancy.json}).
 * With the option on, a btcf item in water floats like vanilla only when BTW marks it buoyant, hangs in place when BTW marks
 * it neutral and sinks otherwise. With the option off every item behaves like vanilla. Vanilla items always keep vanilla
 * behaviour: BTW's buoyancy of vanilla blocks and items was not extracted (unknown). The sink and hover speeds are inferred.
 */
public final class ItemBuoyancy {
    private ItemBuoyancy() {}

    public enum Kind { BUOYANT, NEUTRAL, SINKS }

    /** Slowest downward speed (blocks per tick) a non-buoyant item has in water (inferred). */
    public static final double SINK_SPEED = -0.04;

    private static Set<String> buoyant;
    private static Set<String> neutral;

    private static synchronized void load() {
        if (buoyant != null) return;
        Set<String> b = new HashSet<>();
        Set<String> n = new HashSet<>();
        try (InputStream in = ItemBuoyancy.class.getResourceAsStream("/btcf_data/item_buoyancy.json")) {
            if (in == null) throw new IllegalStateException("btcf_data/item_buoyancy.json missing");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            root.getAsJsonArray("buoyant").forEach(e -> b.add(e.getAsString()));
            root.getAsJsonArray("neutral").forEach(e -> n.add(e.getAsString()));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        neutral = n;
        buoyant = b;
    }

    /** BTW buoyancy of a btcf item by registry path; null for other namespaces (vanilla behaviour). */
    public static Kind of(ResourceLocation key) {
        if (key == null || !BtcfInfo.MOD_ID.equals(key.getNamespace())) return null;
        load();
        if (buoyant.contains(key.getPath())) return Kind.BUOYANT;
        if (neutral.contains(key.getPath())) return Kind.NEUTRAL;
        return Kind.SINKS;
    }

    /** Vertical speed after a tick in water; {@code kind} null or BUOYANT leave the vanilla value. */
    public static double verticalSpeed(Kind kind, double vy) {
        if (kind == Kind.SINKS) return Math.min(vy, SINK_SPEED);
        if (kind == Kind.NEUTRAL) return Math.min(vy, 0.0);
        return vy;
    }

    /** Called at the end of an item entity's server tick. */
    public static void afterTick(ItemEntity e) {
        if (!BtcfConfig.hardcoreBuoy() || !e.isInWater() || SpecialItemEntities.isFloating(e)) return;
        Kind kind = of(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()));
        if (kind == null || kind == Kind.BUOYANT) return;
        Vec3 v = e.getDeltaMovement();
        double vy = verticalSpeed(kind, v.y);
        if (vy != v.y) e.setDeltaMovement(v.x, vy, v.z);
    }
}
