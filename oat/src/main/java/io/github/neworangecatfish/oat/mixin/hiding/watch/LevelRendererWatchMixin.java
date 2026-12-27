package io.github.neworangecatfish.oat.mixin.hiding.watch;

import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game tells the renderer about every changed block: a wall that opens must be known at once. */
@Mixin(LevelRenderer.class)
public class LevelRendererWatchMixin {
    @Inject(method = "blockChanged", at = @At("HEAD"))
    private void oat$watch(BlockGetter level, BlockPos pos, BlockState before, BlockState after, int flags, CallbackInfo ci) {
        Hiding.blockChanged(level, pos, before, after);
    }
}
