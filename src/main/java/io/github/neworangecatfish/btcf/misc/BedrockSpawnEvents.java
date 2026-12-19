package io.github.neworangecatfish.btcf.misc;

import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/** BTW BedrockBlock.canMobsSpawnOn is false: nothing spawns naturally on bedrock (vanilla bedrock stands in for BTW's). */
public final class BedrockSpawnEvents {
    @SubscribeEvent
    public void onCheck(MobSpawnEvent.PositionCheck event) {
        var pos = net.minecraft.core.BlockPos.containing(event.getX(), event.getY() - 1.0E-3, event.getZ());
        if (event.getLevel().getBlockState(pos).is(Blocks.BEDROCK)) event.setResult(Event.Result.DENY);
    }
}
