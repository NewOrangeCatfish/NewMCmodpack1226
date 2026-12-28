package io.github.neworangecatfish.btcf.nightmare.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.client.StatusHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * How the overworld sky looks in a solar eclipse and on a Blood Moon, after Nightmare Mode 1.1.6 by elmi2305 (MIT; new code): in an
 * eclipse the sky and fog are black, the sun is the eclipse (the source's picture) and the sky light is 0.4; on a Blood Moon the
 * fog turns red, the moon is red and stays visible through the blood rain. The source's red moon picture is a recoloured Mojang
 * moon, so the game's own moon is tinted here instead. Also mutes thunder in Dark Stormy Night.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NightmareSky {
    private NightmareSky() {}

    public static final float ECLIPSE_SKY_LIGHT = 0.4F;

    /** The source's Blood Moon fog hue; the fog keeps its own strength. */
    private static final float[] BLOOD_FOG = {0.50196F, 0.06359F, 0.03591F};

    /** Red, green and blue the moon is drawn with on a Blood Moon, and the least it shows through the rain (the source's 0.6). */
    private static final float[] BLOOD_MOON = {1.0F, 0.16F, 0.12F};
    private static final float BLOOD_MOON_ALPHA = 0.6F;

    private static final ResourceLocation ECLIPSE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/environment/nm_eclipse.png");

    private static volatile boolean eclipse;

    public static void setEclipse(boolean on) {
        eclipse = on;
    }

    /** What the server last said, whatever the dimension. */
    public static boolean eclipseSaid() {
        return eclipse;
    }

    public static boolean eclipse(ClientLevel level) {
        return eclipse && level.dimension() == Level.OVERWORLD;
    }

    /** Mobs look eclipsed everywhere but in the End, as in the source. */
    public static boolean mobsEclipsed(Level level) {
        return eclipse && level.dimension() != Level.END;
    }

    private static boolean bloodMoon(ClientLevel level) {
        return StatusHud.bloodMoonOn() && level.dimension() == Level.OVERWORLD;
    }

    /** The picture to draw as sun or moon; on a Blood Moon it also sets the moon's colour, which the game resets after the stars. */
    public static ResourceLocation celestial(ResourceLocation vanilla) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return vanilla;
        }
        if (vanilla.getPath().equals("textures/environment/sun.png")) {
            return eclipse(level) ? ECLIPSE : vanilla;
        }
        if (vanilla.getPath().equals("textures/environment/moon_phases.png") && bloodMoon(level)) {
            RenderSystem.setShaderColor(BLOOD_MOON[0], BLOOD_MOON[1], BLOOD_MOON[2],
                    Math.max(BLOOD_MOON_ALPHA, RenderSystem.getShaderColor()[3]));
        }
        return vanilla;
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor e) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        if (eclipse(level)) {
            e.setRed(0.0F);
            e.setGreen(0.0F);
            e.setBlue(0.0F);
        } else if (bloodMoon(level)) {
            float strength = length(e.getRed(), e.getGreen(), e.getBlue()) / length(BLOOD_FOG[0], BLOOD_FOG[1], BLOOD_FOG[2]);
            e.setRed(BLOOD_FOG[0] * strength);
            e.setGreen(BLOOD_FOG[1] * strength);
            e.setBlue(BLOOD_FOG[2] * strength);
        }
    }

    /** Dark Stormy Night: thunder is turned down to 0.0005 of its loudness, as the source does, so only a near strike is heard. */
    @SubscribeEvent
    public static void thunder(PlaySoundEvent e) {
        SoundInstance sound = e.getSound();
        if (sound != null && StatusHud.darkStormy() && sound.getLocation().equals(SoundEvents.LIGHTNING_BOLT_THUNDER.getLocation())) {
            e.setSound(new SimpleSoundInstance(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, QUIET_THUNDER, 0.9F,
                    SoundInstance.createUnseededRandom(), sound.getX(), sound.getY(), sound.getZ()));
        }
    }

    /** The game's thunder loudness (10000) times 0.0005. */
    private static final float QUIET_THUNDER = 5.0F;

    private static float length(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }
}
