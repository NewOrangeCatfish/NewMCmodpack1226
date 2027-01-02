package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Bloodwither takes hits like any monster (Nightmare Mode's EntityBloodWither, elmi2305, MIT, calls the plain mob's damage):
 * arrows hurt it in its last phase and being hit never makes it tear up the blocks around it.
 */
@Mixin(WitherBoss.class)
public abstract class BloodWitherHurtMixin extends Monster {
    protected BloodWitherHurtMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void btcf$asAPlainMob(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof BloodWither wither)) {
            return;
        }
        boolean immune = source.is(DamageTypeTags.WITHER_IMMUNE_TO) || source.getEntity() instanceof WitherBoss
                || wither.getInvulnerableTicks() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        cir.setReturnValue(!immune && super.hurt(source, amount));
    }
}
