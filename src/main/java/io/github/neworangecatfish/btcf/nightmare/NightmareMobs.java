package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.core.nightmare.EclipseRules;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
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
        if (mob instanceof io.github.neworangecatfish.btcf.mite.MiteMob) {
            return false; // the mobs after MITE keep their own health and damage
        }
        if (mob instanceof ZombifiedPiglin) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.pigmanHealth(p));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.pigmanDamage(p));
            if (NightmareState.hell()) {
                set(mob, Attributes.MOVEMENT_SPEED, NightmareRules.hellPiglinSpeed(mob.getRandom().nextInt(100)));
            }
        } else if (mob instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.shadowZombieHealth(p, bm));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.shadowZombieDamage(p));
            set(mob, Attributes.MOVEMENT_SPEED, MobScaling.shadowZombieSpeed(bm));
        } else if (mob instanceof io.github.neworangecatfish.btcf.mob.ZombieImposter) {
            // an Imposter gets its stats from the Faux Villager that made it (ZombieImposter.applyStage)
            mob.getPersistentData();
        } else if (mob instanceof io.github.neworangecatfish.btcf.mob.StoneZombie) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.stoneZombieHealth(p, bm, NightmareState.eclipse()));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.zombieDamage(p));
        } else if (mob instanceof io.github.neworangecatfish.btcf.mob.BloodZombie) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.bloodZombieHealth(p));
        } else if (mob instanceof Zombie) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.zombieHealth(p, bm));
            set(mob, Attributes.ARMOR, MobScaling.zombieArmor(p, bm));
            set(mob, Attributes.KNOCKBACK_RESISTANCE, MobScaling.zombieKnockbackResistance(p, bm));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.zombieDamage(p));
        } else if (mob instanceof WitherSkeleton) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.witherSkeletonHealth(p));
            set(mob, Attributes.MOVEMENT_SPEED, MobScaling.skeletonSpeed(p, true));
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.skeletonFollowRange(p, bm));
        } else if (mob instanceof Skeleton) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.skeletonHealth(p, bm));
            set(mob, Attributes.MOVEMENT_SPEED, MobScaling.skeletonSpeed(p, false));
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.skeletonMeleeDamage(p));
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.skeletonFollowRange(p, bm));
        } else if (mob instanceof Creeper) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.creeperHealth(p, bm));
            if (mob instanceof io.github.neworangecatfish.btcf.mob.FireCreeper) {
                set(mob, Attributes.FOLLOW_RANGE, io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.fireCreeperFollowRange(p));
            } else if (!(mob instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper)) {
                scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.CREEPER_SPEED_FACTOR);
            }
            int chargeMode = mob instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper nc ? nc.chargeMode() : 0;
            if (chargeMode == 1) {
                ((Creeper) mob).getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
            } else if (chargeMode == 0) {
                maybeCharge((Creeper) mob, p, bm);
            }
            if (mob.getRandom().nextInt(MobScaling.creeperSpeedOdds(p)) == 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
            if (mob instanceof io.github.neworangecatfish.btcf.mob.NightmareCreeper nc) {
                nc.applyNightmareStats(p, bm);
            }
        } else if (mob instanceof Spider spider) {
            boolean jungle = spider instanceof io.github.neworangecatfish.btcf.mob.JungleSpider;
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.spiderFollowRange(p));
            set(mob, Attributes.MAX_HEALTH, jungle ? MobScaling.jungleSpiderHealth(p) : MobScaling.spiderHealth(p, bm));
            if (p > 0 && !(spider instanceof CaveSpider) && !jungle) {
                set(mob, Attributes.ATTACK_DAMAGE, MobScaling.spiderDamage(p, bm));
                scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.SPIDER_SPEED_FACTOR);
            } else if (!jungle && !(spider instanceof CaveSpider)) {
                scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.SPIDER_EARLY_SPEED_FACTOR);
            }
            if (RandomEvents.is(io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.Event.SPIDER_RAIN)) {
                addBase(mob, Attributes.MAX_HEALTH, io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.SPIDER_RAIN_HEALTH);
                set(mob, Attributes.FOLLOW_RANGE, io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules.SPIDER_RAIN_RANGE);
            }
            if (!jungle && mob.getRandom().nextInt(MobScaling.spiderInvisibleOdds(p)) == 0) {
                mob.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            }
        } else if (mob instanceof net.minecraft.world.entity.monster.Witch) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.witchHealth(p, bm));
            set(mob, Attributes.FOLLOW_RANGE, MobScaling.WITCH_FOLLOW_RANGE);
            scale(mob, Attributes.MOVEMENT_SPEED, MobScaling.WITCH_SPEED_FACTOR);
        } else if (mob instanceof net.minecraft.world.entity.monster.Ghast ghast) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.ghastHealth(p));
            GhastRules.applySpawn(ghast, bm);
        } else if (mob instanceof EnderMan) {
            set(mob, Attributes.ATTACK_DAMAGE, MobScaling.endermanDamage(p, bm));
            set(mob, Attributes.MAX_HEALTH, MobScaling.endermanHealth(p));
            set(mob, Attributes.MOVEMENT_SPEED, MobScaling.endermanSpeed(p, bm));
        } else if (mob instanceof net.minecraft.world.entity.animal.MushroomCow) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.MOOSHROOM_HEALTH);
        } else if (mob instanceof net.minecraft.world.entity.monster.Blaze) {
            set(mob, Attributes.MAX_HEALTH, MobScaling.blazeHealth(p)); // over M.E.A.'s 20 and 24, the owner's choice
        } else if (mob instanceof net.minecraft.world.entity.monster.Silverfish) {
            mob.getPersistentData(); // no stage stats; they only take the eclipse mark below
        } else {
            return false;
        }
        if (NightmareState.eclipse() && mob.level().dimension() != Level.END) {
            applyEclipse(mob);
        }
        if (mob instanceof io.github.neworangecatfish.btcf.mob.JungleSpider) {
            // a jungle spider's health only follows the stage: no Blood Moon or eclipse bonus
            set(mob, Attributes.MAX_HEALTH, MobScaling.jungleSpiderHealth(p));
        }
        double nite = NiteMode.mobMultiplier(mob);
        if (nite != 1.0) {
            scale(mob, Attributes.MAX_HEALTH, nite);
            scale(mob, Attributes.ATTACK_DAMAGE, nite);
        }
        mob.setHealth(mob.getMaxHealth());
        return true;
    }

    public static final String ECLIPSED = "btcf_nm_eclipsed";

    public static boolean isEclipsed(LivingEntity mob) {
        return mob.getPersistentData().getBoolean(ECLIPSED);
    }

    private static void addBase(LivingEntity mob, Attribute attribute, double add) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst != null) {
            inst.setBaseValue(inst.getBaseValue() + add);
        }
    }

    /** Eclipse bonuses (numbers in {@link EclipseRules}); the mob keeps them after the eclipse. */
    public static void applyEclipse(LivingEntity mob) {
        if (mob instanceof io.github.neworangecatfish.btcf.mite.MiteMob) {
            return; // the mobs after MITE keep their own health and damage
        }
        boolean done = true;
        if (mob instanceof ZombifiedPiglin) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.PIGMAN_HEALTH);
        } else if (mob instanceof Zombie) {
            if (mob instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie shadow && shadow.getRandom().nextInt(20) == 0) {
                shadow.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(
                        shadow.getRandom().nextInt(3) == 0 ? net.minecraft.world.item.Items.IRON_SWORD : net.minecraft.world.item.Items.IRON_SHOVEL));
                shadow.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 1.0F);
            }
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.ZOMBIE_HEALTH);
            addBase(mob, Attributes.ARMOR, EclipseRules.zombieArmorBonus(mob.getRandom().nextInt(3)));
        } else if (mob instanceof Skeleton || mob instanceof WitherSkeleton) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.SKELETON_HEALTH);
            addBase(mob, Attributes.ATTACK_DAMAGE, EclipseRules.SKELETON_DAMAGE);
            set(mob, Attributes.FOLLOW_RANGE, EclipseRules.SKELETON_FOLLOW_RANGE);
        } else if (mob instanceof Spider) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.SPIDER_HEALTH);
            addBase(mob, Attributes.ATTACK_DAMAGE, EclipseRules.SPIDER_DAMAGE);
            scale(mob, Attributes.MOVEMENT_SPEED, EclipseRules.SPIDER_SPEED_FACTOR);
        } else if (mob instanceof Creeper creeper) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.CREEPER_HEALTH);
            scale(mob, Attributes.MOVEMENT_SPEED, EclipseRules.CREEPER_SPEED_FACTOR);
            if (mob.getRandom().nextInt(3) == 0) {
                creeper.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE,
                        net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION));
            }
            if (mob.getRandom().nextInt(EclipseRules.CREEPER_CHARGE_ODDS) == 0) {
                creeper.getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
            }
        } else if (mob instanceof net.minecraft.world.entity.monster.Witch) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.WITCH_HEALTH);
        } else if (mob instanceof EnderMan) {
            scale(mob, Attributes.MOVEMENT_SPEED, EclipseRules.ENDERMAN_SPEED_FACTOR);
        } else if (mob instanceof net.minecraft.world.entity.monster.Blaze) {
            addBase(mob, Attributes.MAX_HEALTH, EclipseRules.BLAZE_HEALTH);
        } else if (mob instanceof net.minecraft.world.entity.monster.Ghast || mob instanceof net.minecraft.world.entity.monster.Silverfish) {
            done = true; // no eclipse stats ported; the mark gives them their eclipse loot
        } else {
            done = false;
        }
        if (done) {
            mob.getPersistentData().putBoolean(ECLIPSED, true);
        }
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
                if (charge && level.dimension() == Level.OVERWORLD) {
                    nameTerrence(creeper, creeper.getRandom().nextInt(10));
                }
            }
        }
        if (!charge && bm) {
            charge = creeper.getRandom().nextInt(6) == 0;
        }
        if (charge) {
            creeper.getEntityData().set(CreeperAccessor.btcf$dataIsPowered(), true);
        }
    }

    /** One in ten of the overworld creepers charged by that chance (not by a Blood Moon) is named Terrence. */
    public static void nameTerrence(Creeper creeper, int roll) {
        if (roll == 0 && !creeper.hasCustomName()) {
            creeper.setCustomName(net.minecraft.network.chat.Component.literal("Terrence"));
        }
    }

    /** True if a new plain skeleton should be a wither skeleton instead (Blood Moon 1 in 16, after the Wither 1 in 10). */
    public static boolean shouldBeWitherSkeleton(net.minecraft.util.RandomSource random, int p, boolean bm) {
        int odds = MobScaling.witherSkeletonOdds(p, bm);
        return odds > 0 && random.nextInt(odds) == 0;
    }

    /** True if a new overworld skeleton at height {@code y} should be a wither skeleton because it is deep underground. */
    public static boolean shouldBeUndergroundWither(net.minecraft.util.RandomSource random, int p, double y, boolean overworld) {
        return overworld && y < MobScaling.UNDERGROUND_WITHER_MAX_Y && random.nextInt(MobScaling.undergroundWitherOdds(p)) == 0;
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
        float radius = (float) (MobScaling.creeperBlastRadius(NightmareState.stage().progress(), NightmareState.bloodMoon())
                + (isEclipsed(creeper) ? EclipseRules.CREEPER_BLAST_BONUS : 0.0F))
                * (creeper.isPowered() ? 2.0F : 1.0F);
        radius *= (float) NiteMode.mobMultiplier(creeper);
        if (NightmareToggles.cancer()) {
            radius *= io.github.neworangecatfish.btcf.core.nightmare.CancerRules.creeperBlastFactor(creeper.getRandom().nextFloat());
        }
        NightmareState.lastCreeperBlast = radius;
        return radius;
    }

    /** Blood Moon mobs give 20 experience, 40 after the Wither (vanilla 5). */
    public static void applyXp(Mob mob, int p, boolean bm) {
        if (mob instanceof Monster && bm) {
            ((MobXpAccessor) mob).btcf$setXpReward(MobScaling.bloodMoonXp(p, true));
        } else if (mob instanceof Monster) {
            MobXpAccessor acc = (MobXpAccessor) mob;
            int base = NightmareToggles.nite() ? io.github.neworangecatfish.btcf.core.nightmare.NiteRules.MOB_XP : acc.btcf$getXpReward();
            acc.btcf$setXpReward(MobScaling.stagedXp(base, p));
        }
        if (mob instanceof net.minecraft.world.entity.monster.Silverfish) {
            ((MobXpAccessor) mob).btcf$setXpReward(1);
        } else if (NightmareMonsterTricks.creeperVariant(mob)) {
            MobXpAccessor acc = (MobXpAccessor) mob;
            acc.btcf$setXpReward(acc.btcf$getXpReward() + 5);
        }
    }

    public static void setBase(LivingEntity mob, Attribute attribute, double value) {
        set(mob, attribute, value);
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
        double range = io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.pigmanAggroRange(goldArmorPieces(player), bm, isEclipsed(piglin));
        if (NightmareState.hell()) {
            range = Math.max(range, 50.0);
        }
        if (player.distanceToSqr(piglin) > range * range) {
            return false;
        }
        piglin.setTarget(player);
        piglin.setPersistentAngerTarget(player.getUUID());
        piglin.startPersistentAngerTimer();
        return true;
    }

    /**
     * Can the sun finish this zombie? A grown plain zombie with an empty head slot that stands in daylight under open sky,
     * out of water and rain, and takes lethal fire damage.
     */
    public static boolean sunConvertible(Zombie zombie, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!(zombie.getType() == EntityType.ZOMBIE) || zombie.isBaby() || zombie.isInWaterOrRain() || zombie.fireImmune()
                || !source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || zombie.getHealth() > amount
                || !zombie.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()) {
            return false;
        }
        Level level = zombie.level();
        return level.isDay() && level.canSeeSky(net.minecraft.core.BlockPos.containing(zombie.getX(), zombie.getEyeY() + 0.5, zombie.getZ()));
    }

    /**
     * A zombie killed by the sun gets up as a skeleton (a wither skeleton from hardmode on) with its gear and target, and
     * a one in ten zombie head. Returns the new skeleton.
     */
    public static net.minecraft.world.entity.monster.AbstractSkeleton sunConvert(Zombie zombie, ServerLevel level, int p) {
        boolean eclipsed = isEclipsed(zombie);
        int roll = eclipsed ? zombie.getRandom().nextInt(5) : -1;
        // an eclipsed zombie gets up as any of five kinds: plain, wither, ice, fire or ender
        EntityType<? extends net.minecraft.world.entity.monster.AbstractSkeleton> type =
                (eclipsed ? roll == 1 : p >= 1) ? EntityType.WITHER_SKELETON : EntityType.SKELETON;
        net.minecraft.world.entity.monster.AbstractSkeleton skeleton = type.create(level);
        skeleton.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getYRot(), zombie.getXRot());
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            skeleton.setItemSlot(slot, zombie.getItemBySlot(slot).copy());
            skeleton.setDropChance(slot, 0.0F);
        }
        if (skeleton.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty() && zombie.getRandom().nextInt(10) == 0) {
            skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ZOMBIE_HEAD));
        }
        if (zombie.getTarget() != null) {
            skeleton.setTarget(zombie.getTarget());
        }
        // one in 25 empty-handed ones gets up holding a bone club
        if (skeleton.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).isEmpty() && zombie.getRandom().nextInt(25) == 0) {
            skeleton.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    new net.minecraft.world.item.ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("bone_club")));
        }
        level.addFreshEntity(skeleton);
        set(skeleton, Attributes.FOLLOW_RANGE, 30.0);
        if (eclipsed && roll > 1 && skeleton instanceof net.minecraft.world.entity.monster.Skeleton plain) {
            SkeletonVariants.force(plain, SkeletonVariants.eclipseVariant(roll + 1), p);
        }
        skeleton.setHealth((float) MobScaling.sunSkeletonHealth(skeleton.getMaxHealth(), p, zombie.getRandom().nextInt(7)));
        zombie.discard();
        return skeleton;
    }
}
