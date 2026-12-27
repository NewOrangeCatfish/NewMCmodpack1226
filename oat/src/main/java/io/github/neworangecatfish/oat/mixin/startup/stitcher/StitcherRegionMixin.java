package io.github.neworangecatfish.oat.mixin.startup.stitcher;

import java.util.List;

import io.github.neworangecatfish.oat.startup.Room;
import net.minecraft.client.renderer.texture.Stitcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Building a texture atlas, the game offers every texture to every space in turn, also to spaces that filled up long ago.
 * Each space now remembers how much room is left inside it and says no at once when the texture cannot fit. The game would
 * have said no as well after looking through it, so every texture lands in the same place.
 */
@Mixin(Stitcher.Region.class)
public class StitcherRegionMixin implements Room {
    @Shadow @Final private int width;
    @Shadow @Final private int height;
    @Shadow private List<?> subSlots;

    // false until something has been placed here: until then the whole space is free
    @Unique private boolean oat$used;
    @Unique private int oat$freeWidth;
    @Unique private int oat$freeHeight;

    @Override
    public int oat$roomWidth() {
        return oat$used ? oat$freeWidth : width;
    }

    @Override
    public int oat$roomHeight() {
        return oat$used ? oat$freeHeight : height;
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true, require = 0)
    private void oat$skipWhenTooSmall(@Coerce Object holder, CallbackInfoReturnable<Boolean> result) {
        StitcherHolderAccessor texture = (StitcherHolderAccessor) holder;
        int w = texture.oat$width();
        int h = texture.oat$height();
        // an exact fit of the whole space is always left to the game
        if ((w > oat$roomWidth() || h > oat$roomHeight()) && (w != width || h != height)) {
            result.setReturnValue(false);
        }
    }

    @Inject(method = "add", at = @At("RETURN"), require = 0)
    private void oat$countRoom(@Coerce Object holder, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) {
            return;
        }
        int w = 0;
        int h = 0;
        // no smaller spaces inside: the texture took this whole space, nothing is left
        if (subSlots != null) {
            for (Object slot : subSlots) {
                w = Math.max(w, ((Room) slot).oat$roomWidth());
                h = Math.max(h, ((Room) slot).oat$roomHeight());
            }
        }
        oat$used = true;
        oat$freeWidth = w;
        oat$freeHeight = h;
    }
}
