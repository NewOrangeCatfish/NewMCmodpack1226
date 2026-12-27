package io.github.neworangecatfish.oat.memory;

import java.lang.management.ManagementFactory;
import java.util.concurrent.CompletableFuture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;

/**
 * A check for the memory part, only with {@code -Doat.memory.reload=N}: reloads the resources N times, as F3+T does, and
 * logs the memory in use after a full clean-up before the first and after each one. On the title screen, or, when a world
 * is open, inside it: then it first builds a row of blocks made from pieces (fences, walls, panes, cables) in front of the
 * player and saves a screenshot before and after. Never set that property for normal play.
 */
@Mod.EventBusSubscriber(modid = "oat", value = Dist.CLIENT)
public final class ReloadCheck {
    private static final int TIMES = Integer.getInteger("oat.memory.reload", 0);
    private static final String[] SHOW = {"oak_fence", "cobblestone_wall", "glass_pane", "iron_bars", "nether_brick_fence",
            "brick_wall", "redstone_wire", "btcf:brick_wall", "btcf:grate_pane", "btcf:slats_pane", "btcf:white_stone_wall",
            "mekanism:basic_universal_cable", "mekanism:basic_mechanical_pipe", "mekanism:basic_pressurized_tube",
            "mushroom_stem"};

    private static int waited;
    private static int done;
    private static boolean built;
    private static CompletableFuture<Void> running;

    private ReloadCheck() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (TIMES <= 0 || done > TIMES || event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean world = mc.level != null && mc.player != null;
        boolean title = !world && mc.screen instanceof TitleScreen && !Boolean.getBoolean("oat.memory.reload.world");
        if (!world && !title || mc.getOverlay() != null || running != null && !running.isDone()) {
            waited = 0;
            return;
        }
        if (world && built) {
            mc.player.setXRot(28); // look down at the blocks
            mc.options.hideGui = true; // no meter or hand in front of them
        }
        waited++;
        if (world && !built && waited == 200) {
            build(mc);
            built = true;
        }
        if (waited < (world ? 500 : 200)) {
            return;
        }
        waited = 0;
        System.gc();
        long used = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed() / 1_000_000;
        LogManager.getLogger("oat").info("reload check: {} after {} reloads, {} MB", world ? "world" : "title", done, used);
        if (world) {
            Screenshot.grab(mc.gameDirectory, "reload-" + done + ".png", mc.getMainRenderTarget(), m -> {});
        }
        if (done++ < TIMES) {
            running = mc.reloadResourcePacks();
        } else {
            LogManager.getLogger("oat").info("reload check: done");
        }
    }

    private static void build(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        BlockPos at = mc.player.blockPosition();
        server.execute(() -> {
            run(server, "gamemode creative @a");
            run(server, "time set noon");
            run(server, "gamerule doMobSpawning false");
            run(server, "weather clear");
            run(server, "kill @e[type=!minecraft:player]");
            // the player looks south (towards rising z)
            int x = at.getX(), y = at.getY(), z = at.getZ();
            run(server, fill(x - 9, y - 1, z - 1, x + 9, y - 1, z + 14, "smooth_stone"));
            run(server, fill(x - 9, y, z - 1, x + 9, y + 6, z + 14, "air"));
            for (int i = 0; i < SHOW.length; i++) {
                // three rows, each block three times in an L so that its pieces connect
                int col = x + 6 - (i % 5) * 3, row = z + 4 + (i / 5) * 3;
                run(server, "setblock " + col + " " + y + " " + row + " " + SHOW[i]);
                run(server, "setblock " + (col + 1) + " " + y + " " + row + " " + SHOW[i]);
                run(server, "setblock " + col + " " + y + " " + (row + 1) + " " + SHOW[i]);
            }
        });
    }

    private static String fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        return "fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " " + block;
    }

    private static void run(IntegratedServer server, String command) {
        if (server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command) == 0) {
            LogManager.getLogger("oat").info("reload check: command did nothing: {}", command);
        }
    }
}
