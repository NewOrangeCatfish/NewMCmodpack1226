package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.Abandonment;
import io.github.neworangecatfish.btcf.worldgen.LootedTemple;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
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
 * BTW puts an enchanting table on the middle of a desert temple's floor (CE 3.1.1, the desert pyramid piece, local 10 1 10).
 * BTW has no recipe for the table, and the Infernal Enchanter is made from one. A looted temple near the spawn has no table:
 * the floor is broken open over the shaft, the TNT and plate are gone, a ladder leads down and the chests hold leftovers.
 */
@Mixin(DesertPyramidPiece.class)
public abstract class DesertPyramidTableMixin extends StructurePiece {
    private DesertPyramidTableMixin() {
        super(null, 0, null);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void btcf$enchantingTable(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfo ci) {
        if (!Abandonment.isLootedTemple(level, getBoundingBox().getCenter())) {
            placeBlock(level, Blocks.ENCHANTING_TABLE.defaultBlockState(), 10, 1, 10, box);
            return;
        }
        generateAirBox(level, box, 9, 0, 9, 10, 0, 10);
        generateAirBox(level, box, 9, -13, 9, 11, -11, 11);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = -13; y <= 0; y++) {
            placeBlock(level, ladder, 9, y, 9, box);
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos chest = getWorldPos(10 + side.getStepX() * 2, -11, 10 + side.getStepZ() * 2);
            if (box.isInside(chest)) LootedTemple.refill(level, chest, LootedTemple.DESERT, random);
        }
    }
}
