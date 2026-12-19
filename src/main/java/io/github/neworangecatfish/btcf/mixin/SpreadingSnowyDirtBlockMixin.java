package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.flora.GrassSpread;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW: grass and mycelium also spread onto loose dirt (an own attempt per random tick after the vanilla one). */
@Mixin(SpreadingSnowyDirtBlock.class)
public abstract class SpreadingSnowyDirtBlockMixin {
    @Inject(method = "randomTick", at = @At("TAIL"))
    private void btcf$spreadToLooseDirt(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        GrassSpread.tryFromVanilla(level, pos, state, random);
    }
}
