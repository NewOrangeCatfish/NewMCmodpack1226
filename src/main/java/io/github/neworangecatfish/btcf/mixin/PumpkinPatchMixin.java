package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.Abandonment;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** BTW: pumpkins close to the world spawn generate already carved (only where structures are abandoned too). */
@Mixin(SimpleBlockFeature.class)
public abstract class PumpkinPatchMixin {
    @Redirect(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean btcf$carvedPumpkin(WorldGenLevel level, BlockPos pos, BlockState state, int flags) {
        return level.setBlock(pos, Abandonment.pumpkin(level, pos, state, RandomSource.create(pos.asLong())), flags);
    }
}
