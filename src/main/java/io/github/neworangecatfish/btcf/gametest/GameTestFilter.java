package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.gametest.ForgeGameTestHooks;

/**
 * Dev aid for the headless GameTest run: with the environment variable {@code BTCF_GAMETEST_FILTER} set to a regular
 * expression, only tests whose name (method name) or batch name contains a match are kept, so one flaky test can be run
 * over and over in seconds. Unset (the normal build and CI), nothing happens. The variable is read only when the
 * GameTest server flag is on, so a normal game never looks at it.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GameTestFilter {
    private GameTestFilter() {
    }

    @SubscribeEvent
    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        String filter = System.getenv("BTCF_GAMETEST_FILTER");
        if (filter == null || filter.isBlank() || !ForgeGameTestHooks.isGametestServer()) {
            return;
        }
        ForgeGameTestHooks.registerGametests();
        Pattern p = Pattern.compile(filter.toLowerCase(java.util.Locale.ROOT));
        int before = GameTestRegistry.getAllTestFunctions().size();
        GameTestRegistry.getAllTestFunctions().removeIf(f -> !p.matcher((f.getTestName() + " " + f.getBatchName()).toLowerCase(java.util.Locale.ROOT)).find());
        System.out.println("[btcf-gametest-filter] kept " + GameTestRegistry.getAllTestFunctions().size() + " of " + before + " tests for /" + filter + "/");
    }
}
