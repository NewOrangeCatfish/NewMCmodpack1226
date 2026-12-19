package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.VanillaBlockRules;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW blast resistance for the few vanilla blocks where it differs (quartz). */
@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "getExplosionResistance", at = @At("HEAD"), cancellable = true)
    private void btcf$resistance(CallbackInfoReturnable<Float> cir) {
        VanillaBlockRules.Rule r = VanillaBlockRules.of((Block) (Object) this);
        if (r != null && r.resistance() != null) cir.setReturnValue(r.resistance());
    }
}
