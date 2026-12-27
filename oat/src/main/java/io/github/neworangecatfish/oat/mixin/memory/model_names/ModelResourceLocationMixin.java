package io.github.neworangecatfish.oat.mixin.memory.model_names;

import net.minecraft.client.resources.model.ModelResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "facing=north,half=top,..." is spelled the same for many blocks: keep each spelling once. */
@Mixin(ModelResourceLocation.class)
public abstract class ModelResourceLocationMixin {
    @Shadow
    @Final
    @Mutable
    private String variant;

    @Inject(method = "<init>*", at = @At("RETURN"))
    private void oat$shareVariant(CallbackInfo ci) {
        variant = variant.intern();
    }
}
