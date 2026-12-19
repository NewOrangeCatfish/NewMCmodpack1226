package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.mixin.MobXpAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;

/**
 * Applies the stage-scaled base stats of Nightmare Mode to a freshly spawned vanilla mob (numbers in {@link MobScaling}).
 * Base values are set on the instance, so loaded mobs keep what they had.
 */
public final class NightmareMobs {
    private NightmareMobs() {}

    /** Returns true if the mob was one of the scaled kinds. */
    public static boolean apply(LivingEntity mob, int p, boolean bm) {
        if (mob instanceof ZombifiedPiglin) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.pigmanHealth(p));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.pigmanDamage(p));
        } else if (mob instanceof Zombie) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.zombieHealth(p, bm));
            set(mob, Attributes.ARMOR, MobScaling.zombieArmor(p, bm));
            set(mob, Attributes.KNOCKBACK_RESISTANCE, MobScaling.zombieKnockbackResistance(p, bm));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.zombieDamage(p));
        } else if (mob instanceof WitherSkeleton) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.witherSkeletonHealth(p));
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.skeletonFollowRange(p, bm));
        } else if (mob instanceof Skeleton) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.skeletonHealth(p, bm));
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.skeletonFollowRange(p, bm));
        } else if (mob instanceof Creeper) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.creeperHealth(p, bm));
            scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.CREEPER_SPEED_FACTOR);
            maybeCharge((Creeper) mob, p, bm);
            if (mob.getRandom().nextInt(MobScaling.creeperSpeedOdds(p)) == 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
        } else if (mob instanceof Spider spider) {
            boolean jungle = spider instanceof io.github.neworangecatfish.btcf.mob.JungleSpider;
            set(mob, Attributes.MAX_HEALTH, jungle ? MobScaling.jungleSpiderHealth(p, bm) : MobScaling.spiderHealth(p, bm));
            if (p > 0 && !(spider instanceof CaveSpider) && !jungle) {
                set(mob, Attributes.ATTACK_DAMAGE, MobScaling.spiderDamage(p, bm));
                scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.SPIDER_SPEED_FACTOR);
            }
            if (!jungle && mob.getRandom().nextInt(MobScaling.spiderInvisibleOdds(p)) == 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
        } else if (mob instanceof EnderMan) {
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.endermanDamage(p, bm));
        } else {
            return false;
        }
        mob.setHealth(mob.getMaxHealth());
        return true;
    }

    /**
     * Nightmare Mode charges creepers: always in the Nether after the Nether was reached (and in the End), else with chance
     * 0.15 + 0.03 per stage past hardmode; on a Blood Moon one creeper in six is charged anyway.
     */
    private static void maybeCharge(Creeper creeper, int p, boolean bm) {
        boolean charge = false;
        Level level = creeper.level();
        if (p > 0) {
            if (level.dimension() == Level.NETHER || level.dimension() == Level.END) {
                charge = true;
            } else {
                charge = creeper.getRandom().nextDouble() < MobScaling.creeperChargeChance(p);
            }
        }
        if (!charge && bm) {
            charge = creeper.getRandom().nextInt(6) == 0;
        }
        if (charge) {
            creeper.getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
        }
    }

    /** True if a new plain skeleton should be a wither skeleton instead (Blood Moon 1 in 16, after the Wither 1 in 10). */
    public static boolean shouldBeWitherSkeleton(net.minecraft.util.RandomSource random, int p, boolean bm) {
        int odds = MobScaling.witherSkeletonOdds(p, bm);
        return odds > 0 && random.nextInt(odds) == 0;
    }

    /** Spawns a wither skeleton where {@code skeleton} stands and removes the skeleton. */
    public static net.minecraft.world.entity.monster.WitherSkeleton replaceWithWitherSkeleton(Skeleton skeleton, ServerLevel level) {
        net.minecraft.world.entity.monster.WitherSkeleton wither = EntityType.WITHER_SKELETON.create(level);
        wither.moveTo(skeleton.getX(), skeleton.getY(), skeleton.getZ(), skeleton.getYRot(), skeleton.getXRot());
        DifficultyInstance difficulty = level.getCurrentDifficultyAt(skeleton.blockPosition());
        wither.finalizeSpawn(level, difficulty, MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(wither);
        skeleton.discard();
        return wither;
    }

    /** Blast radius of a creeper right now (the mixin on {@code Creeper.explodeCreeper} uses it): stage radius, doubled when charged. */
    public static float blastRadius(Creeper creeper) {
        float radius = (float) MobScaling.creeperBlastRadius(NightmareState.stage().progress(), NightmareState.bloodMoon())
                * (creeper.isPowered() ? 2.0F : 1.0F);
        NightmareState.lastCreeperBlast = radius;
        return radius;
    }

    /** Blood Moon mobs give 20 experience, 40 after the Wither (vanilla 5). */
    public static void applyXp(Mob mob, int p, boolean bm) {
        if (mob instanceof Monster && bm) {
            ((MobXpAccessor) mob).btcf$setXpReward(MobScaling.bloodMoonXp(p, true));
        }
    }

    private static void set(LivingEntity mob, Attribute attribute, double value) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst != null) {
            inst.setBaseValue(value);
        }
    }

    private static void scale(LivingEntity mob, Attribute attribute, double factor) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst != null) {
            inst.setBaseValue(inst.getBaseValue() * factor);
        }
    }

    /** Number of gold armour pieces a player wears. */
    public static int goldArmorPieces(net.minecraft.world.entity.player.Player player) {
        int n = 0;
        for (net.minecraft.world.item.ItemStack stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof net.minecraft.world.item.ArmorItem armor
                    && armor.getMaterial() == net.minecraft.world.item.ArmorMaterials.GOLD) {
                n++;
            }
        }
        return n;
    }

    /**
     * Zombified piglins notice a player within 8 blocks (30 on a Blood Moon); every gold armour piece halves that range.
     * Returns true if the piglin turned on the player.
     */
    public static boolean pigmanConsider(ZombifiedPiglin piglin, net.minecraft.world.entity.player.Player player, boolean bm) {
        if (piglin.getTarget() != null || player.getAbilities().invulnerable || player.isSpectator()) {
            return false;
        }
        double range = io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.pigmanAggroRange(goldArmorPieces(player), bm);
        if (player.distanceToSqr(piglin) > range * range) {
            return false;
        }
        piglin.setTarget(player);
        piglin.setPersistentAngerTarget(player.getUUID());
        piglin.startPersistentAngerTimer();
        return true;
    }
}
