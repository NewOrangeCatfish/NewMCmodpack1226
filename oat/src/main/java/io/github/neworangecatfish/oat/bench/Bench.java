package io.github.neworangecatfish.oat.bench;

import java.lang.management.ManagementFactory;

import io.github.neworangecatfish.oat.meter.ClientMeter;
import io.github.neworangecatfish.oat.meter.ServerMeter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

/**
 * The measuring run, used by oat/tools/bench.py. It does nothing unless the game was started with
 * {@code -Doat.bench=<scenario>}: then it makes a new world from the title screen, sets the scene, warms up, measures,
 * writes a report and closes the game. Never set that property for normal play. With {@code -Doat.bench.look=true} the
 * world is drawn, the meter is switched on as F8 would, and one screenshot is saved before closing.
 */
public final class Bench {
    private static int titleTicks;
    private static boolean started;

    private Bench() {}

    public static void register() {
        String scenario = System.getProperty("oat.bench");
        if (scenario == null || scenario.isBlank()) {
            return;
        }
        ServerRun run = new ServerRun(Scenario.of(scenario));
        MinecraftForge.EVENT_BUS.register(run);
        MinecraftForge.EVENT_BUS.register(new Client(run));
    }

    private static final class Client {
        private final ServerRun run;
        private final boolean look = Boolean.getBoolean("oat.bench.look");
        private int worldTicks;

        Client(ServerRun run) {
            this.run = run;
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (run.done()) {
                if (look && mc.level != null) {
                    Screenshot.grab(mc.gameDirectory, "oat-meter.png", mc.getMainRenderTarget(), m -> {});
                }
                mc.stop();
                return;
            }
            if (!started) {
                titleTicks = mc.screen instanceof TitleScreen && mc.getOverlay() == null ? titleTicks + 1 : 0;
                if (titleTicks == 1) {
                    run.titleSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000.0;
                } else if (titleTicks == 100) {
                    System.gc();
                    run.titleHeapMb = ServerMeter.heapUsedMb();
                    started = true;
                    makeWorld(mc, run.scenario);
                }
                return;
            }
            // Nothing may pause the world or wait for a click: death screens, a mod's welcome book, the pause menu.
            if (mc.level != null) {
                mc.noRender = !look;
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                if (look && mc.player != null && ++worldTicks == 100) {
                    ClientMeter.showAndRecord();
                }
            }
        }

        private static void makeWorld(Minecraft mc, Scenario scenario) {
            LogManager.getLogger("oat").info("bench: making a {} world for scenario {}", scenario.flat() ? "flat" : "normal", scenario.name());
            LevelSettings settings = new LevelSettings("oat-bench", GameType.SURVIVAL, false, Difficulty.HARD, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
            WorldOptions options = new WorldOptions(1226L, !scenario.flat(), false);
            mc.createWorldOpenFlows().createFreshLevel("oat-bench", settings, options, access -> scenario.flat()
                    ? access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                    : WorldPresets.createNormalWorldDimensions(access));
        }
    }
}
