package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.difficulty.ModeRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW VerticalTargetDistance: zombies, skeletons, creepers and witches only notice a player within 4 blocks of their own
 * height (15 on Hostile). Hitting one still makes it turn on you.
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestTargetHeightMixin extends TargetGoal {
    private NearestTargetHeightMixin() {
        super(null, false);
    }

    @Shadow
    protected LivingEntity target;

    @Inject(method = "findTarget", at = @At("TAIL"))
    private void btcf$heightLimit(CallbackInfo ci) {
        if (target instanceof Player && ModeRules.limitsHeight(mob)
                && Math.abs(target.getY() - mob.getY()) > ModeRules.verticalTargetDistance(mob)) {
            target = null;
        }
    }
}
