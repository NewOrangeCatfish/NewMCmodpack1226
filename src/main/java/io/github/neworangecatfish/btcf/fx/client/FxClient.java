package io.github.neworangecatfish.btcf.fx.client;

import io.github.neworangecatfish.btcf.fx.BtcfFx;
import io.github.neworangecatfish.btcf.fx.FxSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Client half of BTW's effect system (BTWEffectManager, read from the source): each effect id plays its sounds and spawns its
 * particles. BTW's 1.6.4 particle and sound names are mapped to the 1.20.1 ones (reddust to red dust, dripLava to dripping lava,
 * hugeexplosion to explosion emitter, explode to poof, largeexplode to explosion, snowballpoof to snowball item particles,
 * iconcrack to item particles). Not seen in a client: needs a playtest.
 */
public final class FxClient {
    private FxClient() {}

    @FunctionalInterface
    interface Effect {
        void play(ClientLevel level, RandomSource r, double x, double y, double z, int data);
    }

    private static final Map<Integer, Effect> EFFECTS = new HashMap<>();

    public static boolean has(int id) {
        return EFFECTS.containsKey(id);
    }

    public static int count() {
        return EFFECTS.size();
    }

    public static void play(BtcfFx.Message m) {
        ClientLevel level = Minecraft.getInstance().level;
        Effect e = EFFECTS.get(m.id());
        if (level != null && e != null) {
            e.play(level, level.random, m.x(), m.y(), m.z(), m.data());
        }
    }

    // ------------------------------------------------------------------ helpers

    private static float spread(RandomSource r) {
        return r.nextFloat() - r.nextFloat();
    }

    private static void sound(ClientLevel l, double x, double y, double z, SoundEvent s, float volume, float pitch) {
        l.playLocalSound(x, y, z, s, SoundSource.BLOCKS, volume, pitch, false);
    }

    private static void particle(ClientLevel l, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        l.addParticle(p, x, y, z, vx, vy, vz);
    }

    private static ParticleOptions item(Item item) {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(item));
    }

    private static final ParticleOptions RED_DUST = new DustParticleOptions(DustParticleOptions.REDSTONE_PARTICLE_COLOR, 1.0F);

    private static void itemBurst(ClientLevel l, RandomSource r, double x, double y, double z, Item item, int n, double yBase, double upBase, double upRange) {
        for (int i = 0; i < n; i++) {
            particle(l, item(item), x + r.nextDouble() - 0.5, y + yBase, z + r.nextDouble() - 0.5,
                    (r.nextDouble() - 0.5) * 0.5, upBase + r.nextDouble() * upRange, (r.nextDouble() - 0.5) * 0.5);
        }
    }

    private static void smokePuff(ClientLevel l, RandomSource r, double x, double y, double z, int n) {
        for (int i = 0; i < n; i++) {
            double px = x + r.nextDouble() - 0.5;
            double py = y + r.nextDouble() - 0.5;
            double pz = z + r.nextDouble() - 0.5;
            particle(l, ParticleTypes.SMOKE, px, py, pz, (px - x) * 0.33, (py - y) * 0.33, (pz - z) * 0.33);
        }
    }

    private static void spell(ClientLevel l, RandomSource r, double x, double y, double z, int n, double size) {
        for (int i = 0; i < n; i++) {
            particle(l, ParticleTypes.WITCH, x + (r.nextDouble() - 0.5) * size, y + (r.nextDouble() - 0.5) * size,
                    z + (r.nextDouble() - 0.5) * size, 0, 0, 0);
        }
    }

    private static void def(int id, Effect e) {
        EFFECTS.put(id, e);
    }

    static {
        def(BtcfFx.ANIMAL_BIRTHING, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 1.0F);
            for (int i = 0; i < 10; i++) {
                particle(l, RED_DUST, x + r.nextDouble(), y + 1.0 + r.nextDouble(), z + r.nextDouble(), 0, 0, 0);
            }
            for (int i = 0; i < 10; i++) {
                particle(l, ParticleTypes.DRIPPING_LAVA, x - 0.5 + r.nextDouble(), y + r.nextDouble(), z - 0.5 + r.nextDouble(), 0, 0, 0);
            }
        });
        def(BtcfFx.SAW_DAMAGE, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.MINECART_RIDING, 1.0F + r.nextFloat() * 0.1F, 2.0F + r.nextFloat() * 0.1F);
            net.minecraft.core.Direction dir = net.minecraft.core.Direction.from3DDataValue(d);
            for (int i = 0; i < 10; i++) {
                particle(l, RED_DUST, x - 0.5 + dir.getStepX() + r.nextFloat(), y - 0.5 + dir.getStepY() + r.nextFloat(),
                        z - 0.5 + dir.getStepZ() + r.nextFloat(), 0, 0, 0);
            }
        });
        def(BtcfFx.GHAST_SCREAM, (l, r, x, y, z, d) ->
                sound(l, x, y, z, SoundEvents.GHAST_SCREAM, 1.0F, d == 1 ? r.nextFloat() * 0.4F + 0.25F : r.nextFloat() * 0.4F + 0.8F));
        def(BtcfFx.BURP, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.PLAYER_BURP, 1.0F, r.nextFloat() * 0.4F + 0.7F));
        def(BtcfFx.FIRE_FIZZ, (l, r, x, y, z, d) ->
                sound(l, x, y, z, SoundEvents.FIRE_EXTINGUISH, d == 1 ? 0.1F : 0.5F, d == 1 ? 1.0F + spread(r) * 0.2F : 2.6F + spread(r) * 0.8F));
        def(BtcfFx.GHAST_MOAN, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.GHAST_AMBIENT, 0.5F, 2.6F + spread(r) * 0.8F));
        def(BtcfFx.MINING_CHARGE_EXPLOSION, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.GENERIC_EXPLODE, 4.0F, (1.0F + spread(r) * 0.2F) * 0.7F);
            particle(l, ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
        });
        Effect lavaPop = (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.LAVA_POP, 0.5F + r.nextFloat() * 0.25F, 0.5F + r.nextFloat() * 0.25F);
            if (d >= 0) {
                for (int i = 0; i < 4; i++) {
                    particle(l, ParticleTypes.ITEM_SLIME, x, y - 0.6, z, 0, 0, 0);
                }
            }
        };
        def(BtcfFx.HOPPER_EJECT_XP, lavaPop);
        def(BtcfFx.XP_EJECT_POP, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.LAVA_POP, 0.5F + r.nextFloat() * 0.25F, 0.5F + r.nextFloat() * 0.25F));
        def(BtcfFx.ITEM_COLLECTION_POP, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.ITEM_PICKUP, 0.25F, (spread(r) * 0.7F + 1.0F) * 2.0F));
        def(BtcfFx.HOPPER_CLOSE, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.IRON_GOLEM_STEP, 1.0F, 1.25F));
        def(BtcfFx.REDSTONE_CLICK, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.UI_BUTTON_CLICK.value(), 0.75F, 2.0F));
        def(BtcfFx.MECHANICAL_DEVICE_EXPLODE, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.5F, 0.6F + r.nextFloat() * 0.25F);
            particle(l, ParticleTypes.POOF, x, y, z, 0, 0, 0);
            smokePuff(l, r, x, y, z, 20);
        });
        def(BtcfFx.DYNAMITE_FUSE, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.TNT_PRIMED, 1.0F, 1.0F));
        def(BtcfFx.LOW_PITCH_CLICK, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.UI_BUTTON_CLICK.value(), 0.1F, 0.5F));
        def(BtcfFx.WOLF_HURT, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.WOLF_HURT, 0.4F, spread(r) * 0.2F + 1.0F));
        def(BtcfFx.CHICKEN_HURT, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.CHICKEN_HURT, 1.0F, spread(r) * 0.2F + 1.0F));
        def(BtcfFx.BLOCK_DISPENSER_SMOKE, (l, r, x, y, z, d) -> {
            net.minecraft.core.Direction dir = net.minecraft.core.Direction.from3DDataValue(d);
            double ex = x + dir.getStepX() * 0.6;
            double ey = y + dir.getStepY() * 0.6;
            double ez = z + dir.getStepZ() * 0.6;
            for (int i = 0; i < 10; i++) {
                double speed = r.nextDouble() * 0.2 + 0.01;
                particle(l, ParticleTypes.SMOKE, ex + dir.getStepX() * 0.01 + (r.nextDouble() - 0.5) * dir.getStepX() * 0.5,
                        ey + dir.getStepY() * 0.01 + (r.nextDouble() - 0.5) * 0.5,
                        ez + dir.getStepZ() * 0.01 + (r.nextDouble() - 0.5) * dir.getStepZ() * 0.5,
                        dir.getStepX() * speed + r.nextGaussian() * 0.01, dir.getStepY() * speed - 0.03 + r.nextGaussian() * 0.01,
                        dir.getStepZ() * speed + r.nextGaussian() * 0.01);
            }
        });
        def(BtcfFx.COW_REGEN_MILK, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 0.6F));
        def(BtcfFx.COW_MILKING, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 0.6F);
            itemBurst(l, r, x, y, z, Items.SNOWBALL, 50, -0.45, 0.0, 0.25);
        });
        def(BtcfFx.COW_TO_MOOSHROOM, (l, r, x, y, z, d) -> {
            particle(l, ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 1.0F);
            sound(l, x, y, z, SoundEvents.COW_HURT, 1.0F, spread(r) * 0.2F + 1.0F + (d > 0 ? 0.5F : 0.0F));
        });
        def(BtcfFx.WOLF_HOWL, (l, r, x, y, z, d) -> {
            float volume = d > 0 ? 10.0F : 8.5F;
            float pitch = d > 0 ? spread(r) * 0.05F + 0.55F : spread(r) * 0.2F + 1.0F;
            var player = Minecraft.getInstance().player;
            if (player != null && player.getY() < 64.0) {
                volume = Math.max(1.0F, volume * (float) (player.getY() / 64.0));
            }
            sound(l, x, y, z, SoundEvents.WOLF_GROWL, volume, pitch);
        });
        def(BtcfFx.WOLF_TO_DIRE_WOLF, (l, r, x, y, z, d) -> {
            particle(l, ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 1.0F);
            sound(l, x, y, z, SoundEvents.WOLF_GROWL, 8.5F, spread(r) * 0.05F + 0.55F);
        });
        def(BtcfFx.CREEPER_SNIP, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.1F + 0.7F);
            itemBurst(l, r, x, y, z, Items.SNOWBALL, 50, -0.45, 0.0, 0.25);
        });
        def(BtcfFx.SHEEP_REGROW_WOOL, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.WOOL_STEP, 1.0F, r.nextFloat() * 0.1F + 0.9F));
        def(BtcfFx.SQUID_TENTACLE_FLING, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 0.6F));
        def(BtcfFx.REMOVE_STUMP, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.SLIME_ATTACK, 1.0F, spread(r) * 0.2F + 0.6F);
            particle(l, ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            smokePuff(l, r, x, y, z, 20);
        });
        def(BtcfFx.SMOLDERING_LOG_FALL, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.25F, 0.5F + r.nextFloat() * 0.1F);
            sound(l, x, y, z, SoundEvents.GHAST_SHOOT, 1.0F, 0.5F + r.nextFloat() * 0.1F);
        });
        def(BtcfFx.SMOLDERING_LOG_EXPLOSION, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.25F, 0.5F + r.nextFloat() * 0.1F);
            particle(l, ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            for (int i = 0; i < 10; i++) {
                particle(l, ParticleTypes.ASH, x, y, z, (r.nextDouble() - 0.5) * 0.3, r.nextDouble() * 0.4 + 0.05, (r.nextDouble() - 0.5) * 0.3);
            }
            for (int i = 0; i < 12; i++) {
                particle(l, io.github.neworangecatfish.btcf.fx.BtcfParticles.CINDERS.get(), x, y, z, 0, 0, 0);
            }
        });
        def(BtcfFx.WATER_EVAPORATION, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.FIRE_EXTINGUISH, 0.5F, 2.6F + spread(r) * 0.8F);
            for (int i = 0; i < 8; i++) {
                particle(l, io.github.neworangecatfish.btcf.fx.BtcfParticles.WHITE_CLOUD.get(), x + r.nextDouble(), y + r.nextDouble(), z + r.nextDouble(), 0, 0.05, 0);
            }
        });
        def(BtcfFx.LIGHTNING_STRIKE, (l, r, x, y, z, d) -> {
            particle(l, ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            sound(l, x, y, z, SoundEvents.GENERIC_EXPLODE, 4.0F, 0.5F + r.nextFloat() * 0.2F);
            sound(l, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, 10000.0F, 0.8F + r.nextFloat() * 0.2F);
        });
        def(BtcfFx.FLAMING_NETHERRACK_FALL, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.GHAST_SHOOT, 0.1F, 0.75F + r.nextFloat() * 0.1F));
        def(BtcfFx.CACTUS_EXPLOSION, (l, r, x, y, z, d) -> {
            for (int i = 0; i < 150; i++) {
                particle(l, item(Items.CACTUS), x + r.nextDouble() - 0.5, y + r.nextDouble() - 0.5, z + r.nextDouble() - 0.5,
                        (r.nextDouble() - 0.5) * 0.5, r.nextDouble() * 0.5, (r.nextDouble() - 0.5) * 0.5);
            }
        });
        def(BtcfFx.ANIMAL_EATING, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.GENERIC_EAT, 0.75F, spread(r) * 0.2F + 0.6F);
            itemBurst(l, r, x, y, z, Items.PUMPKIN_SEEDS, 25, 0.0, 0.1, 0.2);
        });
        def(BtcfFx.WOLF_EATING, (l, r, x, y, z, d) -> {
            sound(l, x, y, z, SoundEvents.PLAYER_BURP, 1.0F, r.nextFloat() * 0.4F + 0.7F);
            itemBurst(l, r, x, y, z, Items.BOWL, 25, 0.0, 0.1, 0.2);
        });
        def(BtcfFx.FAILED_EATING, (l, r, x, y, z, d) -> sound(l, x, y, z, SoundEvents.PLAYER_BURP, 0.25F, r.nextFloat() * 0.3F + 1.0F));
        def(BtcfFx.SOUL_SPREAD, (l, r, x, y, z, d) -> sound(l, x, y, z, FxSounds.SOUL_SPREAD, 1.0F, 1.0F - r.nextFloat() * 0.2F));
        def(BtcfFx.POSSESSION_COMPLETE, (l, r, x, y, z, d) -> sound(l, x, y, z, FxSounds.SOUL_POSSESSION_COMPLETE, 1.0F, 1.0F - r.nextFloat() * 0.2F));
        def(BtcfFx.INFUSION, (l, r, x, y, z, d) ->
                sound(l, x, y, z, io.github.neworangecatfish.btcf.mob.MobSounds.PRIEST_LEVEL, 2.0F, 1.0F - r.nextFloat() * 0.2F));
        def(BtcfFx.LOG_STRIP, (l, r, x, y, z, d) -> sound(l, x, y, z, FxSounds.CHISEL_WOOD, 1.0F, 0.8F + r.nextFloat() * 0.1F));
        def(BtcfFx.DIRT_TILLING, (l, r, x, y, z, d) -> sound(l, x, y, z, FxSounds.HOE_TILL, 1.0F, 1.0F));
        def(BtcfFx.GLOOM_BITES, (l, r, x, y, z, d) -> sound(l, x, y, z, FxSounds.GLOOM_BITE, 3.0F, 0.9F + r.nextFloat() * 0.1F));
        def(BtcfFx.IRON_DOOR, (l, r, x, y, z, d) -> sound(l, x, y, z, d == 0 ? FxSounds.IRON_DOOR_CLOSE : FxSounds.IRON_DOOR_OPEN, 1.0F, 1.0F));
        def(BtcfFx.WOOD_DOOR, (l, r, x, y, z, d) -> sound(l, x, y, z, d == 0 ? FxSounds.DOOR_CLOSE : FxSounds.DOOR_OPEN, 1.0F, 1.0F));
    }
}
