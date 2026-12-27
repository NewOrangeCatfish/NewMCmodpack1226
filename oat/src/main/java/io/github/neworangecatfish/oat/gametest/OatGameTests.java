package io.github.neworangecatfish.oat.gametest;

import io.github.neworangecatfish.oat.Oat;
import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.meter.OatCommand;
import io.github.neworangecatfish.oat.meter.ServerMeter;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Tests of the base. Each part adds its own class next to this one, with its own batch names. */
@GameTestHolder(Oat.MOD_ID)
@PrefixGameTestTemplate(false)
public class OatGameTests {
    @GameTest(template = "empty", batch = "oat_base")
    public static void switchesAreLoaded(GameTestHelper h) {
        h.assertTrue(OatSwitches.get().declared("base.meter"), "base.meter is not declared");
        h.assertTrue(OatCommand.switchLines().contains("base.meter: on"), "unexpected switch list " + OatCommand.switchLines());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_base")
    public static void commandsRunForEveryPlayer(GameTestHelper h) {
        var server = h.getLevel().getServer();
        var source = server.createCommandSourceStack().withPermission(0);
        h.assertTrue(server.getCommands().performPrefixedCommand(source, "oat switches") > 0, "/oat switches did nothing");
        h.assertTrue(server.getCommands().performPrefixedCommand(source, "oat tick") > 0, "/oat tick did nothing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oat_base")
    public static void serverTicksAreTimed(GameTestHelper h) {
        h.runAfterDelay(20, () -> {
            var s = ServerMeter.INSTANCE.ticks.summary();
            h.assertTrue(s.count() >= 10 && s.avg() > 0, "no tick times: " + s);
            h.succeed();
        });
    }
}
