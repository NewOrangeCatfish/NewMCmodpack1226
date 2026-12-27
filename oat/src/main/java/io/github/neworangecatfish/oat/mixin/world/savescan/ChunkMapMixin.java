package io.github.neworangecatfish.oat.mixin.world.savescan;

import io.github.neworangecatfish.oat.world.SaveScan;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every tick vanilla walks the loaded chunks looking for up to 20 to save, and asks a table "may this one be saved again
 * yet?" for each of them, also for the many that have not changed at all. Those are answered first, with what vanilla would
 * have done for them in the end: nothing is written.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
    @Shadow
    @Final
    private PoiManager poiManager;

    @Inject(method = "saveChunkIfNeeded", at = @At("HEAD"), cancellable = true)
    private void oat$unchangedFirst(ChunkHolder holder, CallbackInfoReturnable<Boolean> cir) {
        if (!holder.wasAccessibleSinceLastSave()) {
            return;
        }
        ChunkAccess chunk = holder.getChunkToSave().getNow(null);
        if ((chunk instanceof ImposterProtoChunk || chunk instanceof LevelChunk) && !chunk.isUnsaved()) {
            poiManager.flush(chunk.getPos());
            holder.refreshAccessibility();
            SaveScan.unchanged++;
            cir.setReturnValue(false);
        }
    }
}
