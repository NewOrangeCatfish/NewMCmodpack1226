package btcfshots;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Two-client commands for {@link ClientShots} (tools/client_shots/multiplayer.sh). NOT part of the mod.
 * Host: lan <port> | srv <command> | server | gaps (longest server tick, and longest time between two tick starts, since the last call)
 * Guest: join <port>
 * Both: see | ents <radius> | block <x> <y> <z> | screen | state | sounds <on|off> | attack <entity type> | interact <entity type> | slotclick <index> [button] [type]
 */
@Mod.EventBusSubscriber(modid = "btcf", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MultiplayerShots {
    private MultiplayerShots() {}

    private static boolean sounds;
    private static volatile long lastStart;
    private static volatile long worstBetween;
    private static volatile long worstTick;

    @SubscribeEvent
    public static void serverTick(net.minecraftforge.event.TickEvent.ServerTickEvent e) {
        long now = System.nanoTime();
        watch(Thread.currentThread());
        if (e.phase == net.minecraftforge.event.TickEvent.Phase.START) {
            if (lastStart != 0) {
                worstBetween = Math.max(worstBetween, now - lastStart);
            }
            lastStart = now;
        } else {
            worstTick = Math.max(worstTick, now - lastStart);
        }
    }

    private static long deathScreenSince;
    private static volatile Thread watched;

    /** Prints where the server thread is, once, each time it has not started a tick for a second. */
    private static void watch(Thread server) {
        if (watched == server) {
            return;
        }
        watched = server;
        Thread dog = new Thread(() -> {
            long told = 0;
            while (server.isAlive()) {
                long last = lastStart;
                if (last != 0 && told != last && System.nanoTime() - last > 1_000_000_000L) {
                    told = last;
                    StringBuilder b = new StringBuilder("stall");
                    int n = 0;
                    for (StackTraceElement at : server.getStackTrace()) {
                        String line = at.getClassName().replaceAll("^.*\\.", "") + "." + at.getMethodName() + ":" + at.getLineNumber();
                        if (n++ < 6 || at.getClassName().contains("btcf") || at.getMethodName().contains("respawn")
                                || at.getMethodName().contains("teleport")) {
                            b.append(" < ").append(line);
                        }
                    }
                    out(b.toString());
                }
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ex) {
                    return;
                }
            }
        }, "shots-watchdog");
        dog.setDaemon(true);
        dog.start();
    }

    /** Says how long each stay on the death screen lasted. */
    @SubscribeEvent
    public static void clientTick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END) {
            return;
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen) {
            if (deathScreenSince == 0) {
                deathScreenSince = System.nanoTime();
            }
        } else if (deathScreenSince != 0 && mc.player != null && !mc.player.isDeadOrDying()) {
            out("death screen lasted " + (System.nanoTime() - deathScreenSince) / 100_000_000 / 10.0 + "s");
            deathScreenSince = 0;
        }
    }

    @SubscribeEvent
    public static void respawned(net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            out("respawned " + p.getScoreboardName() + " at " + p.blockPosition().toShortString() + " tick=" + p.getServer().getTickCount());
        }
    }

    static boolean run(Minecraft mc, String command, String arg) {
        String[] a = arg.split(" ");
        switch (command) {
            case "lan" -> {
                var server = mc.getSingleplayerServer();
                // offline test accounts: a real LAN world checks the Mojang session, which the dev client has not got
                server.setUsesAuthentication(false);
                out("lan " + server.publishServer(GameType.SURVIVAL, true, Integer.parseInt(a[0])));
            }
            case "join" -> ConnectScreen.startConnecting(new TitleScreen(), mc, new ServerAddress("localhost", Integer.parseInt(a[0])),
                    new ServerData("lan", "localhost:" + a[0], true), false);
            case "srv" -> {
                var server = mc.getSingleplayerServer();
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), arg));
            }
            case "server" -> {
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    out("server players=" + server.getPlayerList().getPlayerCount() + " tickMs=" + server.getAverageTickTime());
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                        out("server player " + p.getScoreboardName() + " " + p.level().dimension().location() + " " + p.blockPosition().toShortString()
                                + " health=" + p.getHealth() + " food=" + p.getFoodData().getFoodLevel() + " mode=" + p.gameMode.getGameModeForPlayer()
                                + " sleeping=" + p.isSleeping() + " dead=" + p.isDeadOrDying());
                    }
                    for (ServerLevel level : server.getAllLevels()) {
                        int monsters = 0;
                        for (Entity e : level.getAllEntities()) {
                            if (e.getType().getCategory() == MobCategory.MONSTER) {
                                monsters++;
                            }
                        }
                        if (monsters > 0 || !level.players().isEmpty()) {
                            var spawn = level.getChunkSource().getLastSpawnState();
                            out("server level " + level.dimension().location() + " dayTime=" + level.getDayTime() + " monsters=" + monsters
                                    + " counted=" + (spawn == null ? "?" : spawn.getMobCategoryCounts().getInt(MobCategory.MONSTER))
                                    + " spawnChunks=" + (spawn == null ? "?" : spawn.getSpawnableChunkCount())
                                    + " cap=" + MobCategory.MONSTER.getMaxInstancesPerChunk());
                        }
                    }
                });
            }
            case "gaps" -> {
                out("gaps between=" + worstBetween / 1_000_000 + "ms tick=" + worstTick / 1_000_000 + "ms");
                worstBetween = 0;
                worstTick = 0;
            }
            case "see" -> {
                for (AbstractClientPlayer p : mc.level.players()) {
                    out("see " + (p == mc.player ? "self " : "other ") + p.getScoreboardName() + " " + p.blockPosition().toShortString()
                            + " pose=" + p.getPose() + " sleeping=" + p.isSleeping() + " health=" + p.getHealth() + " dead=" + p.isDeadOrDying()
                            + " hand=" + p.getMainHandItem() + " fat=" + io.github.neworangecatfish.btcf.client.ClientFat.level(p.getId())
                            + " riding=" + (p.getVehicle() == null ? "-" : p.getVehicle().getType().toShortString()));
                }
            }
            case "ents" -> {
                double r = Double.parseDouble(a[0]);
                Map<String, Integer> counts = new TreeMap<>();
                AABB box = mc.player.getBoundingBox().inflate(r);
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (e != mc.player && box.intersects(e.getBoundingBox())) {
                        counts.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
                    }
                }
                out("ents " + counts);
            }
            case "block" -> {
                BlockPos pos = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
                BlockEntity be = mc.level.getBlockEntity(pos);
                out("block " + arg + " " + mc.level.getBlockState(pos) + (be == null ? "" : " data=" + be.saveWithoutMetadata()));
            }
            case "screen" -> {
                StringBuilder s = new StringBuilder("screen " + (mc.screen == null ? "none" : mc.screen.getClass().getName()));
                if (mc.screen instanceof DisconnectedScreen d) {
                    for (var f : DisconnectedScreen.class.getDeclaredFields()) {
                        if (f.getType() == net.minecraft.network.chat.Component.class) {
                            try {
                                f.setAccessible(true);
                                s.append(" reason=").append(((net.minecraft.network.chat.Component) f.get(d)).getString());
                            } catch (ReflectiveOperationException e) {
                                s.append(" ").append(e);
                            }
                        }
                    }
                }
                if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c) {
                    for (Slot slot : c.getMenu().slots) {
                        if (slot.hasItem() && slot.container != mc.player.getInventory()) {
                            s.append(" [").append(slot.index).append(' ').append(slot.getItem()).append(']');
                        }
                    }
                }
                out(s.toString());
            }
            case "state" -> {
                var d = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(mc.player);
                var mode = io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.client();
                out("state dayTime=" + mc.level.getDayTime() + " dim=" + mc.level.dimension().location()
                        + " levels=" + (d == null ? "?" : java.util.Arrays.toString(d.levels))
                        + " ownFood=" + io.github.neworangecatfish.btcf.client.ClientFat.ownFood()
                        + " food=" + mc.player.getFoodData().getFoodLevel() + " health=" + mc.player.getHealth()
                        + " mode=" + mode);
                out("state fear=" + io.github.neworangecatfish.btcf.client.ClientFear.fear() + " camera=" + mc.options.getCameraType()
                        + " riders=" + mc.player.getPassengers().stream().map(e -> e.getType().toShortString()).toList()
                        + " eclipse=" + io.github.neworangecatfish.btcf.nightmare.client.NightmareSky.eclipseSaid());
            }
            case "sounds" -> sounds = arg.equals("on");
            case "attack", "interact" -> {
                Entity best = null;
                for (Entity e : mc.level.entitiesForRendering()) {
                    String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
                    if (e != mc.player && id.equals(a[0]) && e.isAlive() && (best == null || e.distanceTo(mc.player) < best.distanceTo(mc.player))) {
                        best = e;
                    }
                }
                if (best == null) {
                    out(command + " nothing of type " + a[0]);
                } else {
                    if (command.equals("attack")) {
                        mc.gameMode.attack(mc.player, best);
                        mc.player.swing(InteractionHand.MAIN_HAND);
                    } else {
                        mc.gameMode.interact(mc.player, best, InteractionHand.MAIN_HAND);
                    }
                    out(command + " " + a[0] + " at " + best.blockPosition().toShortString() + " distance=" + best.distanceTo(mc.player));
                }
            }
            case "slotclick" -> mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, Integer.parseInt(a[0]),
                    a.length > 1 ? Integer.parseInt(a[1]) : 0,
                    net.minecraft.world.inventory.ClickType.valueOf(a.length > 2 ? a[2] : "PICKUP"), mc.player);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** What this client is told to play, by the server or by its own world. */
    @SubscribeEvent
    public static void sound(PlayLevelSoundEvent.AtPosition e) {
        if (sounds && e.getLevel().isClientSide() && e.getSound() != null) {
            out("sound " + e.getSound().value().getLocation() + " " + BlockPos.containing(e.getPosition()).toShortString());
        }
    }

    private static void out(String s) {
        System.out.println("SHOTS " + s);
    }
}
