package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every Bloodwither skull breaks blocks like a blue one, the obsidian floor excepted (Nightmare Mode, elmi2305, MIT). */
@Mixin(WitherSkull.class)
public abstract class BloodSkullBlastMixin {
    @Inject(method = "getBlockExplosionResistance", at = @At("HEAD"), cancellable = true)
    private void btcf$bloodSkull(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, FluidState fluid, float resistance,
                                 CallbackInfoReturnable<Float> cir) {
        WitherSkull self = (WitherSkull) (Object) this;
        if (!(self.getOwner() instanceof BloodWither)) {
            return;
        }
        boolean floor = state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN);
        cir.setReturnValue(!floor && state.canEntityDestroy(level, pos, self) ? Math.min(0.8F, resistance) : resistance);
    }
}
