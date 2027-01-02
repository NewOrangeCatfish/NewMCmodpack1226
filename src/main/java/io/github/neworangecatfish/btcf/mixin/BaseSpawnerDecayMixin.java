package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.SpawnerDecay;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW: spawners decay (see {@link SpawnerDecay}). */
@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerDecayMixin implements SpawnerDecay.Counted {
    @Unique
    private int btcf$count;

    @Override
    public int btcf$spawned() {
        return btcf$count;
    }

    @Override
    public void btcf$setSpawned(int count) {
        btcf$count = count;
    }

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void btcf$worn(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (btcf$decayed()) ci.cancel();
    }

    // one tick spawns up to four: stop inside the loop too, so the 65th never appears
    @Inject(method = "serverTick", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"))
    private void btcf$full(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (btcf$decayed()) ci.cancel();
    }

    // levelEvent runs once for every mob that really spawned
    @Inject(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;levelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void btcf$countOne(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        btcf$count++;
        if (btcf$decayed()) {
            // tell the client, so the flames stop
            BlockState state = level.getBlockState(pos);
            level.blockEntityChanged(pos);
            level.sendBlockUpdated(pos, state, state, 3);
        }
    }

    @Inject(method = "clientTick", at = @At("HEAD"), cancellable = true)
    private void btcf$dead(Level level, BlockPos pos, CallbackInfo ci) {
        if (btcf$decayed()) ci.cancel();
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void btcf$load(Level level, BlockPos pos, CompoundTag tag, CallbackInfo ci) {
        btcf$count = tag.getShort(SpawnerDecay.TAG);
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void btcf$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        cir.getReturnValue().putShort(SpawnerDecay.TAG, (short) btcf$count);
    }
}
