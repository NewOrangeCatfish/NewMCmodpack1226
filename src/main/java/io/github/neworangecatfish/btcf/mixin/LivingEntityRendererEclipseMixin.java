package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.EclipseSkins;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Mobs are drawn with their eclipse skins during a solar eclipse. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererEclipseMixin {
    @ModifyVariable(method = "getRenderType", at = @At("STORE"), ordinal = 0)
    private ResourceLocation btcf$eclipseSkin(ResourceLocation texture, LivingEntity entity) {
        return EclipseSkins.swap(texture, entity);
    }
}
