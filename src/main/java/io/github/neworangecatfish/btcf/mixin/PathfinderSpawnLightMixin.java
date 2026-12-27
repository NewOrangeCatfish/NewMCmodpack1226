package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.MoonSpawns;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Natural spawns of monsters in bright places during the events: see {@link MoonSpawns#lastLightCheckOff}. */
@Mixin(PathfinderMob.class)
public abstract class PathfinderSpawnLightMixin {
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private void btcf$eventLight(LevelAccessor level, MobSpawnType reason, CallbackInfoReturnable<Boolean> cir) {
        if (reason == MobSpawnType.NATURAL && (Object) this instanceof Monster && MoonSpawns.lastLightCheckOff(level)) {
            cir.setReturnValue(true);
        }
    }
}
