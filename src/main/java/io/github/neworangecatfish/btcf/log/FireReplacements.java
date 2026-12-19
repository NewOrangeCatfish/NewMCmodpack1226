package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What fire leaves in place of a burnt log (BTW {@code onDestroyedByFire}): a plain log of oak, spruce, birch or jungle becomes
 * a smouldering log, a stump log a smouldering stump, a chewed stump a charred stump (damage kept). Everything else burns away
 * as in vanilla. Called by {@code FireBlockMixin} after fire has destroyed a block.
 */
public final class FireReplacements {
    private FireReplacements() {}

    /** Replace a block that fire just destroyed; returns true when something took its place. */
    public static boolean apply(Level level, BlockPos pos, BlockState burnt) {
        int wood = LogChewing.burnableLog(burnt);
        if (wood >= 0 || burnt.getBlock() instanceof StumpBlock) {
            Smoulder.toSmouldering(level, pos, burnt.getBlock() instanceof StumpBlock);
            return true;
        }
        if (burnt.getBlock() instanceof ChewedLogBlock && burnt.getValue(ChewedLogBlock.STUMP)) {
            LogChewing.charr(level, pos, burnt.getValue(ChewedLogBlock.DAMAGE));
            return true;
        }
        return false;
    }
}
