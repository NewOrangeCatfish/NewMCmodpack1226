package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.log.BrownMushroomSpread;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW brown mushrooms follow their own spread rules (see {@link BrownMushroomSpread}); red mushrooms stay vanilla. */
@Mixin(MushroomBlock.class)
public abstract class MushroomBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void btcf$brownMushroomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (state.is(Blocks.BROWN_MUSHROOM)) {
            BrownMushroomSpread.tick(level, pos, state, random);
            ci.cancel();
        }
    }
}
