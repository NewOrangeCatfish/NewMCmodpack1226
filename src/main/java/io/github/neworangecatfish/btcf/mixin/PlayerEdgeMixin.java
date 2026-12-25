package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.CancerMode;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nightmare Mode challenge Cancer Mode: sneaking no longer stops a player at an edge. */
@Mixin(Player.class)
public abstract class PlayerEdgeMixin {
    @Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
    private void btcf$noEdgeSafety(Vec3 movement, MoverType type, CallbackInfoReturnable<Vec3> cir) {
        if (CancerMode.on((Player) (Object) this)) {
            cir.setReturnValue(movement);
        }
    }
}
