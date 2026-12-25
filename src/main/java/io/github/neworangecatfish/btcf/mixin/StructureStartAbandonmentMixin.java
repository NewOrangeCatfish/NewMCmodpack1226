package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.VillagePlacement;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Marks the placement of a village near the spawn, for {@link VillagePlacement}. */
@Mixin(StructureStart.class)
public abstract class StructureStartAbandonmentMixin {
    @Shadow @Final private Structure structure;

    @Shadow public abstract List<StructurePiece> getPieces();

    @Inject(method = "placeInChunk", at = @At("HEAD"))
    private void btcf$beginVillage(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, CallbackInfo ci) {
        VillagePlacement.begin(level, structure, getPieces());
    }

    @Inject(method = "placeInChunk", at = @At("RETURN"))
    private void btcf$endVillage(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, CallbackInfo ci) {
        VillagePlacement.end();
    }
}
