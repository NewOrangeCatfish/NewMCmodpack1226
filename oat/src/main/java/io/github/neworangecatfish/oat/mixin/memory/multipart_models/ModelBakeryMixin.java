package io.github.neworangecatfish.oat.mixin.memory.multipart_models;

import java.util.function.BiFunction;

import io.github.neworangecatfish.oat.memory.SharedModels;
import net.minecraft.client.resources.model.ModelBakery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBakery.class)
public abstract class ModelBakeryMixin {
    @Inject(method = "bakeModels", at = @At("HEAD"))
    private void oat$begin(BiFunction<?, ?, ?> sprites, CallbackInfo ci) {
        SharedModels.begin();
    }

    @Inject(method = "bakeModels", at = @At("RETURN"))
    private void oat$end(BiFunction<?, ?, ?> sprites, CallbackInfo ci) {
        SharedModels.end();
    }
}
