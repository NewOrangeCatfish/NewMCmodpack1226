package io.github.neworangecatfish.btcf.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * BTW's melon is a falling gourd. The vanilla melon block cannot be made a FallingBlock without replacing it, so this turns a
 * melon with nothing under it into a falling block after any block update next to or at it; the landing rule
 * ({@link GourdBlock#landed}) runs from the FallingBlockEntity mixin.
 */
public final class MelonFall {
    @SubscribeEvent
    public void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos at = event.getPos();
        check(level, at);
        for (Direction d : event.getNotifiedSides()) check(level, at.relative(d));
    }

    /** Makes the melon at the position fall when the block under it is free. */
    public static boolean check(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!state.is(Blocks.MELON)) return false;
        if (pos.getY() < level.getMinBuildHeight() || !FallingBlock.isFree(level.getBlockState(pos.below()))) return false;
        FallingBlockEntity.fall(level, pos, state);
        return true;
    }
}
