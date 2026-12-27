package io.github.neworangecatfish.oat.mixin.drawing.rebuild;

import java.util.Queue;

import io.github.neworangecatfish.oat.drawing.RebuildBudget;
import io.github.neworangecatfish.oat.drawing.UploadQueue;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChunkRenderDispatcher.class)
public class ChunkRenderDispatcherMixin implements UploadQueue {
    @Shadow
    @Final
    private Queue<Runnable> toUpload;

    @Override
    public int oat$upload(RebuildBudget budget) {
        while (!toUpload.isEmpty() && budget.take(System.nanoTime())) {
            Runnable upload = toUpload.poll();
            if (upload != null) {
                upload.run();
            }
        }
        return toUpload.size();
    }
}
