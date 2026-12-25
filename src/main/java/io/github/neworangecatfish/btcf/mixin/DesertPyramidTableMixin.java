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
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW puts an enchanting table on the middle of a desert temple's floor (CE 3.1.1, the desert pyramid piece, local 10 1 10;
 * only its looted temples near spawn go without, and those are not ported). BTW has no recipe for the table, and the Infernal
 * Enchanter is made from one.
 */
@Mixin(DesertPyramidPiece.class)
public abstract class DesertPyramidTableMixin extends StructurePiece {
    private DesertPyramidTableMixin() {
        super(null, 0, null);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void btcf$enchantingTable(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfo ci) {
        placeBlock(level, Blocks.ENCHANTING_TABLE.defaultBlockState(), 10, 1, 10, box);
    }
}
