package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseBeastRules;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode blazes. Half of them are Shadow Blazes: invisible, they never shoot and come in to hit. In an eclipse half are
 * Water Blazes, which throw squids, and the rest throw large fireballs. Every blaze lunges now and then.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareBlazes {
    public static final String VARIANT = "btcf_nm_blaze";
    public static final int SHADOW = 1;
    public static final int WATER = 2;
    public static final float SHADOW_BLOW = 4.0F;
    private static final String DASH = "btcf_nm_blaze_dash";

    private NightmareBlazes() {}

    public static int variant(Entity blaze) {
        return blaze.getPersistentData().getInt(VARIANT);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !NightmareState.enabled()) {
            return;
        }
        if (e.getEntity() instanceof Blaze blaze && blaze.getType() == EntityType.BLAZE) {
            if (NightmareMobs.isEclipsed(blaze) || EclipseBeasts.eclipsed(blaze)) {
                boolean water = blaze.getRandom().nextBoolean();
                become(blaze, water ? WATER : 0);
                var health = blaze.getAttribute(Attributes.MAX_HEALTH);
                health.setBaseValue(health.getBaseValue() + (water ? 20.0 : 10.0));
                blaze.setHealth(blaze.getMaxHealth());
            } else if (blaze.getRandom().nextBoolean()) {
                become(blaze, SHADOW);
            }
        } else if (e.getEntity() instanceof SmallFireball ball && ball.getOwner() instanceof Blaze blaze
                && e.getLevel() instanceof ServerLevel level && replaceShot(level, blaze, ball)) {
            e.setCanceled(true);
        }
    }

    public static void become(Blaze blaze, int variant) {
        blaze.getPersistentData().putInt(VARIANT, variant);
        if (variant == SHADOW) {
            blaze.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0));
        } else if (variant == WATER) {
            blaze.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, MobEffectInstance.INFINITE_DURATION, 0));
        }
    }

    /** What flies instead of a small fireball. True when the small fireball should not appear. */
    public static boolean replaceShot(ServerLevel level, Blaze blaze, SmallFireball ball) {
        if (variant(blaze) == SHADOW) {
            return true;
        }
        if (!(blaze.getTarget() instanceof Player target) || target.isCreative() || !NightmareMobs.isEclipsed(blaze)) {
            return false;
        }
        if (variant(blaze) == WATER) {
            Squid squid = EntityType.SQUID.create(level);
            if (squid == null) {
                return false;
            }
            var rand = blaze.getRandom();
            double dx = (rand.nextBoolean() ? -1 : 1) * (rand.nextInt(3) + 2);
            double dy = ((rand.nextBoolean() ? -1 : 1) * (rand.nextInt(3) + 2)) / 4.0;
            double dz = (rand.nextBoolean() ? -1 : 1) * (rand.nextInt(3) + 2);
            squid.moveTo(blaze.getX() + dx, blaze.getEyeY() + dy, blaze.getZ() + dz, blaze.getYRot(), 0.0F);
            squid.getPersistentData().putBoolean(NightmareMobs.ECLIPSED, true);
            squid.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, MobEffectInstance.INFINITE_DURATION, 0));
            level.addFreshEntity(squid);
            return true;
        }
        Vec3 to = new Vec3(target.getX() - blaze.getX(), target.getY(0.5) - blaze.getY(0.5) - 0.5, target.getZ() - blaze.getZ()).normalize();
        LargeFireball big = new LargeFireball(level, blaze, to.x, to.y, to.z, 1);
        big.setPos(big.getX(), blaze.getY(0.5) + 0.5, big.getZ());
        level.playSound(null, blaze.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.8F);
        level.addFreshEntity(big);
        return true;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Blaze blaze && blaze.getType() == EntityType.BLAZE && !blaze.level().isClientSide()
                && !blaze.isNoAi() && NightmareState.enabled()) {
            tick(blaze);
        }
    }

    public static void tick(Blaze blaze) {
        LivingEntity target = blaze.getTarget();
        if (target == null) {
            return;
        }
        double distSq = blaze.distanceToSqr(target);
        double range = blaze.getAttributeValue(Attributes.FOLLOW_RANGE);
        if (distSq > range * range + 124.0) {
            blaze.setTarget(null);
            return;
        }
        boolean shadow = variant(blaze) == SHADOW;
        // the vanilla attack goal hovers and shoots; a shadow blaze has to come in
        if (shadow && distSq > 4.0) {
            blaze.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
        }
        boolean dark = NightmareMobs.isEclipsed(blaze);
        int threshold = EclipseBeastRules.dashThreshold(dark);
        int timer = blaze.getPersistentData().getInt(DASH);
        if (dark && distSq < 49.0) {
            timer += 3;
        }
        timer = Math.min(timer + 1, threshold);
        if (timer == threshold) {
            dash(blaze, target, dark && distSq < 49.0 && !shadow);
            timer = 0;
        } else if (timer > threshold - 20) {
            blaze.setDeltaMovement(Vec3.ZERO);
        }
        blaze.getPersistentData().putInt(DASH, timer);
    }

    /** The rest between a blaze's volleys (vanilla 100): 50 for an eclipsed one that carries no potion effect. */
    public static int volleyRest(Blaze blaze, int vanilla) {
        return NightmareState.enabled() && NightmareMobs.isEclipsed(blaze) && blaze.getActiveEffects().isEmpty() ? vanilla / 2 : vanilla;
    }

    /**
     * A Shadow Blaze's blow is its last: it leaves a creeper where it was. The blow itself does 4 (see {@link #onShadowHurt}).
     */
    @SubscribeEvent
    public static void onShadowHit(LivingAttackEvent e) {
        if (e.getSource().getDirectEntity() instanceof Blaze blaze && blaze.getType() == EntityType.BLAZE && variant(blaze) == SHADOW
                && e.getEntity() instanceof Player && blaze.isAlive() && !blaze.isRemoved()
                && blaze.level() instanceof ServerLevel level && NightmareState.enabled()) {
            Creeper bomb = EntityType.CREEPER.create(level);
            if (bomb == null) {
                return;
            }
            bomb.moveTo(blaze.getX(), blaze.getY(), blaze.getZ(), blaze.getYRot(), blaze.getXRot());
            level.addFreshEntity(bomb);
            blaze.discard();
        }
    }

    @SubscribeEvent
    public static void onShadowHurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof Blaze blaze && variant(blaze) == SHADOW && e.getEntity() instanceof Player
                && NightmareState.enabled()) {
            e.setAmount(SHADOW_BLOW);
        }
    }

    /** A hop toward the target, or away from it for an eclipsed blaze that was too close. */
    public static void dash(Blaze blaze, LivingEntity target, boolean away) {
        Vec3 d = new Vec3(target.getX() - blaze.getX(), target.getY() - blaze.getY(), target.getZ() - blaze.getZ());
        if (away) {
            d = new Vec3(d.x * -1.5, -d.y, d.z * -1.5);
        }
        Vec3 n = d.normalize();
        blaze.setDeltaMovement(n.x * 0.12, n.y * 0.18 + 0.4 + blaze.getRandom().nextFloat() * 0.2, n.z * 0.12);
        blaze.hasImpulse = true;
    }
}
