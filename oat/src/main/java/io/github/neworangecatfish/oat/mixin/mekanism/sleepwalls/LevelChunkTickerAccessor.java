package io.github.neworangecatfish.oat.mixin.mekanism.sleepwalls;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LevelChunk.class)
public interface LevelChunkTickerAccessor {
    @Invoker("removeBlockEntityTicker")
    void oat$removeTicker(BlockPos pos);

    @Invoker("updateBlockEntityTicker")
    <T extends BlockEntity> void oat$updateTicker(T blockEntity);
}
