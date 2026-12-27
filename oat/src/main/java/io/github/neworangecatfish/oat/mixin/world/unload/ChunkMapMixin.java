package io.github.neworangecatfish.oat.mixin.world.unload;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * A tick that is already late unloads at least 200 chunks in vanilla, saving each one on the server thread. We take 20 and
 * leave the rest for ticks that have time. Vanilla's own safety stays: above 2000 waiting chunks it unloads without limit.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @ModifyConstant(method = "processUnloads", constant = @Constant(intValue = 200))
    private int oat$gentlerUnload(int forced) {
        return 20;
    }
}
