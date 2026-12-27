package io.github.neworangecatfish.oat.mixin.drawing.textures;

import io.github.neworangecatfish.oat.drawing.SpriteHolder;
import io.github.neworangecatfish.oat.drawing.SpriteUse;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every way of asking where a sprite lies on the sheet counts as using it. */
@Mixin(TextureAtlasSprite.class)
public class TextureAtlasSpriteMixin implements SpriteHolder {
    @Unique
    private SpriteUse oat$use;

    @Override
    public SpriteUse oat$use() {
        return oat$use;
    }

    @Override
    public void oat$use(SpriteUse use) {
        oat$use = use;
    }

    @Inject(method = {"getU0", "getU1", "getV0", "getV1"}, at = @At("HEAD"))
    private void oat$corner(CallbackInfoReturnable<Float> cir) {
        if (oat$use != null) {
            oat$use.touch();
        }
    }

    @Inject(method = {"getU", "getV"}, at = @At("HEAD"))
    private void oat$point(double at, CallbackInfoReturnable<Float> cir) {
        if (oat$use != null) {
            oat$use.touch();
        }
    }
}
