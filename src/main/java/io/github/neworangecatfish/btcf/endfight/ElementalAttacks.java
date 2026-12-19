package io.github.neworangecatfish.btcf.endfight;

import io.github.neworangecatfish.btcf.core.endfight.Attack;
import io.github.neworangecatfish.btcf.core.endfight.Element;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Effects of the Elemental Trial's special attacks (docs/END_FIGHT.md 5.4). An attack is announced for a few seconds
 * (particles and a sound, so it can be dodged) and then fires at the place the target stood when it began. Damage
 * numbers are first guesses for the balance pass (inferred).
 */
public final class ElementalAttacks {
    private ElementalAttacks() {
    }

    /** An attack in its telegraph. One step is 20 ticks. */
    private static final class Pending {
        int left;
        final IntConsumer telegraph;
        final Runnable fire;

        Pending(int left, IntConsumer telegraph, Runnable fire) {
            this.left = left;
            this.telegraph = telegraph;
            this.fire = fire;
        }
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    public static void clear() {
        PENDING.clear();
    }

    public static int pendingCount() {
        return PENDING.size();
    }

    /** Run once per step (one second): telegraphs, then the effect when the telegraph is over. */
    public static void tickPending() {
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            p.left--;
            if (p.left <= 0) {
                it.remove();
                p.fire.run();
            } else {
                p.telegraph.accept(p.left);
            }
        }
    }

    /**
     * Starts an attack: the telegraph now, the effect {@link Attack#telegraphSteps()} steps later.
     * {@code others} are the entities the lightning may arc to (the players).
     */
    public static void begin(ServerLevel end, Attack attack, List<? extends Entity> sources, LivingEntity target,
                             List<? extends LivingEntity> others) {
        if (sources.isEmpty()) {
            return;
        }
        Entity src = sources.get(0);
        Vec3 spot = target.position();
        List<Vec3> marks = new ArrayList<>();
        marks.add(spot);
        if (attack == Attack.CHAIN_LIGHTNING) {
            for (int i = 0; i < 2; i++) {
                marks.add(spot.add((end.random.nextDouble() - 0.5) * 8, 0, (end.random.nextDouble() - 0.5) * 8));
            }
        }
        sound(end, spot, attack == Attack.CHAIN_LIGHTNING ? SoundEvents.LIGHTNING_BOLT_THUNDER
                : attack == Attack.FROST_NOVA || attack == Attack.GLACIER_SPIKES ? SoundEvents.GLASS_BREAK : SoundEvents.BLAZE_SHOOT, 1.5f);
        PENDING.add(new Pending(attack.telegraphSteps(), left -> telegraph(end, attack, spot, marks, src), () -> execute(end, attack, sources, target, spot, marks, others)));
    }

    private static void telegraph(ServerLevel end, Attack attack, Vec3 spot, List<Vec3> marks, Entity src) {
        switch (attack) {
            case EMBER_RAIN -> particles(end, ParticleTypes.FLAME, src.position().add(0, 2, 0), 12, 1.5);
            case SCORCHED_RING -> ring(end, ParticleTypes.FLAME, spot, 4);
            case FROST_NOVA -> ring(end, ParticleTypes.SNOWFLAKE, spot, 7);
            case GLACIER_SPIKES -> {
                for (int i = 0; i < 5; i++) {
                    particles(end, ParticleTypes.SNOWFLAKE, spikeAt(src.position(), spot, i), 6, 0.4);
                }
            }
            case CHAIN_LIGHTNING -> marks.forEach(m -> particles(end, ParticleTypes.ELECTRIC_SPARK, m.add(0, 1, 0), 10, 0.6));
            case CONVERGENCE -> {
                particles(end, ParticleTypes.END_ROD, spot.add(0, 1, 0), 20, 0.5);
                ring(end, ParticleTypes.END_ROD, spot, 2);
            }
        }
    }

    private static Vec3 spikeAt(Vec3 from, Vec3 to, int i) {
        Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
        d = d.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : d.normalize();
        return to.add(d.scale(-4 + 2.0 * i)).add(0, 0.1, 0);
    }

    /** The effect. Public so GameTests can fire an attack without waiting for the telegraph. */
    public static void execute(ServerLevel end, Attack attack, List<? extends Entity> sources, LivingEntity target, Vec3 spot,
                               List<Vec3> marks, List<? extends LivingEntity> others) {
        Entity src = sources.get(0);
        DamageSource magic = end.damageSources().indirectMagic(src, src);
        switch (attack) {
            case EMBER_RAIN -> {
                Vec3 from = src.position().add(0, 2, 0);
                for (int i = 0; i < 4; i++) {
                    Vec3 aim = target.position().add((end.random.nextDouble() - 0.5) * 6, 1, (end.random.nextDouble() - 0.5) * 6).subtract(from);
                    LargeFireball f = new LargeFireball(end, src instanceof LivingEntity l ? l : target, aim.x, aim.y, aim.z, 1);
                    f.setPos(from.x, from.y, from.z);
                    end.addFreshEntity(f);
                }
            }
            case SCORCHED_RING -> {
                BlockPos c = BlockPos.containing(spot);
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI * 2 / 24;
                    BlockPos p = c.offset((int) Math.round(Math.cos(a) * 4), 0, (int) Math.round(Math.sin(a) * 4));
                    for (int dy = 2; dy >= -2; dy--) {
                        BlockPos q = p.above(dy);
                        if (end.getBlockState(q).isAir() && BaseFireBlock.canBePlacedAt(end, q, net.minecraft.core.Direction.NORTH)) {
                            end.setBlockAndUpdate(q, BaseFireBlock.getState(end, q));
                            break;
                        }
                    }
                }
                for (LivingEntity e : near(end, spot, 5, 2.5, 0)) {
                    double d = e.position().subtract(spot).multiply(1, 0, 1).length();
                    if (d >= 2.5) {
                        e.setSecondsOnFire(6);
                        e.hurt(end.damageSources().onFire(), 4);
                    }
                }
            }
            case FROST_NOVA -> {
                for (LivingEntity e : near(end, spot, 7, 2, 1)) {
                    e.hurt(end.damageSources().freeze(), 6);
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 100));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
                }
                ring(end, ParticleTypes.SNOWFLAKE, spot, 7);
            }
            case GLACIER_SPIKES -> {
                for (int i = 0; i < 5; i++) {
                    Vec3 p = spikeAt(src.position(), spot, i);
                    particles(end, ParticleTypes.SNOWFLAKE, p, 20, 0.3);
                    for (LivingEntity e : near(end, p, 1.5, 3, 0)) {
                        e.hurt(magic, 8);
                        e.push(0, 0.8, 0);
                        e.hurtMarked = true;
                    }
                }
            }
            case CHAIN_LIGHTNING -> {
                for (Vec3 m : marks) {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(end);
                    if (bolt != null) {
                        bolt.moveTo(m);
                        bolt.setVisualOnly(true);
                        end.addFreshEntity(bolt);
                    }
                    for (LivingEntity e : near(end, m, 3, 3, 0)) {
                        e.hurt(magic, 7);
                        for (LivingEntity o : others) {
                            if (o != e && o.isAlive() && o.distanceToSqr(e) <= 36) {
                                o.hurt(magic, 4);
                                particles(end, ParticleTypes.ELECTRIC_SPARK, o.position().add(0, 1, 0), 10, 0.4);
                            }
                        }
                    }
                }
            }
            case CONVERGENCE -> {
                for (Entity s : sources) {
                    Vec3 from = s.position().add(0, 1, 0);
                    Vec3 to = spot.add(0, 1, 0);
                    boolean blocked = end.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() == HitResult.Type.BLOCK;
                    beam(end, from, blocked ? end.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getLocation() : to);
                    if (!blocked) {
                        for (LivingEntity e : near(end, spot, 2, 2, 0)) {
                            e.hurt(end.damageSources().indirectMagic(s, s), 14);
                        }
                    }
                }
            }
        }
    }

    /** Living entities of the End level within {@code radius} (flat) and {@code height} above the spot, minus the dragons (any trial entity). */
    private static List<LivingEntity> near(ServerLevel end, Vec3 spot, double radius, double up, double down) {
        AABB box = new AABB(spot.x - radius, spot.y - 1 - down, spot.z - radius, spot.x + radius, spot.y + up, spot.z + radius);
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : end.getEntitiesOfClass(LivingEntity.class, box)) {
            if (EndFightController.elementOf(e) == null && e.isAlive()) {
                out.add(e);
            }
        }
        return out;
    }

    private static void ring(ServerLevel end, ParticleOptions type, Vec3 c, double r) {
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI * 2 / 32;
            end.sendParticles(type, c.x + Math.cos(a) * r, c.y + 0.2, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    private static void particles(ServerLevel end, ParticleOptions type, Vec3 p, int n, double spread) {
        end.sendParticles(type, p.x, p.y, p.z, n, spread, spread, spread, 0.01);
    }

    private static void beam(ServerLevel end, Vec3 from, Vec3 to) {
        int n = 24;
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.lerp(to, i / (double) n);
            end.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    private static void sound(ServerLevel end, Vec3 at, SoundEvent s, float vol) {
        end.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, vol * 4, 0.8f);
    }
}
