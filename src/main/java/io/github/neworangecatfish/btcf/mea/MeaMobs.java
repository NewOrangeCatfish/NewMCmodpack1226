package io.github.neworangecatfish.btcf.mea;

import io.github.neworangecatfish.btcf.mixin.RangedAttackGoalAccessor;
import io.github.neworangecatfish.btcf.core.mea.MeaRules;
import io.github.neworangecatfish.btcf.mixin.CreeperAccessor;
import io.github.neworangecatfish.btcf.mixin.GhastAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Applies the Mobs Enhancement Addon stats to a freshly spawned vanilla mob. Base values go on the instance, so loaded mobs keep theirs. */
public final class MeaMobs {
    private MeaMobs() {}

    /** Returns true if the mob was one of the changed kinds. */
    public static boolean apply(LivingEntity mob, int level) {
        if (mob instanceof net.minecraft.world.entity.monster.Slime slime && !(mob instanceof net.minecraft.world.entity.monster.MagmaCube)) {
            MeaSlimes.join(slime);
        }
        if (mob instanceof net.minecraft.world.entity.Mob m) {
            senses(m);
        }
        if (mob instanceof Zombie z && (mob.getType() == net.minecraft.world.entity.EntityType.ZOMBIE
                || mob.getType() == net.minecraft.world.entity.EntityType.ZOMBIE_VILLAGER)) {
            health(z, MeaRules.zombieHealth(level));
        } else if (mob instanceof Skeleton sk) {
            health(sk, MeaRules.skeletonHealth(level));
            speed(sk, MeaRules.SKELETON_SPEED);
            skeletonGear(sk, level);
        } else if (mob instanceof Witch w) {
            health(w, MeaRules.witchHealth(level));
            speed(w, MeaRules.WITCH_SPEED);
        } else if (mob.getType() == net.minecraft.world.entity.EntityType.SPIDER && mob instanceof Spider sp) {
            health(sp, MeaRules.spiderHealth(level));
            int fx = MeaRules.spiderEffect(level, mob.getRandom().nextInt(16));
            if (fx == 0) {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0, false, false));
            } else if (fx == 1) {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 0, false, false));
            } else if (fx == 2) {
                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
            }
        } else if (mob instanceof Creeper c) {
            health(c, MeaRules.creeperHealth(level));
            ((CreeperAccessor) c).btcf$setMaxSwell(MeaRules.creeperFuse(level));
            if (MeaRules.creeperCharged(level, mob.getRandom().nextInt(8))) {
                c.getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
            }
        } else if (mob instanceof Blaze b) {
            health(b, MeaRules.blazeHealth(level));
        } else if (mob instanceof Ghast g) {
            health(g, MeaRules.ghastHealth(level));
            ((GhastAccessor) g).btcf$setExplosionPower(MeaRules.ghastExplosionPower(level));
        } else if (mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss wb && ordinaryWither(wb)) {
            base(wb, Attributes.ATTACK_DAMAGE, MeaRules.WITHER_HIT_DAMAGE);
            base(wb, Attributes.ATTACK_KNOCKBACK, MeaRules.WITHER_HIT_KNOCKBACK);
        } else if (mob instanceof Silverfish s) {
            health(s, MeaRules.silverfishHealth(level));
        } else if (mob instanceof MagmaCube m) {
            health(m, MeaRules.magmaCubeHealth(m.getSize(), level));
        } else {
            return false;
        }
        return true;
    }

    /**
     * M.E.A. changes BTW's Wither only. Nightmare Mode's two bosses are their own classes, so of M.E.A. they take just the
     * longer shooting range.
     */
    static boolean ordinaryWither(net.minecraft.world.entity.boss.wither.WitherBoss wither) {
        return !(wither instanceof io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither)
                && !(wither instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither);
    }

    /** One mob in 4 senses through walls (a creeper keeps it half the time); targeting ranges grow; the mob stops staring at players. */
    static void senses(net.minecraft.world.entity.Mob mob) {
        if (mob instanceof Zombie || mob instanceof Skeleton || mob instanceof Witch || mob instanceof Creeper) {
            boolean xray = MeaRules.xray(mob.getRandom().nextInt(4));
            if (xray && mob instanceof Creeper && mob.getRandom().nextInt(2) == 0) {
                xray = false;
            }
            if (xray) {
                mob.getPersistentData().putBoolean(MeaSenses.XRAY, true);
            }
            double range = mob instanceof Creeper ? MeaRules.creeperTargetRange() : mob instanceof Witch ? MeaRules.witchTargetRange()
                    : mob instanceof Skeleton ? MeaRules.skeletonTargetRange() : 0.0;
            var follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (follow != null && range > follow.getBaseValue()) {
                follow.setBaseValue(range);
            }
        }
    }

    /** Goals and look behaviour; runs for every joining mob, also ones loaded from disk (goals are not saved). */
    public static void behaviours(net.minecraft.world.entity.Mob mob) {
        if (mob.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof MeaGoals.FleeFromExplosion)) {
            return; // this instance already has them
        }
        MeaAnimals.behaviours(mob);
        if (mob instanceof Skeleton || mob instanceof Witch) {
            mob.targetSelector.addGoal(3, new HuntVillagers(mob));
        }
        if (mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss wb && ordinaryWither(wb)) {
            wb.goalSelector.addGoal(1, new MeaGoals.WitherDash(wb));
        }
        if (mob instanceof Zombie z) {
            z.goalSelector.addGoal(1, new MeaGoals.BreakBlock(z));
        }
        if (mob instanceof Witch && !io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()) {
            shotRange(mob, MeaRules.WITCH_SHOT_RANGE); // Nightmare's 20 stays when it is on
        } else if (mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss) {
            shotRange(mob, MeaRules.WITHER_SHOT_RANGE);
        }
        if (mob instanceof net.minecraft.world.entity.PathfinderMob pm) {
            if (mob instanceof net.minecraft.world.entity.monster.AbstractSkeleton) {
                pm.goalSelector.addGoal(2, new MeaGoals.FleeFromExplosion(pm, MeaRules.FLEE_SPEED_ARMED, MeaRules.BLAST_FLEE_DISTANCE));
                pm.goalSelector.addGoal(3, new MeaGoals.FleeFromWeakness(pm, MeaRules.FLEE_SPEED_ARMED, MeaRules.SKELETON_FLEE_DISTANCE, MeaRules.SKELETON_FLEE_HEALTH));
                pm.goalSelector.addGoal(4, new MeaGoals.BreakTorch(pm));
                pm.goalSelector.addGoal(3, new MeaGoals.KeepDistance(pm, 1.0, MeaRules.SKELETON_KEEP_DISTANCE, MeaRules.SKELETON_KEEP_HEALTH));
            } else if (mob instanceof Witch || mob instanceof net.minecraft.world.entity.npc.Villager
                    || mob instanceof net.minecraft.world.entity.animal.Pig) {
                pm.goalSelector.addGoal(1, new MeaGoals.FleeFromExplosion(pm, mob instanceof Witch ? MeaRules.FLEE_SPEED_ARMED
                        : mob instanceof net.minecraft.world.entity.animal.Pig ? MeaRules.FLEE_SPEED_PIG : MeaRules.FLEE_SPEED_VILLAGER,
                        MeaRules.BLAST_FLEE_DISTANCE));
                if (mob instanceof net.minecraft.world.entity.npc.Villager) {
                    pm.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(pm,
                            net.minecraft.world.entity.monster.AbstractSkeleton.class, (float) MeaRules.VILLAGER_AVOID_RANGE,
                            MeaRules.VILLAGER_AVOID_SPEED_FAR, MeaRules.VILLAGER_AVOID_SPEED_NEAR));
                    pm.goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(pm, Witch.class,
                            (float) MeaRules.VILLAGER_AVOID_RANGE, MeaRules.VILLAGER_AVOID_SPEED_FAR, MeaRules.VILLAGER_AVOID_SPEED_NEAR));
                }
                if (mob instanceof Witch) {
                    pm.goalSelector.addGoal(3, new MeaGoals.KeepDistance(pm, 1.0, MeaRules.WITCH_KEEP_DISTANCE, MeaRules.WITCH_KEEP_HEALTH));
                }
            }
        }
        if (mob instanceof Zombie || mob instanceof Skeleton || mob instanceof Witch || mob instanceof Creeper
                || mob instanceof net.minecraft.world.entity.animal.Cow || mob instanceof net.minecraft.world.entity.animal.Pig
                || mob instanceof net.minecraft.world.entity.animal.Sheep) {
            for (var wrapped : new java.util.ArrayList<>(mob.goalSelector.getAvailableGoals())) {
                if (wrapped.getGoal() instanceof net.minecraft.world.entity.ai.goal.LookAtPlayerGoal) {
                    mob.goalSelector.removeGoal(wrapped.getGoal());
                }
            }
        }
    }

    private static void shotRange(net.minecraft.world.entity.Mob mob, float range) {
        for (var wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof net.minecraft.world.entity.ai.goal.RangedAttackGoal goal) {
                ((RangedAttackGoalAccessor) goal).btcf$setAttackRadius(range);
                ((RangedAttackGoalAccessor) goal).btcf$setAttackRadiusSqr(range * range);
            }
        }
    }

    private static void base(LivingEntity mob, net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        var attr = mob.getAttribute(attribute);
        if (attr != null) {
            attr.setBaseValue(value);
        }
    }

    private static void speed(LivingEntity mob, double value) {
        var attr = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null) {
            attr.setBaseValue(value);
        }
    }

    /** Hunts villagers within 24 blocks (skeletons and witches). */
    public static final class HuntVillagers extends net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<net.minecraft.world.entity.npc.Villager> {
        public HuntVillagers(net.minecraft.world.entity.Mob mob) {
            super(mob, net.minecraft.world.entity.npc.Villager.class, true);
        }

        @Override
        protected double getFollowDistance() {
            return MeaRules.VILLAGER_HUNT_RANGE;
        }
    }

    private static void health(LivingEntity mob, double value) {
        var attr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            attr.setBaseValue(value);
            mob.setHealth((float) value);
        }
    }

    /** One skeleton in 8 holds a melee weapon instead of a bow; a bow comes with 2 to 15 uses left. */
    static void skeletonGear(Skeleton sk, int level) {
        if (MeaRules.skeletonMelee(sk.getRandom().nextInt(8))) {
            ItemStack weapon;
            if (MeaRules.meleeIsAxe(sk.getRandom().nextInt(4))) {
                weapon = new ItemStack(Items.STONE_AXE);
            } else {
                var club = ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "bone_club"));
                weapon = new ItemStack(club != null && club != Items.AIR ? club : Items.STONE_AXE);
            }
            sk.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            sk.setDropChance(EquipmentSlot.MAINHAND, 0.99F);
            return;
        }
        ItemStack hand = sk.getItemBySlot(EquipmentSlot.MAINHAND);
        if (hand.is(Items.BOW)) {
            int uses = 2 + sk.getRandom().nextInt(MeaRules.bowUsesBound(level));
            hand.setDamageValue(Math.max(0, hand.getMaxDamage() - uses));
        }
    }
}
