package io.github.neworangecatfish.oat.mixin.startup.stitcher;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The size of one texture waiting to be placed. The game's class for it is not visible from outside its package. */
@Mixin(targets = "net.minecraft.client.renderer.texture.Stitcher$Holder")
public interface StitcherHolderAccessor {
    @Accessor("width")
    int oat$width();

    @Accessor("height")
    int oat$height();
}
