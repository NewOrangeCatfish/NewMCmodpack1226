package io.github.neworangecatfish.oat.hiding.check;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.ChatVisiblity;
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
 * The check of the hiding, used by oat/tools/hiding_check.py. It does nothing unless the game was started with
 * {@code -Doat.hiding.check=<scene>}: then it makes a flat world, builds the scene, writes a report and closes the game.
 * Never set that property for normal play.
 *
 * <p>Two kinds of proof. {@code walls} and {@code machines}: the same picture is taken with the hiding on and off, with the
 * game paused so that nothing else moves; a single differing pixel means something visible went missing. {@code zoo}: every
 * mob and block entity is drawn into a recorder and its picture must stay inside the box the hiding tests.
 */
public final class HidingCheck {
    private static Script script;

    private HidingCheck() {}

    public static void register() {
        String scene = System.getProperty("oat.hiding.check");
        if (scene != null && !scene.isBlank()) {
            script = new Script(scene);
            MinecraftForge.EVENT_BUS.register(script);
        }
    }

    /** Holds the game still without drawing anything over it. */
    static final class Still extends Screen {
        Still() {
            super(Component.empty());
        }

        @Override
        public boolean isPauseScreen() {
            return true;
        }
    }

    /** Steps run one after another, one try per client tick, until each says it is done. */
    static final class Script {
        final String scene;
        final Deque<BooleanSupplier> steps = new ArrayDeque<>();
        final List<String> report = new ArrayList<>();
        final Path out = Path.of(System.getProperty("oat.hiding.check.out", "hiding-check.txt"));
        boolean still;
        private int titleTicks;
        private boolean started;
        private boolean built;
        private NativeImage shot;
        private boolean wantShot;
        private long[] frameNanos;
        private int[] frameCount;
        private long lastFrame;

        Script(String scene) {
            this.scene = scene;
        }

        @SubscribeEvent
        public void onFrame(TickEvent.RenderTickEvent event) {
            if (event.phase == TickEvent.Phase.END && frameNanos != null) {
                long now = System.nanoTime();
                if (lastFrame != 0 && frameCount[0] < frameNanos.length) {
                    frameNanos[frameCount[0]++] = now - lastFrame;
                }
                lastFrame = now;
                if (frameCount[0] >= frameNanos.length) {
                    frameNanos = null;
                }
            }
            if (event.phase == TickEvent.Phase.END && wantShot) {
                wantShot = false;
                shot = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
            }
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (!started) {
                titleTicks = mc.screen instanceof TitleScreen && mc.getOverlay() == null ? titleTicks + 1 : 0;
                if (titleTicks == 40) {
                    started = true;
                    makeWorld(mc);
                }
                return;
            }
            MinecraftServer server = mc.getSingleplayerServer();
            if (mc.level == null || mc.player == null || server == null) {
                return;
            }
            try {
                if (still && !(mc.screen instanceof Still)) {
                    mc.setScreen(new Still());
                } else if (!still && mc.screen != null) {
                    mc.setScreen(null);
                }
                if (!built) {
                    built = true;
                    mc.options.hideGui = true;
                    mc.options.cloudStatus().set(CloudStatus.OFF);
                    mc.options.particles().set(ParticleStatus.MINIMAL);
                    mc.options.bobView().set(false);
                    // messages fading away would count as differences
                    mc.options.chatVisibility().set(ChatVisiblity.HIDDEN);
                    if (!scene.equals("speed")) {
                        stopTextureAnimations(mc);
                    }
                    Scenes.build(this);
                }
                BooleanSupplier step = steps.peek();
                if (step == null) {
                    finish();
                } else if (step.getAsBoolean() && steps.peek() == step) {
                    steps.poll();
                }
            } catch (RuntimeException | LinkageError e) {
                LogManager.getLogger("oat").error("hiding check: FAILED", e);
                report.add("FAILED " + e);
                finish();
            }
        }

        /**
         * Water, fire and fluids go on moving in a paused game, which would count as differences between two pictures. The
         * texture manager's only set is the textures it moves; emptying it holds them all still until the game closes.
         */
        private void stopTextureAnimations(Minecraft mc) {
            try {
                for (Field field : TextureManager.class.getDeclaredFields()) {
                    if (field.getType() == Set.class) {
                        field.setAccessible(true);
                        ((Set<?>) field.get(mc.getTextureManager())).clear();
                        return;
                    }
                }
                note("FAILED: the moving textures were not found, so pictures may differ for no reason");
            } catch (ReflectiveOperationException e) {
                note("FAILED: could not stop the moving textures: " + e);
            }
        }

        private void finish() {
            report.add("done");
            try {
                Files.write(out, report, StandardCharsets.UTF_8);
            } catch (IOException e) {
                LogManager.getLogger("oat").error("hiding check: FAILED, cannot write {}", out, e);
            }
            Minecraft.getInstance().stop();
        }

        void note(String line) {
            LogManager.getLogger("oat").info("hiding check: {}", line);
            report.add(line);
        }

        /** Records the times between the next frames; {@code count} says how many are in. */
        void frames(long[] into, int[] count) {
            lastFrame = 0;
            frameCount = count;
            frameNanos = into;
        }

        // ---- the steps a scene is written with

        void then(Runnable r) {
            steps.add(() -> {
                r.run();
                return true;
            });
        }

        void pause(int ticks) {
            int[] left = {ticks};
            steps.add(() -> left[0]-- <= 0);
        }

        /** Runs on the server thread and waits for it. */
        void server(java.util.function.Consumer<MinecraftServer> work) {
            java.util.concurrent.CompletableFuture<?>[] done = {null};
            steps.add(() -> {
                MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
                if (done[0] == null) {
                    done[0] = server.submit(() -> work.accept(server));
                }
                if (!done[0].isDone()) {
                    return false;
                }
                done[0].join();
                return true;
            });
        }

        void command(String... commands) {
            server(server -> {
                for (String c : commands) {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
                }
            });
        }

        /** Waits until the terrain around the eye has been turned into pictures. */
        void settle() {
            pause(3);
            steps.add(() -> Minecraft.getInstance().levelRenderer.hasRenderedAllChunks());
            pause(5);
        }

        /** A screenshot of the next drawn picture, handed to {@code use}, which closes it. */
        void shoot(java.util.function.Consumer<NativeImage> use) {
            boolean[] asked = {false};
            steps.add(() -> {
                if (!asked[0]) {
                    asked[0] = true;
                    shot = null;
                    wantShot = true;
                    return false;
                }
                if (shot == null) {
                    return false;
                }
                use.accept(shot);
                shot = null;
                return true;
            });
        }

        private static void makeWorld(Minecraft mc) {
            LevelSettings settings = new LevelSettings("oat-hiding", GameType.CREATIVE, false, Difficulty.HARD, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("oat-hiding", settings, new WorldOptions(1226L, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value()
                            .createWorldDimensions());
        }

        /** Night that stays, nothing spawning or growing, and a player who flies, sees in the dark and is left alone. */
        void calmWorld() {
            server(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                GameRules rules = server.overworld().getGameRules();
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, server);
                rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
                server.overworld().setDayTime(18000);
                server.overworld().setWeatherParameters(1_000_000, 0, false, false);
                player.setGameMode(GameType.CREATIVE);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            });
        }

        /** Puts the eye's owner somewhere without any sliding between two places. */
        static void look(double x, double y, double z, float yaw, float pitch) {
            net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
            p.getAbilities().flying = true;
            p.setDeltaMovement(0, 0, 0);
            p.moveTo(x, y, z, yaw, pitch);
            p.setOldPosAndRot();
            p.yHeadRot = yaw;
            p.yHeadRotO = yaw;
            p.yBodyRot = yaw;
            p.yBodyRotO = yaw;
        }

        void stand(double x, double y, double z, float yaw, float pitch) {
            then(() -> look(x, y, z, yaw, pitch));
        }

        static int hiddenNow() {
            int[] n = Hiding.counts();
            return n[0] + n[2];
        }
    }
}
