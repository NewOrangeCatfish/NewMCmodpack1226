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

/**
 * BTW MushroomBlockBrown replaces the random tick of the brown mushroom (the red one stays vanilla): overworld only; on
 * mycelium 1 in 50 grows a huge mushroom; otherwise 1 in 25 it tries to spread, and it only spreads from and into a spot
 * that has mycelium below or no light at all. At most 5 brown mushrooms may stand within 4 blocks (1 up or down).
 */
@Mixin(MushroomBlock.class)
public abstract class MushroomBlockMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void btcf$brownMushroomRules(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!state.is(Blocks.BROWN_MUSHROOM)) return;
        ci.cancel();
        if (level.dimension() != Level.OVERWORLD) return;
        MushroomBlock self = (MushroomBlock) (Object) this;
        if (level.getBlockState(pos.below()).is(Blocks.MYCELIUM) && random.nextInt(50) == 0) {
            self.growMushroom(level, pos, state, random);
            return;
        }
        if (random.nextInt(25) != 0 || !btcf$canSpreadAt(level, pos)) return;
        int countdown = 5;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
            if (level.getBlockState(p).is(Blocks.BROWN_MUSHROOM) && --countdown <= 0) return;
        }
        BlockPos at = pos;
        BlockPos target = at.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        for (int i = 0; i < 4; i++) {
            if (level.isEmptyBlock(target) && state.canSurvive(level, target) && btcf$canSpreadAt(level, target)) at = target;
            target = at.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
        }
        if (level.isEmptyBlock(target) && state.canSurvive(level, target) && btcf$canSpreadAt(level, target)) {
            level.setBlock(target, state, 2);
        }
    }

    /** BTW canSpreadToOrFromLocation: mycelium below, or complete darkness. */
    private static boolean btcf$canSpreadAt(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Blocks.MYCELIUM) || level.getMaxLocalRawBrightness(pos) == 0;
    }
}
