package io.github.neworangecatfish.btcf.fx;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * BTW CE's four own particles (CindersFX, SmallFlameFX, WhiteSmokeFX, WhiteCloudFX). The sprites are named by resource in the
 * vanilla particle atlas (`particles/*.json`), nothing is copied from Mojang.
 */
public final class BtcfParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, BtcfInfo.MOD_ID);
    public static final RegistryObject<SimpleParticleType> CINDERS = PARTICLES.register("cinders", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> SMALL_FLAME = PARTICLES.register("small_flame", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> WHITE_SMOKE = PARTICLES.register("white_smoke", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> WHITE_CLOUD = PARTICLES.register("white_cloud", () -> new SimpleParticleType(false));

    private BtcfParticles() {}

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
