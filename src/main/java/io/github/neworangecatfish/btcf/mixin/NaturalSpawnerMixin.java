package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At;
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

    /** On a Blood Moon or in an eclipse a monster may also appear on glass, leaves and other blocks that usually refuse it. */
    @Redirect(method = "canSpawnAtBody", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/level/block/state/BlockState;isValidSpawn(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/SpawnPlacements$Type;Lnet/minecraft/world/entity/EntityType;)Z"))
    private static boolean btcf$anyBlock(BlockState state, LevelReader level, BlockPos pos, SpawnPlacements.Type type, EntityType<?> entity) {
        if (entity.getCategory() == MobCategory.MONSTER && NightmareState.enabled() && (NightmareState.bloodMoon() || NightmareState.eclipse())
                && !state.isAir() && state.getFluidState().isEmpty()) {
            return true;
        }
        return state.isValidSpawn(level, pos, type, entity);
    }
}
