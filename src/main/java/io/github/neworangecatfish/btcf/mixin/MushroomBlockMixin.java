package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW MushroomBlockBrown: a small mushroom standing on mycelium grows into a huge one on a random tick (1 in 50, overworld only). */
@Mixin(MushroomBlock.class)
public abstract class MushroomBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void btcf$growOnMycelium(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (level.dimension() != Level.OVERWORLD || !level.getBlockState(pos.below()).is(Blocks.MYCELIUM)) return;
        if (random.nextInt(50) == 0 && ((MushroomBlock) (Object) this).growMushroom(level, pos, state, random)) ci.cancel();
    }
}
