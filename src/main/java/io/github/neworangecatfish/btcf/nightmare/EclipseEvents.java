package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eclipsed zombies poison one hit in three, and monsters heal 1 health every {@code 120 - 10 x stage} ticks after 140 quiet
 * ticks (numbers in {@link EclipseRules}; Nightmare Mode 1.1.6 by elmi2305, MIT; new code). In the source the regeneration is
 * guarded by the wrong side check and never runs on the server; this port runs it on the server, behind
 * {@code nightmare.mob-regen} (default on, owner may switch it off to match the original).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EclipseEvents {
    private static final String LAST_HURT = "btcf_nm_last_hurt";

    private EclipseEvents() {}

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        if (victim instanceof Monster) {
            victim.getPersistentData().putLong(LAST_HURT, victim.level().getGameTime());
        }
        if (e.getSource().getEntity() instanceof Zombie z && NightmareMobs.isEclipsed(z)
                && z.getRandom().nextInt(EclipseRules.ZOMBIE_POISON_ODDS) == 0) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, EclipseRules.ZOMBIE_POISON_TICKS, 0));
        }
    }

    private static final java.util.UUID ANIMAL_HEALTH = java.util.UUID.fromString("5b0f3a42-7a3b-4c43-9c1e-6a1d0e1c2a01");
    private static final java.util.UUID HORSE_SPEED = java.util.UUID.fromString("5b0f3a42-7a3b-4c43-9c1e-6a1d0e1c2a02");

    /** Health factor an eclipse gives this animal, or 0 for animals it does not touch. */
    public static double animalHealthFactor(LivingEntity animal) {
        if (animal instanceof net.minecraft.world.entity.animal.Chicken) {
            return EclipseRules.CHICKEN_HEALTH_FACTOR;
        } else if (animal instanceof net.minecraft.world.entity.animal.Cow) {
            return EclipseRules.COW_HEALTH_FACTOR;
        } else if (animal instanceof net.minecraft.world.entity.animal.Pig) {
            return EclipseRules.PIG_HEALTH_FACTOR;
        } else if (animal instanceof net.minecraft.world.entity.animal.Sheep) {
            return EclipseRules.SHEEP_HEALTH_FACTOR;
        } else if (animal instanceof net.minecraft.world.entity.animal.horse.AbstractHorse) {
            return EclipseRules.HORSE_HEALTH_FACTOR;
        }
        return 0.0;
    }

    /** Puts the eclipse health (and horse speed) on an animal, or takes it off. Returns true if the state changed. */
    public static boolean syncAnimal(LivingEntity animal, boolean eclipse) {
        double factor = animalHealthFactor(animal);
        var health = animal.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (factor == 0.0 || health == null) {
            return false;
        }
        boolean has = health.getModifier(ANIMAL_HEALTH) != null;
        if (eclipse == has) {
            return false;
        }
        var speed = animal.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (eclipse) {
            float old = animal.getHealth();
            health.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ANIMAL_HEALTH, "btcf nightmare eclipse", factor - 1.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
            animal.setHealth((float) (old * factor));
            if (speed != null && animal instanceof net.minecraft.world.entity.animal.horse.AbstractHorse) {
                speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(HORSE_SPEED, "btcf nightmare eclipse", EclipseRules.HORSE_SPEED_FACTOR - 1.0,
                        net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        } else {
            health.removeModifier(ANIMAL_HEALTH);
            if (speed != null) {
                speed.removeModifier(HORSE_SPEED);
            }
            if (animal.getHealth() > animal.getMaxHealth()) {
                animal.setHealth(animal.getMaxHealth());
            }
        }
        return true;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity mob = e.getEntity();
        if (!mob.level().isClientSide && mob.tickCount % 32 == 0 && NightmareState.enabled()) {
            syncAnimal(mob, NightmareState.eclipse() && mob.level().dimension() != net.minecraft.world.level.Level.END);
        }
        if (!(mob instanceof Monster) || mob.level().isClientSide || !NightmareState.enabled() || !NightmareState.mobRegen()
                || mob.getHealth() >= mob.getMaxHealth() || !mob.isAlive()) {
            return;
        }
        long now = mob.level().getGameTime();
        long last = mob.getPersistentData().contains(LAST_HURT) ? mob.getPersistentData().getLong(LAST_HURT) : Long.MIN_VALUE / 2;
        if (EclipseRules.shouldRegen(mob.tickCount, now - last, NightmareState.stage().progress())) {
            mob.heal(1.0F);
        }
    }
}
