package io.github.neworangecatfish.oat.meter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.base.Samples;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import org.lwjgl.glfw.GLFW;

/**
 * The on-screen meter. F8 shows or hides it; Shift+F8 records one minute into {@code oat-reports/} in the game folder, a
 * text file that can be sent along with a lag report. It measures nothing while it is hidden and not recording.
 */
public final class ClientMeter {
    private static final KeyMapping KEY = new KeyMapping("key.oat.meter", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.oat");
    private static final ClientMeter INSTANCE = new ClientMeter();
    private static final long RECORD_NANOS = 60_000_000_000L;
    private static final String[] PART_NAMES = {"finding visible chunks", "rebuilding chunks", "drawing terrain", "drawing entities"};

    private final Samples frames = new Samples(600);
    private final Samples recorded = new Samples(30_000);
    private final Samples clientTicks = new Samples(200);
    private final Samples[] parts = {new Samples(600), new Samples(600), new Samples(600), new Samples(600)};
    private boolean shown;
    private long lastFrame;
    private long tickStart;
    private long recordUntil;
    private final List<String> record = new ArrayList<>();
    private List<String> lines = List.of();
    private long nextLines;
    private long lastBytes;
    private long lastBytesAt;
    private double allocatedMbPerSecond;
    private long[] lastGarbage = ServerMeter.garbage();

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(KEY));
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    /** For the measuring run's screen check: shows the meter and records, as F8 and Shift+F8 would. */
    public static void showAndRecord() {
        INSTANCE.shown = true;
        INSTANCE.startRecording();
    }

    private boolean measuring() {
        return shown || recordUntil != 0;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tickStart = System.nanoTime();
            while (KEY.consumeClick()) {
                if (Screen.hasShiftDown()) {
                    startRecording();
                } else {
                    shown = !shown;
                    lastFrame = 0;
                }
            }
        } else if (measuring() && tickStart != 0) {
            clientTicks.add(System.nanoTime() - tickStart);
        }
    }

    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !measuring()) {
            return;
        }
        long now = System.nanoTime();
        if (lastFrame != 0) {
            frames.add(now - lastFrame);
            if (recordUntil != 0) {
                recorded.add(now - lastFrame);
            }
        }
        lastFrame = now;
        for (int i = 0; i < parts.length; i++) {
            parts[i].add(FrameParts.take(i));
        }
        if (now >= nextLines) {
            nextLines = now + 1_000_000_000L;
            lines = describe(now);
            if (recordUntil != 0) {
                record.add("--- " + record.size() / (lines.size() + 1));
                record.addAll(lines);
                if (now >= recordUntil) {
                    finishRecording();
                }
            }
        }
    }

    @SubscribeEvent
    public void onDraw(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown || mc.options.renderDebug) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int y = 4;
        for (String line : lines) {
            g.fill(2, y - 1, 6 + mc.font.width(line), y + 9, 0x90000000);
            g.drawString(mc.font, line, 4, y, 0xFFFFFF, false);
            y += 10;
        }
    }

    private List<String> describe(long now) {
        Minecraft mc = Minecraft.getInstance();
        List<String> out = new ArrayList<>();
        Samples.Summary f = frames.summary();
        out.add(String.format(Locale.ROOT, "OAT  %.0f fps, slowest 1%% %.0f fps", fps(f.avg()), fps(f.p99())));
        out.add("Frame: " + f.millis());
        for (int i = 0; i < parts.length; i++) {
            out.add(String.format(Locale.ROOT, "  %s: %.2f ms", PART_NAMES[i], parts[i].summary().avg() / 1e6));
        }
        out.add("Game tick (your side): " + clientTicks.summary().millis());
        out.add(mc.getSingleplayerServer() == null ? "Server tick: not measured on another computer's world"
                : "Server tick: " + ServerMeter.INSTANCE.ticks.summary().millis());
        long bytes = ServerMeter.threadBytes();
        if (lastBytesAt != 0) {
            allocatedMbPerSecond = (bytes - lastBytes) / 1048576.0 / ((now - lastBytesAt) / 1e9);
        }
        lastBytes = bytes;
        lastBytesAt = now;
        long[] gc = ServerMeter.garbage();
        out.add(String.format(Locale.ROOT, "Memory %d of %d MB, drawing makes %.0f MB/s", ServerMeter.heapUsedMb(),
                Runtime.getRuntime().maxMemory() >> 20, allocatedMbPerSecond));
        out.add("Memory clean-ups last second: " + (gc[0] - lastGarbage[0]) + ", " + (gc[1] - lastGarbage[1]) + " ms");
        lastGarbage = gc;
        if (mc.level != null) {
            out.add(mc.levelRenderer.getChunkStatistics());
            out.add(mc.levelRenderer.getEntityStatistics());
        }
        return out;
    }

    private static double fps(double frameNanos) {
        return frameNanos <= 0 ? 0 : 1e9 / frameNanos;
    }

    private void startRecording() {
        frames.clear();
        recorded.clear();
        record.clear();
        lastFrame = 0;
        lastBytesAt = 0;
        recordUntil = System.nanoTime() + RECORD_NANOS;
        nextLines = System.nanoTime() + 1_000_000_000L;
        message("OAT: recording for one minute. Play as usual.");
    }

    private void finishRecording() {
        Minecraft mc = Minecraft.getInstance();
        recordUntil = 0;
        List<String> text = new ArrayList<>();
        text.add("OAT report " + ModList.get().getModContainerById("oat").map(c -> c.getModInfo().getVersion().toString()).orElse("?"));
        text.add("Java " + System.getProperty("java.version") + ", processors " + Runtime.getRuntime().availableProcessors()
                + ", graphics " + GlUtil.getRenderer());
        text.add("View distance " + mc.options.renderDistance().get() + ", simulation distance " + mc.options.simulationDistance().get()
                + ", window " + mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight());
        text.add("Mods " + ModList.get().size() + ": " + ModList.get().getMods().stream().map(i -> i.getModId()).sorted().toList());
        OatSwitches.get().keys().forEach(k -> text.add(k + "=" + OatSwitches.get().enabled(k)));
        Samples.Summary whole = recorded.summary();
        text.add(String.format(Locale.ROOT, "Whole minute: %.0f fps, slowest 1%% %.0f fps, frame %s", fps(whole.avg()), fps(whole.p99()),
                whole.millis()));
        text.add("Second by second:");
        text.addAll(record);
        record.clear();
        String name = "oat-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)) + ".txt";
        try {
            Path dir = mc.gameDirectory.toPath().resolve("oat-reports");
            Files.createDirectories(dir);
            Files.write(dir.resolve(name), text, StandardCharsets.UTF_8);
            message("OAT: saved oat-reports/" + name + " in the game folder.");
        } catch (IOException e) {
            message("OAT: could not save the report: " + e.getMessage());
        }
    }

    private static void message(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(text), false);
        }
    }
}
