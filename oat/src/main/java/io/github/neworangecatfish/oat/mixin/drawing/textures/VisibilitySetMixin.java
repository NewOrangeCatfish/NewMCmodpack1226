package io.github.neworangecatfish.oat.mixin.drawing.textures;

import io.github.neworangecatfish.oat.drawing.SectionSprites;
import io.github.neworangecatfish.oat.drawing.SpriteUse;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(VisibilitySet.class)
public class VisibilitySetMixin implements SectionSprites {
    @Unique
    private SpriteUse[] oat$sprites;

    @Override
    public SpriteUse[] oat$sprites() {
        return oat$sprites;
    }

    @Override
    public void oat$sprites(SpriteUse[] sprites) {
        oat$sprites = sprites;
    }
}
