package btcfshots;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Screenshot driver for the dev client. NOT part of the mod: it is compiled only when tools/client_shots/run.sh adds this
 * folder to the source set. It reads one command per line from the file in the BTCF_SHOTS environment variable (appended
 * while the game runs), runs them in order and prints "SHOTS done <line>" to the log.
 * Commands: title | world <name> <flat|normal> <seed> | cmd <command without slash> | wait <ticks> | shot <name> | tentacle <tick> |
 * bars (the boss bars this client holds) | inventory | advancements | pause | close | hud <on|off> | food <points> <saturation> | hold <mapping> <on|off> | pos <label> | bodyturn <degrees>|off | fov <30-110> | look <yaw> <pitch> | slot <0-8> | use | openat <x> <y> <z> [face] | useitem | camera <CameraType> | key <mapping> | netherreached | leave | worlds | open <world> | quit
 * sounds <on|off> (logs every sound the client is told to play) | lookent <type> | useent <type> | hitent <type> | turn <dx> <dy> (turns the player and logs it) | mouse <dx> <dy> (the same through the mouse handler, so mouse mixins act) | track <type> <ticks> (logs the drawn position each tick) | ents <type> (logs position and size) | screen (logs the open screen and its container slots) | clickslot <slot> [button] [pickup|quick_move] (clicks a slot of the open container) | trial <log|bot|surface> ... (the End fight, see TrialShots)
 */
@Mod.EventBusSubscriber(modid = "btcf", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientShots {
    private ClientShots() {}

    private static final String FILE = System.getenv("BTCF_SHOTS");
    private static int next;
    private static int deadTicks;
    private static int wait;
    private static Float turn;
    private static boolean sounds;
    private static String track;
    private static int trackTicks;

    @SubscribeEvent
    public static void sound(net.minecraftforge.client.event.sound.PlaySoundEvent e) {
        if (sounds && e.getSound() != null) {
            var at = e.getSound();
            System.out.println("SHOTS sound " + e.getName() + String.format(java.util.Locale.ROOT, " %.1f %.1f %.1f", at.getX(), at.getY(), at.getZ()));
        }
    }

    private static net.minecraft.world.entity.Entity nearest(Minecraft mc, String type) {
        net.minecraft.world.entity.Entity best = null;
        for (var e : mc.level.entitiesForRendering()) {
            if (e != mc.player && e.getType().toShortString().equals(type) && (best == null || e.distanceToSqr(mc.player) < best.distanceToSqr(mc.player))) {
                best = e;
            }
        }
        if (best == null) {
            System.out.println("SHOTS no entity " + type);
        }
        return best;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (FILE == null || e.phase != TickEvent.Phase.END) {
            return;
        }
        var self = Minecraft.getInstance().player;
        if (trackTicks > 0 && self != null) {
            trackTicks--;
            var t = nearest(Minecraft.getInstance(), track);
            if (t != null) {
                System.out.println("SHOTS track " + track + String.format(java.util.Locale.ROOT, " %.3f %.3f %.3f player %.3f ground=%b", t.getX(), t.getY(), t.getZ(), self.getY(), self.onGround()));
            }
        }
        if (turn != null && self != null) {
            float yaw = self.getYRot() + turn;
            self.yBodyRot = yaw;
            self.yBodyRotO = yaw;
            self.yHeadRot = yaw;
            self.yHeadRotO = yaw;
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
                // a reopened flat world first warns about experimental settings: press Proceed
                if (mc.screen != null && mc.player == null) {
                    for (net.minecraft.client.gui.components.events.GuiEventListener child : mc.screen.children()) {
                        if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Proceed")) {
                            b.onPress();
                            break;
                        }
                    }
                }
                // a world saved with a dead player opens on the death screen: respawn, then wait for the screen to go. Counted here:
                // a dead player who has just joined may never be ticked, so their own tick count can stand still for good
                if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null && ++deadTicks % 40 == 20) {
                    mc.player.respawn();
                }
                return mc.player != null && mc.screen == null;
            }
            case "cmd" -> mc.player.connection.sendCommand(arg);
            case "wait" -> wait = Integer.parseInt(arg);
            case "bars" -> {
                try {
                    var overlay = mc.gui.getBossOverlay();
                    StringBuilder b = new StringBuilder();
                    for (var f : net.minecraft.client.gui.components.BossHealthOverlay.class.getDeclaredFields()) {
                        if (java.util.Map.class.isAssignableFrom(f.getType())) {
                            f.setAccessible(true);
                            for (Object v : ((java.util.Map<?, ?>) f.get(overlay)).values()) {
                                var ev = (net.minecraft.client.gui.components.LerpingBossEvent) v;
                                b.append(" [").append(ev.getName().getString()).append(' ').append(ev.getColor()).append(' ').append(ev.getProgress()).append(']');
                            }
                        }
                    }
                    System.out.println("SHOTS bars:" + b);
                } catch (ReflectiveOperationException ex) {
                    System.out.println("SHOTS bars " + ex);
                }
            }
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
            case "openat" -> {
                String[] a = arg.split(" ");
                BlockPos pos = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
                Direction face = a.length > 3 ? Direction.byName(a[3]) : Direction.UP;
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false));
            }
            case "occludes" -> {
                // which of these blocks hide the faces behind them (a block with holes must not)
                for (String id : arg.split(" ")) {
                    var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(id));
                    System.out.println("SHOTS occludes " + id + " " + block.defaultBlockState().canOcclude());
                }
            }
            case "useitem" -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            case "camera" -> mc.options.setCameraType(CameraType.valueOf(arg));
            case "key" -> {
                for (KeyMapping k : mc.options.keyMappings) {
                    if (k.getName().equals(arg)) {
                        KeyMapping.click(k.getKey());
                    }
                }
            }
            case "newworld" -> net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, mc.screen);
            case "shapes" -> shapes(mc);
            case "options" -> mc.setScreen(new net.minecraft.client.gui.screens.OptionsScreen(new PauseScreen(true), mc.options));
            case "click" -> { // click x y [button], in GUI-scaled pixels of the open screen
                String[] a = arg.split(" ");
                double x = Double.parseDouble(a[0]);
                double y = Double.parseDouble(a[1]);
                int button = a.length > 2 ? Integer.parseInt(a[2]) : 0;
                mc.screen.mouseClicked(x, y, button);
                mc.screen.mouseReleased(x, y, button);
            }
            case "drag" -> { // drag <dx> <dy>: drags the open screen's view with the left button, in GUI-scaled pixels
                String[] a = arg.split(" ");
                double x = mc.getWindow().getGuiScaledWidth() / 2.0;
                double y = mc.getWindow().getGuiScaledHeight() / 2.0;
                mc.screen.mouseDragged(x, y, 0, 0, 0); // the advancements screen starts scrolling on the first drag
                mc.screen.mouseDragged(x, y, 0, Double.parseDouble(a[0]), Double.parseDouble(a[1]));
                mc.screen.mouseReleased(x, y, 0);
            }
            case "press" -> { // presses the first button of the open screen whose class or text contains the argument
                for (net.minecraft.client.gui.components.events.GuiEventListener child : mc.screen.children()) {
                    if (child instanceof net.minecraft.client.gui.components.Button b
                            && (b.getClass().getSimpleName().contains(arg) || b.getMessage().getString().contains(arg))) {
                        b.onPress();
                        break;
                    }
                }
            }
            case "skins" -> { // what the client was told about each animal, skeleton and cow near the player
                for (var e : mc.level.entitiesForRendering()) {
                    if (e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.monster.AbstractSkeleton) {
                        System.out.println("SHOTS skin " + e.getType().toShortString() + " " + e.blockPosition().toShortString()
                                + " hunger=" + io.github.neworangecatfish.btcf.client.ClientHunger.level(e.getId())
                                + " variant=" + io.github.neworangecatfish.btcf.client.SkeletonSkins.variant(e.getId())
                                + " udder=" + io.github.neworangecatfish.btcf.client.CowUdder.has(e.getId()) + " layers=" + layers(mc, e));
                    }
                }
            }
            case "fly" -> { // creative flight, so the camera stays where a tp put it
                mc.player.getAbilities().flying = true;
                mc.player.onUpdateAbilities();
            }
            case "food" -> { // food <points 0-60> <saturation 0-20>: the server's hunger and fat, for pictures of the hunger bar
                String[] a = arg.split(" ");
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    var data = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(server.getPlayerList().getPlayers().get(0));
                    data.hunger.setFood(Integer.parseInt(a[0]));
                    data.hunger.setSaturation(Float.parseFloat(a[1]));
                });
            }
            case "hold" -> { // hold <mapping> <on|off>: keeps a movement key down
                String[] a = arg.split(" ");
                for (KeyMapping k : mc.options.keyMappings) {
                    if (k.getName().equals(a[0])) {
                        k.setDown(a[1].equals("on"));
                    }
                }
            }
            case "pos" -> System.out.println("SHOTS pos " + arg + " " + mc.player.getX() + " " + mc.player.getY() + " " + mc.player.getZ());
            case "bodyturn" -> turn = arg.equals("off") ? null : Float.parseFloat(arg); // keeps the body turned this far from the camera
            case "fov" -> {
                mc.options.fovEffectScale().set(0.0);
                mc.options.fov().set(Integer.parseInt(arg));
            }
            case "netherreached" -> { // the world as if a Nether portal had been lit (hardmode)
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    var progress = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server);
                    progress.netherReached = true;
                    progress.setDirty();
                });
            }
            case "stage" -> { // stage <0-3>: the world's Nightmare progress (0 nothing, 1 Nether, 2 Wither, 3 dragon)
                int n = Integer.parseInt(arg);
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    var progress = io.github.neworangecatfish.btcf.spawn.WorldProgressData.get(server);
                    progress.netherReached = n >= 1;
                    progress.witherSummoned = n >= 2;
                    progress.endReached = false;
                    progress.dragonDefeated = n >= 3;
                    progress.setDirty();
                });
            }
            case "leave" -> { // save and quit to the title screen
                mc.level.disconnect();
                mc.clearLevel();
                mc.setScreen(new TitleScreen());
            }
            case "worlds" -> mc.setScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new TitleScreen()));
            case "open" -> mc.createWorldOpenFlows().loadLevel(new TitleScreen(), arg);
            case "sounds" -> sounds = arg.equals("on");
            case "lookent" -> {
                var e = nearest(mc, arg);
                if (e != null) {
                    mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getBoundingBox().getCenter());
                }
            }
            case "useent" -> {
                var e = nearest(mc, arg);
                if (e != null) {
                    System.out.println("SHOTS useent " + mc.gameMode.interact(mc.player, e, InteractionHand.MAIN_HAND));
                }
            }
            case "hitent" -> {
                var e = nearest(mc, arg);
                if (e != null) {
                    mc.gameMode.attack(mc.player, e);
                }
            }
            case "turn" -> {
                String[] a = arg.split(" ");
                float yaw = mc.player.getYRot();
                float pitch = mc.player.getXRot();
                mc.player.turn(Double.parseDouble(a[0]), Double.parseDouble(a[1]));
                System.out.println("SHOTS turn " + arg + " yaw " + (mc.player.getYRot() - yaw) + " pitch " + (mc.player.getXRot() - pitch));
            }
            case "mouse" -> { // mouse <dx> <dy>: a mouse movement through the game's own mouse handling; logs the turn
                String[] a = arg.split(" ");
                float yaw = mc.player.getYRot();
                float pitch = mc.player.getXRot();
                try {
                    set(mc.mouseHandler, "mouseGrabbed", true);
                    set(mc.mouseHandler, "accumulatedDX", Double.parseDouble(a[0]));
                    set(mc.mouseHandler, "accumulatedDY", Double.parseDouble(a[1]));
                    mc.mouseHandler.turnPlayer();
                } catch (ReflectiveOperationException e) {
                    System.out.println("SHOTS mouse failed " + e);
                }
                System.out.println("SHOTS mouse " + arg + " yaw " + (mc.player.getYRot() - yaw) + " pitch " + (mc.player.getXRot() - pitch));
            }
            case "track" -> {
                String[] a = arg.split(" ");
                track = a[0];
                trackTicks = Integer.parseInt(a[1]);
                wait = trackTicks;
            }
            case "ents" -> {
                for (var e : mc.level.entitiesForRendering()) {
                    if (e != mc.player && (arg.isEmpty() || e.getType().toShortString().equals(arg))) {
                        System.out.println("SHOTS ent " + e.getType().toShortString() + String.format(java.util.Locale.ROOT, " %.2f %.2f %.2f %.2fx%.2f", e.getX(), e.getY(), e.getZ(), e.getBbWidth(), e.getBbHeight()));
                    }
                }
            }
            case "screen" -> {
                var sc = mc.screen;
                System.out.println("SHOTS screen " + (sc == null ? "none" : sc.getClass().getName() + " '" + sc.getTitle().getString() + "'") + " slots=" + mc.player.containerMenu.slots.size());
            }
            case "clickslot" -> {
                String[] a = arg.split(" ");
                mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, Integer.parseInt(a[0]),
                        a.length > 1 ? Integer.parseInt(a[1]) : 0,
                        a.length > 2 ? net.minecraft.world.inventory.ClickType.valueOf(a[2].toUpperCase(java.util.Locale.ROOT)) : net.minecraft.world.inventory.ClickType.PICKUP,
                        mc.player);
            }
            case "tentacle" -> { // tentacle <tick 0-19>: the nearest squid's arm reaches for the player, drawn from that tick on
                int tick = Integer.parseInt(arg);
                var e = nearest(mc, "squid");
                var server = mc.getSingleplayerServer();
                if (e != null) {
                    server.execute(() -> {
                        var squid = server.overworld().getEntity(e.getId());
                        var me = server.getPlayerList().getPlayers().get(0);
                        io.github.neworangecatfish.btcf.mob.MobNetwork.sendTentacle(squid, tick, me.position().add(0, 0.4, -2.0));
                    });
                }
            }
            case "quit" -> mc.stop();
            case "trial" -> {
                return TrialShots.run(mc, arg);
            }
            case "jeiwait", "jei", "jeione", "craftcheck", "craftsweep", "grid", "offers" -> { // needs JEI installed, see JeiShots
                return JeiShots.run(mc, p[0], arg);
            }
            default -> {
                if (!MultiplayerShots.run(mc, p[0], arg)) {
                    System.out.println("SHOTS unknown command " + line);
                }
            }
        }
        return true;
    }

    private static String layers(Minecraft mc, net.minecraft.world.entity.Entity e) {
        try {
            var r = mc.getEntityRenderDispatcher().getRenderer(e);
            var f = net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredField("layers");
            f.setAccessible(true);
            return ((List<?>) f.get(r)).stream().map(l -> l.getClass().getName().replaceAll("^.*\\.", "")).toList().toString();
        } catch (ReflectiveOperationException ex) {
            return ex.toString();
        }
    }

    /** Prints every btcf block whose model does not fill the same box as its outline shape (default state). */
    private static void shapes(Minecraft mc) {
        RandomSource random = RandomSource.create(1);
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
            BlockState state = block.defaultBlockState();
            if (!id.getNamespace().equals("btcf") || state.getShape(mc.level, BlockPos.ZERO).isEmpty()) {
                continue;
            }
            AABB shape = state.getShape(mc.level, BlockPos.ZERO).bounds();
            double[] box = {9, 9, 9, -9, -9, -9};
            BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            List<BakedQuad> quads = new java.util.ArrayList<>(model.getQuads(state, null, random, ModelData.EMPTY, null));
            for (Direction side : Direction.values()) {
                quads.addAll(model.getQuads(state, side, random, ModelData.EMPTY, null));
            }
            for (BakedQuad quad : quads) {
                int[] data = quad.getVertices();
                for (int v = 0; v < 4; v++) {
                    for (int a = 0; a < 3; a++) {
                        double at = Float.intBitsToFloat(data[v * 8 + a]);
                        box[a] = Math.min(box[a], at);
                        box[a + 3] = Math.max(box[a + 3], at);
                    }
                }
            }
            double[] want = {shape.minX, shape.minY, shape.minZ, shape.maxX, shape.maxY, shape.maxZ};
            double worst = 0;
            for (int a = 0; a < 6; a++) {
                worst = Math.max(worst, Math.abs(want[a] - box[a]));
            }
            if (quads.isEmpty() || worst > 0.13) {
                System.out.println("SHAPE " + id.getPath() + " quads=" + quads.size() + " shape=" + java.util.Arrays.toString(want)
                        + " model=" + java.util.Arrays.toString(box) + " " + state.getRenderShape());
            }
        }
    }
    private static void set(Object target, String field, Object value) throws ReflectiveOperationException {
        var f = target.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
