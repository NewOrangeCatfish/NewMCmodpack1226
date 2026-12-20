package io.github.neworangecatfish.btcf.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.IOException;
import java.io.Reader;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Puts the advancement nodes where Better Than Wolves put its achievements, and shows the whole tab at once like BTW does.
 * <ul>
 *   <li>Vanilla lays every tab out with an automatic tree ({@code TreeNodePosition}) and ignores any x or y in the JSON.
 *       {@code mixin/ServerAdvancementManagerMixin} calls {@link #applyPositions} right after that run, with the table in
 *       {@code data/btcf/advancement_layout.json} (written by {@code tools/gen_advancement_layout.py}).</li>
 *   <li>Vanilla shows a node only when it is within two steps of a finished one. {@code mixin/AdvancementVisibilityMixin}
 *       calls {@link #showTree} for tabs of this mod: every node is shown (greyed until earned), except hidden (secret)
 *       nodes, which appear when they or a node below them is done.</li>
 * </ul>
 * Pure data code, no client classes.
 */
public final class AdvancementLayout {
    private AdvancementLayout() {}

    private static final Logger LOG = LoggerFactory.getLogger("btcf/advancement-layout");
    public static final ResourceLocation FILE = new ResourceLocation(BtcfInfo.MOD_ID, "advancement_layout.json");

    /** True for the tabs this mod owns (root in namespace {@code btcf}); Nightmare nodes hang under those roots. */
    public static boolean isBtcfTree(Advancement any) {
        return any.getRoot().getId().getNamespace().equals(BtcfInfo.MOD_ID);
    }

    /** Parses {@code {"positions": {"btcf:tab/id": [x, y], ...}}}. */
    public static Map<ResourceLocation, float[]> parse(Reader in) {
        Map<ResourceLocation, float[]> out = new HashMap<>();
        JsonObject positions = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("positions");
        for (Map.Entry<String, JsonElement> e : positions.entrySet()) {
            var a = e.getValue().getAsJsonArray();
            out.put(new ResourceLocation(e.getKey()), new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat()});
        }
        return out;
    }

    /** Sets the position of every advancement that has an entry; returns how many were moved. */
    public static int applyPositions(Collection<Advancement> all, Map<ResourceLocation, float[]> positions) {
        int moved = 0;
        for (Advancement a : all) {
            DisplayInfo d = a.getDisplay();
            float[] p = positions.get(a.getId());
            if (d != null && p != null) {
                d.setLocation(p[0], p[1]);
                moved++;
            }
        }
        return moved;
    }

    /** Reads the layout file from the loaded resources and applies it. Missing or broken file: vanilla's layout stays. */
    public static int load(ResourceManager resources, Collection<Advancement> all) {
        var file = resources.getResource(FILE);
        if (file.isEmpty()) {
            LOG.warn("{} not found, advancement tabs keep the automatic layout", FILE);
            return 0;
        }
        try (Reader r = file.get().openAsReader()) {
            return applyPositions(all, parse(r));
        } catch (IOException | RuntimeException e) {
            LOG.error("could not read {}: {}", FILE, e.toString());
            return 0;
        }
    }

    /**
     * Visibility for a whole tab: reports every node of the tree below {@code node} to {@code out}. The root is always shown (the
     * client needs it to make the tab). Returns true when the node or something below it is done.
     */
    public static boolean showTree(Advancement node, Predicate<Advancement> done, BiConsumer<Advancement, Boolean> out) {
        boolean doneBelow = done.test(node);
        for (Advancement child : node.getChildren()) {
            doneBelow |= showTree(child, done, out);
        }
        DisplayInfo d = node.getDisplay();
        boolean show = d != null && (node.getParent() == null || !d.isHidden() || doneBelow);
        out.accept(node, show);
        return doneBelow;
    }
}
