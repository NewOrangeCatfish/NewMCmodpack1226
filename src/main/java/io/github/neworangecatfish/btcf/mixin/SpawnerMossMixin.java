package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.SpawnerMoss;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW: spawners turn nearby cobblestone mossy (see {@link SpawnerMoss}). */
@Mixin(SpawnerBlockEntity.class)
public abstract class SpawnerMossMixin {
    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void btcf$moss(Level level, BlockPos pos, BlockState state, SpawnerBlockEntity spawner, CallbackInfo ci) {
        if (level instanceof ServerLevel server) SpawnerMoss.tick(server, pos);
    }
}
