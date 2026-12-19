package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import net.minecraft.world.entity.LivingEntity;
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
        } else if (mob instanceof Spider spider) {
            boolean jungle = spider instanceof io.github.neworangecatfish.btcf.mob.JungleSpider;
            set(mob, Attributes.MAX_HEALTH, jungle ? MobScaling.jungleSpiderHealth(p, bm) : MobScaling.spiderHealth(p, bm));
            if (p > 0 && !(spider instanceof CaveSpider) && !jungle) {
                set(mob, Attributes.ATTACK_DAMAGE, MobScaling.spiderDamage(p, bm));
                scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.SPIDER_SPEED_FACTOR);
            }
        } else if (mob instanceof EnderMan) {
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.endermanDamage(p, bm));
        } else {
            return false;
        }
        mob.setHealth(mob.getMaxHealth());
        return true;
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
}
