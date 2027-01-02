package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW advancement layout and visibility on a real server (mixins applied): positions, whole tab shown, hidden nodes kept hidden. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AdvancementLayoutGameTests {
    private static Advancement adv(MinecraftServer server, String id) {
        return server.getAdvancements().getAdvancement(new ResourceLocation(id));
    }

    /** The server put the nodes where BTW has them, not where vanilla's tree layout would. */
    @GameTest(template = "empty", batch = "advancementLayout")
    public static void nodesSitWhereBtwPutThem(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        float[][] expect = {{19, -3}, {20, -3}, {0, 0}};
        String[] ids = {"btcf:getting_started/find_reeds", "btcf:getting_started/craft_wicker", "btcf:getting_started/find_shaft"};
        for (int i = 0; i < ids.length; i++) {
            var d = adv(server, ids[i]).getDisplay();
            helper.assertTrue(d.getX() == expect[i][0] && d.getY() == expect[i][1],
                    ids[i] + " at " + d.getX() + "," + d.getY() + ", BTW has " + expect[i][0] + "," + expect[i][1]);
        }
        // all Nightmare nodes were placed too (no two nodes of one tab on one cell)
        Map<String, String> cells = new HashMap<>();
        for (Advancement a : server.getAdvancements().getAllAdvancements()) {
            if (a.getDisplay() == null || !a.getId().getNamespace().startsWith(BtcfInfo.MOD_ID) || a.getParent() == null) {
                continue;
            }
            String key = a.getRoot().getId() + "@" + a.getDisplay().getX() + "," + a.getDisplay().getY();
            String old = cells.put(key, a.getId().toString());
            helper.assertTrue(old == null, key + " holds both " + old + " and " + a.getId());
        }
        long own = cells.values().stream().filter(v -> !v.startsWith("btcf_techtree:") && !v.startsWith("btcf_ladder:")).count();
        helper.assertTrue(own == 266, "266 nodes (150 BTW + 116 Nightmare), got " + own);
        helper.succeed();
    }

    /** The whole tab is visible from the start, except hidden (secret) nodes; every tab root is sent. */
    @GameTest(template = "empty", batch = "advancementLayout")
    public static void wholeTabIsVisibleAtStart(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Map<Advancement, Boolean> shown = new HashMap<>();
        for (String tab : new String[] {"getting_started", "iron_age", "automation", "end_game", "extras"}) {
            Advancement root = adv(server, "btcf:" + tab + "/root");
            AdvancementVisibilityEvaluator.evaluateVisibility(root, a -> false, shown::put);
            helper.assertTrue(shown.get(root), tab + " root is sent to the client");
        }
        int visible = 0;
        int hiddenShown = 0;
        int plainHidden = 0;
        for (var e : shown.entrySet()) {
            Advancement a = e.getKey();
            if (a.getParent() == null) {
                continue;
            }
            boolean hidden = a.getDisplay().isHidden();
            if (e.getValue()) {
                visible++;
                if (hidden) {
                    hiddenShown++;
                }
            } else if (!hidden) {
                plainHidden++;
            }
        }
        helper.assertTrue(plainHidden == 0, plainHidden + " ordinary nodes were hidden at the start");
        helper.assertTrue(hiddenShown == 0, hiddenShown + " secret nodes were shown before they were earned");
        helper.assertTrue(visible > 200, "most of the 266 nodes show at the start, got " + visible);
        helper.succeed();
    }
}
