package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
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

    /**
     * The variant of a skeleton born in an eclipse, from a roll of 0 to 5: plain, wither (the caller swaps the mob), ice,
     * fire, ender, jungle, each one time in six.
     */
    public static SkeletonVariant eclipseVariant(int roll) {
        return switch (roll) {
            case 2 -> SkeletonVariant.ICE;
            case 3 -> SkeletonVariant.FIRE;
            case 4 -> SkeletonVariant.ENDER;
            case 5 -> SkeletonVariant.JUNGLE;
            default -> SkeletonVariant.NONE;
        };
    }

    /** Puts a variant on a skeleton that did not spawn the normal way. */
    public static void force(Skeleton skeleton, SkeletonVariant v, int p) {
        set(skeleton, v);
        applyStats(skeleton, v, p);
    }

    /** Rolls the variant of a new plain skeleton, stores it and returns it (call before {@code NightmareMobs.apply}). */
    public static SkeletonVariant assign(Skeleton skeleton, int p, boolean bm) {
        SkeletonVariant existing = of(skeleton);
        if (existing == SkeletonVariant.DROWNED || existing == SkeletonVariant.MELTED) {
            return existing; // a zombie turned into this skeleton, keep what it is
        }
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
                NightmareMobs.setBase(skeleton, Attributes.MAX_HEALTH,
                        SkeletonVariant.enderHealth(p, NightmareMobs.isEclipsed(skeleton)));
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
            case MELTED -> {
                NightmareMobs.setBase(skeleton, Attributes.MAX_HEALTH, SkeletonVariant.MELTED_HEALTH);
                NightmareMobs.setBase(skeleton, Attributes.MOVEMENT_SPEED, SkeletonVariant.MELTED_SPEED);
                NightmareMobs.setBase(skeleton, Attributes.FOLLOW_RANGE, SkeletonVariant.MELTED_FOLLOW_RANGE);
            }
            default -> { }
        }
        skeleton.setHealth(skeleton.getMaxHealth());
        skeleton.reassessWeaponGoal();
    }

    /** True for the two skeletons that a dying zombie turns into (their tag is set before they join the level). */
    public static boolean isConverted(net.minecraft.world.entity.Entity skeleton) {
        SkeletonVariant v = of(skeleton);
        return v == SkeletonVariant.DROWNED || v == SkeletonVariant.MELTED;
    }

    /**
     * A plain zombie that would die of drowning or lava turns into a skeleton instead (Nightmare Mode): a drowned skeleton that
     * cannot drown, or a melted one that sets its attackers alight. It keeps its gear and its target.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGH)
    public static void zombieSinks(LivingHurtEvent e) {
        if (!NightmareState.enabled() || e.getEntity().getType() != EntityType.ZOMBIE || e.getEntity().level().isClientSide
                || e.getAmount() < e.getEntity().getHealth()) {
            return;
        }
        boolean lava = e.getSource().is(net.minecraft.world.damagesource.DamageTypes.LAVA);
        if (lava || e.getSource().is(net.minecraft.world.damagesource.DamageTypes.DROWN)) {
            e.setCanceled(true);
            transformZombie((net.minecraft.world.entity.monster.Zombie) e.getEntity(), lava);
        }
    }

    /** Replaces {@code zombie} by a drowned (or melted, if {@code lava}) skeleton in the same place. Returns it, or null if it could not be made. */
    public static Skeleton transformZombie(net.minecraft.world.entity.monster.Zombie zombie, boolean lava) {
        if (!(zombie.level() instanceof ServerLevel level)) {
            return null;
        }
        Skeleton skeleton = lava ? io.github.neworangecatfish.btcf.mob.BtcfMobs.INFERNO.get().create(level)
                : io.github.neworangecatfish.btcf.mob.BtcfMobs.DROWNED_SKELETON.get().create(level);
        if (skeleton == null) {
            return null;
        }
        SkeletonVariant v = lava ? SkeletonVariant.MELTED : SkeletonVariant.DROWNED;
        int p = NightmareState.stage().progress();
        skeleton.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getYRot(), zombie.getXRot());
        set(skeleton, v);
        applyStats(skeleton, v, p);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            skeleton.setItemSlot(slot, zombie.getItemBySlot(slot));
            // keep the zombie's chance: gear it could never drop must not fall from the skeleton either
            skeleton.setDropChance(slot, dropChance(zombie, slot));
        }
        NightmareMobs.setBase(skeleton, Attributes.FOLLOW_RANGE, v == SkeletonVariant.MELTED ? SkeletonVariant.MELTED_FOLLOW_RANGE : SkeletonVariant.CONVERTED_FOLLOW_RANGE);
        if (zombie.getTarget() != null) {
            skeleton.setTarget(zombie.getTarget());
        }
        level.addFreshEntity(skeleton);
        skeleton.setHealth((float) SkeletonVariant.convertedHealth(skeleton.getMaxHealth(), zombie.getRandom().nextInt(7), p));
        zombie.discard();
        return skeleton;
    }

    /** A mob's drop chance for one slot, read from its save data ({@code Mob.getEquipmentDropChance} is protected). */
    public static float dropChance(net.minecraft.world.entity.Mob mob, EquipmentSlot slot) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        mob.saveWithoutId(tag);
        boolean hand = slot.getType() == EquipmentSlot.Type.HAND;
        net.minecraft.nbt.ListTag list = tag.getList(hand ? "HandDropChances" : "ArmorDropChances", net.minecraft.nbt.Tag.TAG_FLOAT);
        return slot.getIndex() < list.size() ? list.getFloat(slot.getIndex()) : 0.085F;
    }

    /** A melted skeleton sets whoever hits it on fire (1 time in 2). */
    @SubscribeEvent
    public static void meltedBurns(LivingHurtEvent e) {
        if (e.getEntity() instanceof Skeleton s && !s.level().isClientSide && NightmareState.enabled() && of(s) == SkeletonVariant.MELTED
                && e.getSource().getEntity() instanceof LivingEntity attacker && s.getRandom().nextBoolean()) {
            attacker.setSecondsOnFire(SkeletonVariant.meltedBurnSeconds(NightmareState.stage().progress(), s.getRandom().nextInt(3)));
        }
    }

    /** Snowballs hurt an Inferno for 3 (the source clearly means this; its check on the damage source's entity can never be true). */
    @SubscribeEvent
    public static void snowballHurtsInferno(LivingHurtEvent e) {
        if (e.getEntity() instanceof Skeleton s && !s.level().isClientSide && NightmareState.enabled() && of(s) == SkeletonVariant.MELTED
                && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Snowball) {
            e.setAmount(Math.max(e.getAmount(), SkeletonVariant.SNOWBALL_DAMAGE));
        }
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
                && (e.getSource().is(DamageTypeTags.IS_FIRE)
                    || of(s) == SkeletonVariant.DROWNED && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.DROWN))) {
            e.setCanceled(true);
        }
    }

    /**
     * Nightmare Mode (EntitySkeletonMixin.chanceToSetArrowOnFire, MIT): a skeleton's arrow flies alight 3 plus 2 per stage
     * times in 60 (the bound shrinks under NITE, never below 20). Ender and ice skeletons shoot no burning arrows. An arrow
     * that does not catch hits harder by world stage instead ({@link MobScaling#skeletonArrowHit}).
     */
    @SubscribeEvent
    public static void onArrowShot(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || e.loadedFromDisk() || !NightmareState.enabled()
                || !(e.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof AbstractSkeleton s)) {
            return;
        }
        SkeletonVariant v = of(s);
        int p = NightmareState.stage().progress();
        double nite = NiteMode.mobMultiplier(s);
        int bound = (int) Math.max(60.0 / nite, 20.0);
        if (v != SkeletonVariant.ENDER && v != SkeletonVariant.ICE && s.getRandom().nextInt(bound) < 3 + p * 2) {
            arrow.setSecondsOnFire(400);
        } else {
            arrow.setBaseDamage(MobScaling.skeletonArrowBaseDamage(p) * nite);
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
