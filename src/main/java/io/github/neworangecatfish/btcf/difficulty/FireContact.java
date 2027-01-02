package io.github.neworangecatfish.btcf.difficulty;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;

/**
 * BTW FireBlock.checkForFireSpreadAndDestructionToOneBlockLocation, the part that lights an empty space next to something
 * that burns: fire appears when {@code nextInt(bound) <= (best neighbour's catch odds + 40) / 30}.
 */
public final class FireContact {
    private FireContact() {}

    /** One try at {@code pos}; true when fire was placed. */
    public static boolean tryLight(ServerLevel level, BlockPos pos, int bound) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK) || !level.isEmptyBlock(pos) || level.isRainingAt(pos)) {
            return false;
        }
        int odds = 0;
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            odds = Math.max(odds, level.getBlockState(next).getFireSpreadSpeed(level, next, side.getOpposite()));
        }
        if (odds <= 0 || level.random.nextInt(bound) > (odds + 40) / 30) {
            return false;
        }
        return BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)
                && level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
    }
}
