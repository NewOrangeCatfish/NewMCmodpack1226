package io.github.neworangecatfish.btcf.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the prerequisite lines vanilla leaves out: a node with two or more prerequisites gets a line to each one (vanilla draws
 * only the line to its tree parent). Same shape and colours as vanilla's own line: a black outline pass, then a white pass.
 * Coordinates are the tab's scroll offset plus the node's pixel position; the widgets are 26 px boxes.
 */
public final class AdvancementLines {
    private AdvancementLines() {}

    /** Draws the extra lines of one tab. {@code widgets} is the tab's widget map; call before the widgets themselves are drawn. */
    public static void draw(GuiGraphics g, Map<Advancement, ? extends BtcfWidgetView> widgets, int scrollX, int scrollY) {
        Map<ResourceLocation, BtcfWidgetView> byId = new HashMap<>();
        for (var e : widgets.entrySet()) {
            byId.put(e.getKey().getId(), e.getValue());
        }
        for (boolean outline : new boolean[] {true, false}) {
            for (var e : widgets.entrySet()) {
                List<ResourceLocation> from = AdvancementTabs.extraLinks(e.getKey().getId());
                BtcfWidgetView to = e.getValue();
                if (from.isEmpty() || !to.btcf$visible()) {
                    continue;
                }
                for (ResourceLocation id : from) {
                    BtcfWidgetView source = byId.get(id);
                    if (source != null && source.btcf$visible()) {
                        line(g, source, to, scrollX, scrollY, outline);
                    }
                }
            }
        }
    }

    private static void line(GuiGraphics g, BtcfWidgetView parent, BtcfWidgetView node, int ox, int oy, boolean outline) {
        int i = ox + parent.btcf$x() + 13;
        int j = ox + parent.btcf$x() + 26 + 4;
        int k = oy + parent.btcf$y() + 13;
        int l = ox + node.btcf$x() + 13;
        int i1 = oy + node.btcf$y() + 13;
        int colour = outline ? -16777216 : -1;
        if (outline) {
            g.hLine(j, i, k - 1, colour);
            g.hLine(j + 1, i, k, colour);
            g.hLine(j, i, k + 1, colour);
            g.hLine(l, j - 1, i1 - 1, colour);
            g.hLine(l, j - 1, i1, colour);
            g.hLine(l, j - 1, i1 + 1, colour);
            g.vLine(j - 1, i1, k, colour);
            g.vLine(j + 1, i1, k, colour);
        } else {
            g.hLine(j, i, k, colour);
            g.hLine(l, j, i1, colour);
            g.vLine(j, i1, k, colour);
        }
    }
}
