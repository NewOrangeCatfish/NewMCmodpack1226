package io.github.neworangecatfish.oat.mixin.drawing.textures;

import io.github.neworangecatfish.oat.drawing.SectionSprites;
import io.github.neworangecatfish.oat.drawing.SpriteUse;
import io.github.neworangecatfish.oat.drawing.TextureAnimations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wraps the animation ticker of every block texture, and notes before each animation tick which textures are in view. */
@Mixin(TextureAtlas.class)
public class TextureAtlasMixin {
    @Shadow
    @Final
    private ResourceLocation location;

    @Redirect(method = "upload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;createTicker()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite$Ticker;"))
    private TextureAtlasSprite.Ticker oat$onlyWhenUsed(TextureAtlasSprite sprite) {
        TextureAtlasSprite.Ticker ticker = sprite.createTicker();
        return TextureAtlas.LOCATION_BLOCKS.equals(location) ? TextureAnimations.onlyWhenUsed(sprite, ticker) : ticker;
    }

    @Inject(method = "cycleAnimationFrames", at = @At("HEAD"))
    private void oat$noteView(CallbackInfo ci) {
        if (!TextureAtlas.LOCATION_BLOCKS.equals(location)) {
            return;
        }
        int tick = TextureAnimations.nextTick();
        LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
        if (renderer == null) {
            return;
        }
        for (Object info : ((LevelRendererAccessor) renderer).oat$sectionsInView()) {
            Object compiled = ((RenderChunkInfoAccessor) info).oat$chunk().getCompiledChunk();
            SpriteUse[] sprites = ((SectionSprites) (Object) ((CompiledChunkAccessor) compiled).oat$visibility()).oat$sprites();
            if (sprites != null) {
                for (SpriteUse use : sprites) {
                    use.inView(tick);
                }
            }
        }
    }
}
