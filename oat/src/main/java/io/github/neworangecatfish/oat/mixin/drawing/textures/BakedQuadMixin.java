package io.github.neworangecatfish.oat.mixin.drawing.textures;

import io.github.neworangecatfish.oat.drawing.SpriteHolder;
import io.github.neworangecatfish.oat.drawing.SpriteUse;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A model's face carries its place on the sheet baked in, so reading the face counts as using its sprite. */
@Mixin(BakedQuad.class)
public class BakedQuadMixin {
    @Shadow
    @Final
    protected TextureAtlasSprite sprite;

    @Inject(method = {"getVertices", "getSprite"}, at = @At("HEAD"))
    private void oat$used(CallbackInfoReturnable<?> cir) {
        // null for a moment in some mods' own quad classes, which compute the sprite later
        if (sprite != null) {
            SpriteUse use = ((SpriteHolder) sprite).oat$use();
            if (use != null) {
                use.touch();
            }
        }
    }
}
