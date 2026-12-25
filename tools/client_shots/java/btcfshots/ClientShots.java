package btcfshots;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Screenshot driver for the dev client. NOT part of the mod: it is compiled only when tools/client_shots/run.sh adds this
 * folder to the source set. It reads one command per line from the file in the BTCF_SHOTS environment variable (appended
 * while the game runs), runs them in order and prints "SHOTS done <line>" to the log.
 * Commands: title | world <name> <flat|normal> <seed> | cmd <command without slash> | wait <ticks> | shot <name> |
 * inventory | advancements | pause | close | hud <on|off> | look <yaw> <pitch> | slot <0-8> | use | attack | key <mapping> | quit
 */
@Mod.EventBusSubscriber(modid = "btcf", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientShots {
    private ClientShots() {}

    private static final String FILE = System.getenv("BTCF_SHOTS");
    private static int next;
    private static int wait;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (FILE == null || e.phase != TickEvent.Phase.END) {
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null) {
            return;
        }
        String line;
        try {
            List<String> lines = Files.exists(Path.of(FILE)) ? Files.readAllLines(Path.of(FILE)) : List.of();
            if (next >= lines.size()) {
                return;
            }
            line = lines.get(next).trim();
        } catch (Exception ex) {
            return;
        }
        if (line.isEmpty()) {
            next++;
            return;
        }
        try {
            if (!run(mc, line)) {
                return; // not ready yet, try again next tick
            }
            System.out.println("SHOTS done " + next + " " + line);
        } catch (Throwable t) {
            System.out.println("SHOTS failed " + next + " " + line + " " + t);
            t.printStackTrace();
        }
        next++;
    }

    private static boolean run(Minecraft mc, String line) {
        String[] p = line.split(" ", 2);
        String arg = p.length > 1 ? p[1] : "";
        switch (p[0]) {
            case "title" -> {
                return mc.screen instanceof TitleScreen;
            }
            case "world" -> {
                String[] a = arg.split(" ");
                boolean flat = a[1].equals("flat");
                LevelSettings settings = new LevelSettings(a[0], GameType.CREATIVE, false, Difficulty.NORMAL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT);
                WorldOptions options = new WorldOptions(Long.parseLong(a[2]), !flat, false);
                mc.createWorldOpenFlows().createFreshLevel(a[0], settings, options, access -> flat
                        ? access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                        : WorldPresets.createNormalWorldDimensions(access));
                wait = 20;
            }
            case "ingame" -> {
                return mc.player != null && mc.screen == null;
            }
            case "cmd" -> mc.player.connection.sendCommand(arg);
            case "wait" -> wait = Integer.parseInt(arg);
            case "shot" -> Screenshot.grab(mc.gameDirectory, arg + ".png", mc.getMainRenderTarget(), c -> {});
            case "inventory" -> mc.setScreen(new InventoryScreen(mc.player));
            case "advancements" -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            case "pause" -> mc.setScreen(new PauseScreen(true));
            case "close" -> {
                if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) {
                    mc.player.closeContainer();
                }
                mc.setScreen(null);
            }
            case "hud" -> mc.options.hideGui = arg.equals("off");
            case "look" -> {
                String[] a = arg.split(" ");
                mc.player.setYRot(Float.parseFloat(a[0]));
                mc.player.setXRot(Float.parseFloat(a[1]));
            }
            case "slot" -> mc.player.getInventory().selected = Integer.parseInt(arg);
            case "use" -> {
                if (mc.hitResult instanceof BlockHitResult hit) {
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
                }
            }
            case "key" -> {
                for (KeyMapping k : mc.options.keyMappings) {
                    if (k.getName().equals(arg)) {
                        KeyMapping.click(k.getKey());
                    }
                }
            }
            case "quit" -> mc.stop();
            default -> System.out.println("SHOTS unknown command " + line);
        }
        return true;
    }
}
