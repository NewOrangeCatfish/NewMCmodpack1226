package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.endgame.vessel.DragonXp;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW "not player owned" experience: a dragon's orbs do not fly to players and do not merge with other orbs. */
@Mixin(ExperienceOrb.class)
public abstract class DragonOrbMixin {
    @Shadow
    private Player followingPlayer;

    @Inject(method = "scanForEntities", at = @At("TAIL"))
    private void btcf$dragonOrbsFollowNobody(CallbackInfo ci) {
        if (DragonXp.isDragonOrb((ExperienceOrb) (Object) this)) followingPlayer = null;
    }

    @Inject(method = "canMerge(Lnet/minecraft/world/entity/ExperienceOrb;)Z", at = @At("HEAD"), cancellable = true)
    private void btcf$keepDragonExperienceApart(ExperienceOrb other, CallbackInfoReturnable<Boolean> cir) {
        if (DragonXp.isDragonOrb((ExperienceOrb) (Object) this) != DragonXp.isDragonOrb(other)) cir.setReturnValue(false);
    }
}
