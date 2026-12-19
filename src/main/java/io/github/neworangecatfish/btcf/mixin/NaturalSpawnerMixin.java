package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: on a Blood Moon monsters may spawn within 5 blocks of a player instead of 24. */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @ModifyConstant(method = "isRightDistanceToPlayerAndSpawnPoint", constant = @Constant(doubleValue = 576.0D))
    private static double btcf$bloodMoonSpawnDistance(double original) {
        if (NightmareState.enabled() && NightmareState.bloodMoon()) {
            return NightmareRules.BLOOD_MOON_SPAWN_EXCLUSION_SQ;
        }
        return original;
    }
}
