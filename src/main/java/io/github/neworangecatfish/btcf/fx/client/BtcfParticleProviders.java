package io.github.neworangecatfish.btcf.fx.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.fx.BtcfParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of the four BTW CE particles. Motion, scale and lifetime follow BTW CE `CindersFX`, `SmallFlameFX`,
 * `WhiteSmokeFX` and `WhiteCloudFX` (CC BY 4.0); the code is new. Cinders and the small flame use the vanilla flame sprite, which is
 * inferred (BTW used atlas cells 49 and 48 that are not in the vanilla 1.20.1 atlas).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BtcfParticleProviders {
    private BtcfParticleProviders() {}

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(BtcfParticles.CINDERS.get(), Cinders::new);
        event.registerSpriteSet(BtcfParticles.SMALL_FLAME.get(), SmallFlame::new);
        event.registerSpriteSet(BtcfParticles.WHITE_SMOKE.get(), s -> new Smoke(s, false));
        event.registerSpriteSet(BtcfParticles.WHITE_CLOUD.get(), s -> new Smoke(s, true));
    }

    private record Cinders(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            CindersParticle p = new CindersParticle(l, x, y, z);
            p.pickSprite(sprites);
            return p;
        }
    }

    private record SmallFlame(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            SmallFlameParticle p = new SmallFlameParticle(l, x, y, z, vx, vy, vz);
            p.pickSprite(sprites);
            return p;
        }
    }

    private record Smoke(SpriteSet sprites, boolean cloud) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType t, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new WhiteSmokeParticle(l, x, y, z, vx, vy, vz, sprites, cloud);
        }
    }

    static class CindersParticle extends TextureSheetParticle {
        private final float startScale;

        CindersParticle(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z, 0, 0, 0);
            this.xd *= 1.5;
            this.zd *= 1.5;
            this.yd = random.nextDouble() * 0.4 + 0.05;
            this.rCol = this.gCol = this.bCol = 1.0F;
            this.quadSize *= random.nextFloat() * 2.0F + 0.2F;
            this.quadSize *= 0.5F;
            this.startScale = this.quadSize;
            this.lifetime = (int) (16.0 / (Math.random() * 0.8 + 0.2));
            this.hasPhysics = true;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        @Override
        protected int getLightColor(float partial) {
            return 240 | (super.getLightColor(partial) >> 16 & 0xFF) << 16;
        }

        @Override
        public float getQuadSize(float partial) {
            float f = Mth.clamp((age + partial) / lifetime, 0.0F, 1.0F);
            return startScale * (1.0F - f * f);
        }

        @Override
        public void tick() {
            this.xo = x;
            this.yo = y;
            this.zo = z;
            if (age++ >= lifetime) {
                remove();
                return;
            }
            float f = (float) age / lifetime;
            if (random.nextFloat() > f) {
                level.addParticle(ParticleTypes.SMOKE, x, y, z, xd, yd, zd);
            }
            yd -= 0.03;
            move(xd, yd, zd);
            xd *= 0.999F;
            yd *= 0.999F;
            zd *= 0.999F;
            if (onGround) {
                xd *= 0.7F;
                zd *= 0.7F;
            }
        }
    }

    static class SmallFlameParticle extends TextureSheetParticle {
        private final float startScale;

        SmallFlameParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            super(level, x, y, z, vx, vy, vz);
            this.xd = this.xd * 0.01F + vx;
            this.yd = this.yd * 0.01F + vy;
            this.zd = this.zd * 0.01F + vz;
            this.quadSize *= 0.5F;
            this.startScale = this.quadSize;
            this.lifetime = (int) (8.0 / (Math.random() * 0.8 + 0.2)) + 4;
            this.hasPhysics = false;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        @Override
        public float getQuadSize(float partial) {
            float f = Mth.clamp((age + partial) / lifetime, 0.0F, 1.0F);
            return startScale * (1.0F - f * f * 0.5F);
        }

        @Override
        protected int getLightColor(float partial) {
            float f = Mth.clamp((age + partial) / lifetime, 0.0F, 1.0F);
            int c = super.getLightColor(partial);
            int block = Math.min(240, (c & 0xFF) + (int) (f * 15.0F * 16.0F));
            return block | (c >> 16 & 0xFF) << 16;
        }

        @Override
        public void tick() {
            this.xo = x;
            this.yo = y;
            this.zo = z;
            if (age++ >= lifetime) {
                remove();
                return;
            }
            move(xd, yd, zd);
            xd *= 0.96F;
            yd *= 0.96F;
            zd *= 0.96F;
        }
    }

    /** WhiteSmokeFX (rises, 4 percent drag) and WhiteCloudFX (no lift). Frames go from the large puff to the small one over the lifetime. */
    static class WhiteSmokeParticle extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float startScale;
        private final boolean cloud;

        WhiteSmokeParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean cloud) {
            super(level, x, y, z, 0, 0, 0);
            this.sprites = sprites;
            this.cloud = cloud;
            float f = 2.5F;
            this.xd = this.xd * 0.1F + vx;
            this.yd = this.yd * 0.1F + vy;
            this.zd = this.zd * 0.1F + vz;
            this.rCol = this.gCol = this.bCol = 1.0F - (float) (Math.random() * 0.3F);
            this.quadSize *= 0.75F * f;
            this.startScale = this.quadSize;
            this.lifetime = (int) ((int) (8.0 / (Math.random() * 0.8 + 0.3)) * f);
            this.hasPhysics = true;
            setSpriteFromAge(sprites);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        public float getQuadSize(float partial) {
            float f = Mth.clamp((age + partial) / lifetime * 32.0F, 0.0F, 1.0F);
            return startScale * f;
        }

        @Override
        public void tick() {
            this.xo = x;
            this.yo = y;
            this.zo = z;
            if (age++ >= lifetime) {
                remove();
                return;
            }
            setSpriteFromAge(sprites);
            if (!cloud) {
                yd += 0.004;
            }
            move(xd, yd, zd);
            if (!cloud && y == yo) {
                xd *= 1.1;
                zd *= 1.1;
            }
            xd *= 0.96F;
            yd *= 0.96F;
            zd *= 0.96F;
            if (onGround) {
                xd *= 0.7F;
                zd *= 0.7F;
            }
        }
    }
}
