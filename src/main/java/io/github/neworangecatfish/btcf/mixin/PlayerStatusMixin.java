package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.fx.FxSounds;
import io.github.neworangecatfish.btcf.player.StatusLimits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW: movement penalties also slow the player in the air, and the worst of them make every step hurt. */
@Mixin(Player.class)
public abstract class PlayerStatusMixin {
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void btcf$slowInTheAir(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (!self.getAbilities().flying) {
            float factor = StatusLimits.of(self).movement();
            if (factor < 1.0F) {
                cir.setReturnValue(cir.getReturnValueF() * factor);
            }
        }
    }

    @Inject(method = "playStepSound", at = @At("HEAD"))
    private void btcf$limp(BlockPos pos, BlockState state, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (StatusLimits.of(self).movement() < StatusLimits.LIMP_BELOW) {
            self.playSound(FxSounds.LIMP, 0.5F, 1.0F + self.getRandom().nextFloat() * 0.1F);
        }
    }
}
