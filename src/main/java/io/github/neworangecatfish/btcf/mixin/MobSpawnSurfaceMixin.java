package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.MoonSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The second time the game asks whether the block below will do: see {@link MoonSpawns#anySurface}. */
@Mixin(Mob.class)
public abstract class MobSpawnSurfaceMixin {
    @Redirect(method = "checkMobSpawnRules", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;isValidSpawn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/EntityType;)Z"))
    private static boolean btcf$anyBlock(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return MoonSpawns.anySurface(state, type) || state.isValidSpawn(level, pos, type);
    }
}
