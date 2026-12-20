package io.github.neworangecatfish.btcf.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client side of the BTW style advancement screen (the layout itself is {@code advancement/AdvancementLayout}, server side).
 * <ul>
 *   <li>Which tabs show: only this mod's five, unless the client config {@code advancements-btw-tabs-only} is off.
 *       Vanilla's five tabs and Ice and Fire's tab are hidden (BTW has no such tabs).</li>
 *   <li>In what order: Getting Started, The Iron Age, Automation, End Game, Extras. The server sends roots in hash order,
 *       so the order is fixed here (data: {@code assets/btcf/advancement_links.json}, key {@code order}).</li>
 *   <li>Extra lines: vanilla draws one line per node (to its tree parent). BTW draws a line for every prerequisite, so the
 *       other prerequisites of a node are listed in the same file, key {@code links}.</li>
 * </ul>
 * Used by {@code mixin/AdvancementsScreenMixin}, {@code AdvancementTabMixin} and {@code AdvancementWidgetMixin}. Drawing is not
 * run headless (needs a playtest); the data and the pure functions are tested.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AdvancementTabs {
    private AdvancementTabs() {}

    private static final Logger LOG = LoggerFactory.getLogger("btcf/advancement-tabs");
    public static final ResourceLocation FILE = new ResourceLocation(BtcfInfo.MOD_ID, "advancement_links.json");

    /** Parsed file: tab names in screen order, and node id to the ids of its extra prerequisites. */
    public record Data(List<String> order, Map<ResourceLocation, List<ResourceLocation>> links) {
        public static final Data EMPTY = new Data(List.of(), Map.of());
    }

    private static volatile Data data;

    public static Data parse(Reader in) {
        JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
        List<String> order = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("order")) {
            order.add(e.getAsString());
        }
        Map<ResourceLocation, List<ResourceLocation>> links = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("links").entrySet()) {
            List<ResourceLocation> to = new ArrayList<>();
            for (JsonElement t : (JsonArray) e.getValue()) {
                to.add(new ResourceLocation(t.getAsString()));
            }
            links.put(new ResourceLocation(e.getKey()), List.copyOf(to));
        }
        return new Data(List.copyOf(order), Map.copyOf(links));
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) AdvancementTabs::reload);
    }

    private static void reload(ResourceManager resources) {
        var file = resources.getResource(FILE);
        if (file.isEmpty()) {
            LOG.warn("{} not found, advancement screen stays vanilla", FILE);
            data = Data.EMPTY;
            return;
        }
        try (Reader r = file.get().openAsReader()) {
            data = parse(r);
        } catch (Exception e) {
            LOG.error("could not read {}: {}", FILE, e.toString());
            data = Data.EMPTY;
        }
    }

    private static Data data() {
        Data d = data;
        if (d == null) {
            reload(net.minecraft.client.Minecraft.getInstance().getResourceManager());
            d = data;
        }
        return d;
    }

    /** Is this tab root listed on the screen? */
    public static boolean shown(Advancement root) {
        return !BtcfConfig.advancementsBtwTabsOnly() || isOurs(root);
    }

    public static boolean isOurs(Advancement root) {
        return root.getId().getNamespace().equals(BtcfInfo.MOD_ID);
    }

    /** Screen position of a tab (0 = leftmost) or -1 when it is not one of ours (vanilla appends those). */
    public static int tabIndex(Advancement root) {
        if (!isOurs(root)) {
            return -1;
        }
        String path = root.getId().getPath();
        return data().order().indexOf(path.substring(0, Math.max(0, path.indexOf('/'))));
    }

    /** How many tab slots our own tabs take (other tabs, when shown, are placed after them). */
    public static int ownTabCount() {
        return data().order().size();
    }

    /** Extra prerequisites to draw lines from; empty for nodes that have none. */
    public static List<ResourceLocation> extraLinks(ResourceLocation id) {
        return data().links().getOrDefault(id, List.of());
    }

    /** Our tab root is a hidden helper node: lines to it are not drawn. */
    public static boolean isHiddenRoot(Advancement adv) {
        return adv.getParent() == null && isOurs(adv) && adv.getDisplay() != null && adv.getDisplay().isHidden();
    }
}
