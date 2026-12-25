package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW puts a Vessel of the Dragon with some experience in it, and a hand crank beside it, in a jungle temple (CE 3.1.1, the
 * jungle pyramid piece, local 5 3 10 and 6 3 10, swapped for two of the four directions; only its looted temples near spawn
 * go without, and those are not ported). BTW has no recipe for the vessel, and a priest needs one to level up.
 */
@Mixin(JungleTemplePiece.class)
public abstract class JunglePyramidVesselMixin extends StructurePiece {
    private JunglePyramidVesselMixin() {
        super(null, 0, null);
    }

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void btcf$vessel(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfo ci) {
        boolean mirrored = getOrientation() == Direction.NORTH || getOrientation() == Direction.EAST;
        int x = mirrored ? 6 : 5;
        placeBlock(level, BtcfBlocks.get("dragon_vessel").defaultBlockState(), x, 3, 10, box);
        placeBlock(level, BtcfBlocks.get("hand_crank").defaultBlockState(), mirrored ? 5 : 6, 3, 10, box);
        BlockPos at = getWorldPos(x, 3, 10);
        if (box.isInside(at) && level.getBlockEntity(at) instanceof ArcaneVesselBlockEntity vessel) {
            vessel.setRegularXp(ArcaneVesselBlockEntity.MIN_TEMPLE_XP + random.nextInt(ArcaneVesselBlockEntity.TEMPLE_XP_SPREAD));
        }
    }
}
