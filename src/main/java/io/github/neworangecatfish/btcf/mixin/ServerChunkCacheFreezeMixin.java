package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.time.MasterOfTime;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Master of Time freeze: no random ticks, no natural spawning and no custom spawners in a frozen world. Only those three calls inside
 * {@code tickChunks} are skipped; the rest of it (the broadcast of block changes to players, chunk loading and unloading) keeps running,
 * so a player still sees the blocks they place or break while the world is frozen.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheFreezeMixin {
    @Redirect(method = "tickChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;spawnForChunk(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnState;ZZZ)V"))
    private void btcf$freezeSpawning(ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state, boolean friendlies, boolean enemies, boolean tick400) {
        if (!MasterOfTime.worldFrozen()) {
            NaturalSpawner.spawnForChunk(level, chunk, state, friendlies, enemies, tick400);
        }
    }

    @Redirect(method = "tickChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tickChunk(Lnet/minecraft/world/level/chunk/LevelChunk;I)V"))
    private void btcf$freezeRandomTicks(ServerLevel level, LevelChunk chunk, int randomTickSpeed) {
        if (!MasterOfTime.worldFrozen()) {
            level.tickChunk(chunk, randomTickSpeed);
        }
    }

    @Redirect(method = "tickChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tickCustomSpawners(ZZ)V"))
    private void btcf$freezeCustomSpawners(ServerLevel level, boolean enemies, boolean friendlies) {
        if (!MasterOfTime.worldFrozen()) {
            level.tickCustomSpawners(enemies, friendlies);
        }
    }
}
