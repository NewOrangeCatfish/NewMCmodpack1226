package io.github.neworangecatfish.oat.drawing;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;

/**
 * The numbers and the off switches of the drawing part, in config/oat-drawing.toml. They take effect when the file is
 * saved. The off switches all start as "draw it": the game looks as before until the player changes one.
 */
@Mod.EventBusSubscriber(modid = "oat", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DrawingConfig {
    private static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.IntValue REBUILD_MILLIS;
    private static final ForgeConfigSpec.IntValue FRAMES_AHEAD;
    private static final ForgeConfigSpec.BooleanValue DRAW_WEATHER;
    private static final ForgeConfigSpec.BooleanValue DRAW_PARTICLES;
    private static final ForgeConfigSpec.BooleanValue DRAW_SKY;
    private static final ForgeConfigSpec.BooleanValue DRAW_CLOUDS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        REBUILD_MILLIS = b.comment("Milliseconds per frame for rebuilding chunks after they change or load. Blocks you change yourself and",
                "chunks right next to you are never held back. 0 = no limit, as in plain Minecraft.")
                .defineInRange("rebuildMillisPerFrame", 5, 0, 100);
        FRAMES_AHEAD = b.comment("How many frames the processor may prepare before the graphics card has finished them. Lower reacts faster",
                "to the mouse and keys; higher can give a few more frames per second. 0 = no limit, as in plain Minecraft.")
                .defineInRange("framesAhead", 3, 0, 9);
        b.comment("Off switches. true = drawn as usual. false = not drawn, for a weak computer.").push("draw");
        DRAW_WEATHER = b.comment("Falling rain and snow and their splashes. The rain can still be heard and the sky still darkens.")
                .define("rainAndSnow", true);
        DRAW_PARTICLES = b.comment("All particles: smoke, sparks, dust from broken blocks, potion swirls and so on.").define("particles", true);
        DRAW_SKY = b.comment("The sky with its sun, moon and stars. Light and fog stay the same, but you can no longer see the moon.")
                .define("sky", true);
        DRAW_CLOUDS = b.comment("Clouds. Minecraft's own video settings can switch these off too.").define("clouds", true);
        b.pop();
        SPEC = b.build();
    }

    private DrawingConfig() {}

    @SubscribeEvent
    public static void register(FMLConstructModEvent event) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, "oat-drawing.toml");
    }

    public static long rebuildNanos() {
        return SPEC.isLoaded() ? REBUILD_MILLIS.get() * 1_000_000L : 0;
    }

    public static int framesAhead() {
        return SPEC.isLoaded() ? FRAMES_AHEAD.get() : 0;
    }

    public static boolean weather() {
        return !SPEC.isLoaded() || DRAW_WEATHER.get();
    }

    public static boolean particles() {
        return !SPEC.isLoaded() || DRAW_PARTICLES.get();
    }

    public static boolean sky() {
        return !SPEC.isLoaded() || DRAW_SKY.get();
    }

    public static boolean clouds() {
        return !SPEC.isLoaded() || DRAW_CLOUDS.get();
    }
}
