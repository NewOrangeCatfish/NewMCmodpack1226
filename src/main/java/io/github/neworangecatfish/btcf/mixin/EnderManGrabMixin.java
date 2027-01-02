package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.difficulty.ModeEvents;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** BTW CanEndermenMovePlayers (Hostile): an enderman that jumps away from your stare up close takes you with it. */
@Mixin(targets = "net.minecraft.world.entity.monster.EnderMan$EndermanLookForPlayerGoal")
public abstract class EnderManGrabMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/EnderMan;teleport()Z"))
    private boolean btcf$grab(EnderMan who) {
        boolean moved = ((EnderManTeleportInvoker) who).btcf$teleport();
        if (moved) ModeEvents.dragAlong(who);
        return moved;
    }
}
