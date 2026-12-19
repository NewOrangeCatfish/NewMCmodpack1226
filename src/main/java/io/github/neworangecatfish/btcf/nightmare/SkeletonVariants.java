package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode skeleton variants on plain skeletons, kept in the persistent data tag {@code btcf_nm_variant} (the ordinal of
 * {@link SkeletonVariant}). Ice slows, ender teleports to what it hits, jungle slows and poisons or blinds, supercritical
 * blasts on impact, lightning calls a bolt, fire shoots small fireballs and burns. No variant skins yet (needs a playtest and art).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SkeletonVariants {
    public static final String TAG = "btcf_nm_variant";

    private SkeletonVariants() {}

    public static SkeletonVariant of(net.minecraft.world.entity.Entity skeleton) {
        int i = skeleton.getPersistentData().getInt(TAG);
        SkeletonVariant[] all = SkeletonVariant.values();
        return i > 0 && i < all.length ? all[i] : SkeletonVariant.NONE;
    }

    public static void set(net.minecraft.world.entity.Entity skeleton, SkeletonVariant v) {
        skeleton.getPersistentData().putInt(TAG, v.ordinal());
    }

    /** Rolls the variant of a new plain skeleton, stores it and returns it (call before {@code NightmareMobs.apply}). */
    public static SkeletonVariant assign(Skeleton skeleton, int p, boolean bm) {
        Level level = skeleton.level();
        BlockPos pos = skeleton.blockPosition();
        var biome = level.getBiome(pos);
        double[] draws = new double[6];
        for (int i = 0; i < draws.length; i++) {
            draws[i] = skeleton.getRandom().nextDouble();
        }
        if (!NightmareState.moreVariants()) {
            draws[3] = 1.0; // jungle, supercritical and lightning need the challenge config More Variants
            draws[4] = 1.0;
            draws[5] = 1.0;
        }
        SkeletonVariant v = SkeletonVariant.pick(p, bm ? 1.5 : 1.0, level.dimension() == Level.NETHER, biome.is(BiomeTags.IS_JUNGLE),
                biome.is(Biomes.DESERT), level.isRaining(), level.isThundering(), draws, NightmareState.evolvedMobs());
        set(skeleton, v);
        return v;
    }

    /** Stats of the variant, applied after the stage scaling. */
    public static void applyStats(Skeleton skeleton, SkeletonVariant v, int p) {
        switch (v) {
            case ENDER -> {
                NightmareMobs.setBase(skeleton, Attributes.MAX_HEALTH, SkeletonVariant.enderHealth(p));
                NightmareMobs.setBase(skeleton, Attributes.ARMOR, SkeletonVariant.ENDER_ARMOR);
            }
            case FIRE -> {
                NightmareMobs.setBase(skeleton, Attributes.ARMOR, SkeletonVariant.FIRE_ARMOR);
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (slot.getType() == EquipmentSlot.Type.ARMOR) {
                        skeleton.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
                    }
                }
            }
            case LIGHTNING -> {
                NightmareMobs.setBase(skeleton, Attributes.MAX_HEALTH, SkeletonVariant.LIGHTNING_HEALTH);
                NightmareMobs.setBase(skeleton, Attributes.FOLLOW_RANGE, SkeletonVariant.LIGHTNING_FOLLOW_RANGE);
            }
            default -> { }
        }
        skeleton.setHealth(skeleton.getMaxHealth());
    }

    /** Fire skeletons burn all the time unless in water; every skeleton ignores fire damage. */
    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof Skeleton s && !s.level().isClientSide && NightmareState.enabled()
                && of(s) == SkeletonVariant.FIRE && s.tickCount % 20 == 0 && !s.isInWater()) {
            s.setSecondsOnFire(100);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof AbstractSkeleton s && !s.level().isClientSide && NightmareState.enabled()
                && e.getSource().is(DamageTypeTags.IS_FIRE)) {
            e.setCanceled(true);
        }
    }

    /** Arrow effects of the variants: the arrow came from a variant skeleton and hit a living thing. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity hit = e.getEntity();
        if (hit.level().isClientSide || !NightmareState.enabled() || !(e.getSource().getDirectEntity() instanceof AbstractArrow)
                || !(e.getSource().getEntity() instanceof Skeleton skeleton)) {
            return;
        }
        arrowHit(skeleton, of(skeleton), hit);
    }

    public static void arrowHit(Skeleton skeleton, SkeletonVariant v, LivingEntity hit) {
        ServerLevel level = (ServerLevel) hit.level();
        switch (v) {
            case ICE -> {
                hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
                hit.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 140, 0));
            }
            case ENDER -> skeleton.teleportTo(hit.getX(), hit.getY(), hit.getZ());
            case JUNGLE -> {
                if (!hit.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    if (skeleton.getRandom().nextFloat() < 0.75F) {
                        hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3));
                    }
                } else {
                    int i = skeleton.getRandom().nextInt(4);
                    if (i == 0) {
                        hit.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                    } else if (i == 1) {
                        hit.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                    }
                }
            }
            case SUPERCRITICAL -> level.explode(skeleton, hit.getX(), hit.getY(), hit.getZ(), 1.2F, hit.isOnFire() && !level.isRainingAt(hit.blockPosition()),
                    Level.ExplosionInteraction.MOB);
            case LIGHTNING -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(hit.getX(), hit.getY(), hit.getZ());
                    level.addFreshEntity(bolt);
                }
            }
            default -> { }
        }
    }

    /**
     * Fire skeletons shoot small fireballs instead of arrows: three spread out (offset -2, 0, 2) in Nightmare Mode.
     * Returns true if the shot was handled (the mixin then cancels the arrow).
     */
    public static boolean shootFireballs(AbstractSkeleton skeleton, LivingEntity target) {
        if (!NightmareState.enabled() || !(skeleton instanceof Skeleton) || of(skeleton) != SkeletonVariant.FIRE || skeleton.level().isClientSide) {
            return false;
        }
        for (int i = -2; i <= 2; i += 2) {
            double dx = target.getX() - skeleton.getX() + i;
            double dy = target.getY(0.5D) - skeleton.getY(0.5D);
            double dz = target.getZ() - skeleton.getZ() + i;
            SmallFireball ball = new SmallFireball(skeleton.level(), skeleton, dx, dy, dz);
            ball.setPos(ball.getX(), skeleton.getY(0.5D) + 0.5D, ball.getZ());
            skeleton.level().addFreshEntity(ball);
        }
        return true;
    }
}
