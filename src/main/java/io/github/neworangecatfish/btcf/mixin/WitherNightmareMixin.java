package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.WitherRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.WitherEvents;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Nightmare Mode Wither (1.1.6 {@code EntityWitherMixin}, elmi2305, MIT; new code): more blue skulls, and faster healing once
 * it has come back.
 */
@Mixin(WitherBoss.class)
public abstract class WitherNightmareMixin {
    private boolean btcf$nightmareWither() {
        Object self = this;
        return NightmareState.enabled()
                && !(self instanceof io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither)
                && !(self instanceof io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither);
    }

    /** The second 20 of the server step is the "heal 1 every 20 ticks" one. */
    @ModifyConstant(method = "customServerAiStep", constant = @Constant(intValue = 20, ordinal = 1))
    private int btcf$healFaster(int ticks) {
        return btcf$nightmareWither() && WitherEvents.revived((WitherBoss) (Object) this) ? WitherRules.REVIVED_HEAL_TICKS : ticks;
    }

    @ModifyArg(method = "performRangedAttack(ILnet/minecraft/world/entity/LivingEntity;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/wither/WitherBoss;performRangedAttack(IDDDZ)V"), index = 4)
    private boolean btcf$blueSkulls(boolean blue) {
        if (!btcf$nightmareWither()) {
            return blue;
        }
        WitherBoss self = (WitherBoss) (Object) this;
        float chance = WitherEvents.revived(self) ? WitherRules.BLUE_SKULL_CHANCE_REVIVED : WitherRules.BLUE_SKULL_CHANCE;
        return self.getRandom().nextFloat() < chance;
    }
}
