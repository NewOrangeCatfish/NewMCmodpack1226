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

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        LivingEntity mob = e.getEntity();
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
