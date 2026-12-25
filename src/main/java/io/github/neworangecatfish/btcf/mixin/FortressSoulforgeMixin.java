package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW puts a dormant soulforge beside the lava well of a Nether fortress's big entrance hall (data/worldgen.json, fortress
 * lava_room, local 5 6 6). It is the only first soulforge: every other one is made on a soulforge.
 */
@Mixin(NetherFortressPieces.CastleEntrance.class)
public abstract class FortressSoulforgeMixin extends StructurePiece {
    private FortressSoulforgeMixin() {
        super(null, 0, null);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void btcf$dormantSoulforge(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfo ci) {
        placeBlock(level, BtcfBlocks.get("dormand_soulforge").defaultBlockState(), 5, 6, 6, box);
    }
}
