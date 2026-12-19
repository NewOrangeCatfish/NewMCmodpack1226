package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.torch.TorchPairs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW lava sets fire to what touches it directly (BTW LavaBlockStationary.checkForDirectSetOnFire): unlit torches beside or above it light. */
@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {
    @Inject(method = "randomTick", at = @At("HEAD"))
    private void btcf$lightTorches(Level level, BlockPos pos, FluidState state, RandomSource random, CallbackInfo ci) {
        if (level.isClientSide || !level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        for (Direction d : new Direction[] {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            TorchPairs.ignite(level, pos.relative(d));
        }
    }
}
