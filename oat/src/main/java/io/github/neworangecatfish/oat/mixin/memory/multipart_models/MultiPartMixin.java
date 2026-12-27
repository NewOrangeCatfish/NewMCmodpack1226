package io.github.neworangecatfish.oat.mixin.memory.multipart_models;

import java.util.function.Function;

import io.github.neworangecatfish.oat.memory.SharedModels;
import net.minecraft.client.renderer.block.model.multipart.MultiPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPart.class)
public abstract class MultiPartMixin {
    @Inject(method = "bake", at = @At("HEAD"), cancellable = true)
    private void oat$reuse(ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState rotation,
            ResourceLocation name, CallbackInfoReturnable<BakedModel> cir) {
        if (rotation == BlockModelRotation.X0_Y0 && SharedModels.get(this) instanceof BakedModel done) {
            cir.setReturnValue(done);
        }
    }

    @Inject(method = "bake", at = @At("RETURN"))
    private void oat$remember(ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState rotation,
            ResourceLocation name, CallbackInfoReturnable<BakedModel> cir) {
        if (rotation == BlockModelRotation.X0_Y0) {
            SharedModels.put(this, cir.getReturnValue());
        }
    }
}
