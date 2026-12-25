package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW has no recipe for the brewing stand: it stands in witch huts, on a plank at the back wall (CE 3.1.1, the swamp hut
 * piece, local 2 2 6 and 2 3 6). The librarian wants one before it sells the Eye of Ender.
 */
@Mixin(SwampHutPiece.class)
public abstract class SwampHutBrewingStandMixin extends StructurePiece {
    private SwampHutBrewingStandMixin() {
        super(null, 0, null);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void btcf$brewingStand(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfo ci) {
        placeBlock(level, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2, 2, 6, box);
        placeBlock(level, Blocks.BREWING_STAND.defaultBlockState(), 2, 3, 6, box);
    }
}
