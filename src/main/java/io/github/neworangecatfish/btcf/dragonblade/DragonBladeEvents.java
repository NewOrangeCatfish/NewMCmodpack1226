package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.core.dragonblade.DragonBladeRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The element bonus of a {@link DragonBladeItem}: melee hits on a mob in the blade's {@code btcf:weak_to_*} tag do more.
 * HIGH priority, so the Ender Dragon's big-hit cap (EmperorEvents) still applies after the bonus. Ice and Fire dragons
 * hand hits on their body parts to the dragon itself, so this sees those hits too.
 */
public final class DragonBladeEvents {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void bonus(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                || !(source.getDirectEntity() instanceof LivingEntity attacker)
                || !(attacker.getMainHandItem().getItem() instanceof DragonBladeItem blade)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (!target.getType().is(blade.element.weak)) {
            return;
        }
        event.setAmount(DragonBladeRules.damage(event.getAmount(), true));
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(blade.element.particle(), target.getX(), target.getY(0.5), target.getZ(), 12,
                    target.getBbWidth() * 0.25, target.getBbHeight() * 0.25, target.getBbWidth() * 0.25, 0.05);
        }
    }
}
